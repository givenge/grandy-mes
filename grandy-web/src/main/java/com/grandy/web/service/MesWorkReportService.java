package com.grandy.web.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.*;
import com.grandy.web.security.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MesWorkReportService {

    private final JSqlClient sqlClient;

    public MesWorkReportDetailView selectMesWorkReportById(Long id) {
        return sqlClient.findById(MesWorkReportDetailView.class, id);
    }

    public Page<MesWorkReportPageView> selectMesWorkReportPage(MesWorkReportSpecification spec, PageQuery pageQuery) {
        MesWorkReportTable table = MesWorkReportTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkReportPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesWorkReportPageView> selectMesWorkReportList(MesWorkReportSpecification spec) {
        MesWorkReportTable table = MesWorkReportTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkReportPageView.class))
                .execute();
    }

    /**
     * 工序防错预检（Poka-Yoke）与电子 SOP 加载
     */
    public Map<String, Object> checkPokaYoke(Long workOrderId, Long processId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("allowed", true);
        result.put("blockedReason", "");
        result.put("checkPoint", 0);
        result.put("prevProcessName", "");

        if (processId != null) {
            MesProcess proc = sqlClient.findById(MesProcess.class, processId);
            if (proc != null) {
                result.put("processName", proc.processName());
                result.put("sopTitle", proc.sopTitle());
                result.put("sopUrl", proc.sopUrl());
                result.put("sopContent", proc.sopContent());
            }
        }
        if (workOrderId == null || processId == null) {
            return result;
        }

        MesWorkOrder order = sqlClient.findById(
                MesWorkOrderFetcher.$.allScalarFields().route(),
                workOrderId
        );
        if (order == null || order.route() == null) {
            return result;
        }

        MesRouteStepTable stepTable = MesRouteStepTable.$;
        List<MesRouteStep> steps = sqlClient.createQuery(stepTable)
                .where(stepTable.routeId().eq(order.route().id()))
                .orderBy(stepTable.stepOrder().asc())
                .select(stepTable.fetch(MesRouteStepFetcher.$.allScalarFields().process(MesProcessFetcher.$.allScalarFields())))
                .execute();

        int currentIdx = -1;
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).process().id() == processId) {
                currentIdx = i;
                break;
            }
        }
        if (currentIdx < 0) {
            return result;
        }

        MesRouteStep currentStep = steps.get(currentIdx);
        result.put("checkPoint", currentStep.checkPoint());

        if (currentIdx > 0) {
            MesRouteStep prevStep = steps.get(currentIdx - 1);
            String prevName = prevStep.process().processName();
            result.put("prevProcessName", prevName);

            MesWorkReportTable reportTable = MesWorkReportTable.$;
            List<BigDecimal> prevQtys = sqlClient.createQuery(reportTable)
                    .where(reportTable.workOrderId().eq(workOrderId))
                    .where(reportTable.processId().eq(prevStep.process().id()))
                    .select(reportTable.qualifiedQty())
                    .execute();
            BigDecimal prevQualified = prevQtys.stream()
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (prevQualified.compareTo(BigDecimal.ZERO) <= 0) {
                result.put("allowed", false);
                result.put("blockedReason", "工序防错拦截：前序工序「" + prevName + "」尚未完成合格报工，禁止跳序报工");
                return result;
            }

            if (prevStep.checkPoint() == 1) {
                MesQualityRecordTable qrTable = MesQualityRecordTable.$;
                long passCount = sqlClient.createQuery(qrTable)
                        .where(qrTable.workOrderId().eq(workOrderId))
                        .where(qrTable.result().eq("PASS"))
                        .select(qrTable.count())
                        .fetchOne();
                if (passCount <= 0) {
                    result.put("allowed", false);
                    result.put("blockedReason", "质检防错拦截：前序必检工序「" + prevName + "」缺少合格质检放行记录");
                    return result;
                }
            }
        }
        return result;
    }

    /**
     * 提交工序报工，并执行工序防错校验 + 行锁并发保护 + 自动累计回写生产工单与派工进度
     */
    @Transactional(rollbackFor = Exception.class)
    public Long insertMesWorkReport(MesWorkReportSaveInput input) {
        MesWorkOrderTable woTable = MesWorkOrderTable.$;
        MesWorkOrder order = sqlClient.createQuery(woTable)
                .where(woTable.id().eq(input.getWorkOrderId()))
                .select(woTable)
                .forUpdate()
                .fetchOneOrNull();
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在");
        }
        if (MesWorkOrderService.STATUS_DRAFT.equals(order.status()) || MesWorkOrderService.STATUS_CLOSED.equals(order.status())) {
            throw new BusinessException(ResultCode.FAIL, "当前工单状态不允许报工: " + order.status());
        }

        if (input.getProcessId() != null) {
            Map<String, Object> poka = checkPokaYoke(input.getWorkOrderId(), input.getProcessId());
            if (Boolean.FALSE.equals(poka.get("allowed"))) {
                throw new BusinessException(ResultCode.FAIL, String.valueOf(poka.get("blockedReason")));
            }
        }

        BigDecimal qualified = input.getQualifiedQty() != null ? input.getQualifiedQty() : BigDecimal.ZERO;
        BigDecimal unqualified = input.getUnqualifiedQty() != null ? input.getUnqualifiedQty() : BigDecimal.ZERO;
        BigDecimal workHours = input.getWorkHours() != null ? input.getWorkHours() : BigDecimal.ZERO;
        String reportNo = StrUtil.isNotBlank(input.getReportNo())
                ? input.getReportNo().trim()
                : "RP" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
        LocalDateTime reportTime = input.getReportTime() != null ? input.getReportTime() : LocalDateTime.now();

        MesWorkReport report = MesWorkReportDraft.$.produce(input.toEntity(), draft -> {
            draft.setReportNo(reportNo);
            draft.setQualifiedQty(qualified);
            draft.setUnqualifiedQty(unqualified);
            draft.setWorkHours(workHours);
            draft.setOperatorName(CurrentUserContext.bindOperatorName(input.getOperatorName()));
            draft.setReportTime(reportTime);
        });

        Long reportId = sqlClient.saveCommand(report)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();

        applyWorkOrderDelta(order, qualified, unqualified, reportTime);

        // 联动回写关联工位派工单已完成量
        if (input.getProcessId() != null && qualified.compareTo(BigDecimal.ZERO) > 0) {
            MesDispatchTaskTable dt = MesDispatchTaskTable.$;
            List<MesDispatchTask> tasks = sqlClient.createQuery(dt)
                    .where(dt.workOrderId().eq(order.id()))
                    .where(dt.processId().eq(input.getProcessId()))
                    .where(dt.status().ne(MesDispatchTaskService.STATUS_COMPLETED))
                    .orderBy(dt.id().asc())
                    .select(dt)
                    .limit(1)
                    .forUpdate()
                    .execute();
            if (!tasks.isEmpty()) {
                MesDispatchTask task = tasks.get(0);
                BigDecimal nextCompleted = task.completedQty().add(qualified);
                boolean done = task.planQty().compareTo(BigDecimal.ZERO) > 0 && nextCompleted.compareTo(task.planQty()) >= 0;
                MesDispatchTask updatedTask = MesDispatchTaskDraft.$.produce(draft -> {
                    draft.setId(task.id());
                    draft.setCompletedQty(nextCompleted);
                    draft.setStatus(done ? MesDispatchTaskService.STATUS_COMPLETED : MesDispatchTaskService.STATUS_IN_PROGRESS);
                    if (task.actualStartTime() == null) draft.setActualStartTime(reportTime);
                    if (done) draft.setActualEndTime(reportTime);
                });
                sqlClient.saveCommand(updatedTask).setMode(SaveMode.UPDATE_ONLY).execute();
            }
        }
        return reportId;
    }

    /**
     * 修改报工并按差额同步冲销/回写工单完工数与报废数
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesWorkReport(MesWorkReportUpdateInput input) {
        MesWorkReport existing = sqlClient.findById(
                MesWorkReportFetcher.$.allScalarFields().workOrder(),
                input.getId()
        );
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "报工记录不存在");
        }
        BigDecimal oldQual = existing.qualifiedQty() != null ? existing.qualifiedQty() : BigDecimal.ZERO;
        BigDecimal oldUnqual = existing.unqualifiedQty() != null ? existing.unqualifiedQty() : BigDecimal.ZERO;
        BigDecimal newQual = input.getQualifiedQty() != null ? input.getQualifiedQty() : oldQual;
        BigDecimal newUnqual = input.getUnqualifiedQty() != null ? input.getUnqualifiedQty() : oldUnqual;

        boolean ok = sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;

        BigDecimal qualDelta = newQual.subtract(oldQual);
        BigDecimal unqualDelta = newUnqual.subtract(oldUnqual);
        if (ok && (qualDelta.compareTo(BigDecimal.ZERO) != 0 || unqualDelta.compareTo(BigDecimal.ZERO) != 0)) {
            MesWorkOrderTable woTable = MesWorkOrderTable.$;
            MesWorkOrder order = sqlClient.createQuery(woTable)
                    .where(woTable.id().eq(existing.workOrder().id()))
                    .select(woTable)
                    .forUpdate()
                    .fetchOneOrNull();
            if (order != null) {
                applyWorkOrderDelta(order, qualDelta, unqualDelta, LocalDateTime.now());
            }
        }
        return ok;
    }

    /**
     * 删除报工并反向冲销工单完工数、报废数与状态
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesWorkReportByIds(Long[] ids) {
        if (ids == null || ids.length == 0) return false;
        MesWorkReportTable rt = MesWorkReportTable.$;
        List<MesWorkReport> reports = sqlClient.createQuery(rt)
                .where(rt.id().in(Arrays.asList(ids)))
                .select(rt.fetch(MesWorkReportFetcher.$.allScalarFields().workOrder()))
                .execute();
        if (reports.isEmpty()) return false;

        Map<Long, BigDecimal> qualReversals = new LinkedHashMap<>();
        Map<Long, BigDecimal> unqualReversals = new LinkedHashMap<>();
        for (MesWorkReport r : reports) {
            long woId = r.workOrder().id();
            BigDecimal q = r.qualifiedQty() != null ? r.qualifiedQty() : BigDecimal.ZERO;
            BigDecimal u = r.unqualifiedQty() != null ? r.unqualifiedQty() : BigDecimal.ZERO;
            qualReversals.merge(woId, q.negate(), BigDecimal::add);
            unqualReversals.merge(woId, u.negate(), BigDecimal::add);
        }

        boolean deleted = sqlClient.deleteByIds(MesWorkReport.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;

        if (deleted) {
            MesWorkOrderTable woTable = MesWorkOrderTable.$;
            for (Long woId : qualReversals.keySet()) {
                MesWorkOrder order = sqlClient.createQuery(woTable)
                        .where(woTable.id().eq(woId))
                        .select(woTable)
                        .forUpdate()
                        .fetchOneOrNull();
                if (order != null) {
                    applyWorkOrderDelta(order, qualReversals.get(woId), unqualReversals.get(woId), LocalDateTime.now());
                }
            }
        }
        return deleted;
    }

    void applyWorkOrderDelta(MesWorkOrder order, BigDecimal qualDelta, BigDecimal unqualDelta, LocalDateTime eventTime) {
        BigDecimal newCompleted = order.completedQty().add(qualDelta);
        if (newCompleted.compareTo(BigDecimal.ZERO) < 0) newCompleted = BigDecimal.ZERO;
        BigDecimal newScrap = order.scrapQty().add(unqualDelta);
        if (newScrap.compareTo(BigDecimal.ZERO) < 0) newScrap = BigDecimal.ZERO;

        String nextStatus = order.status();
        LocalDateTime actualStart = order.actualStartTime();
        LocalDateTime actualEnd = order.actualEndTime();

        if (MesWorkOrderService.STATUS_RELEASED.equals(nextStatus) && qualDelta.compareTo(BigDecimal.ZERO) > 0) {
            nextStatus = MesWorkOrderService.STATUS_IN_PROGRESS;
            if (actualStart == null) actualStart = eventTime;
        }
        if (newCompleted.compareTo(order.planQty()) >= 0 && !MesWorkOrderService.STATUS_CLOSED.equals(nextStatus)) {
            nextStatus = MesWorkOrderService.STATUS_COMPLETED;
            actualEnd = eventTime;
        } else if (MesWorkOrderService.STATUS_COMPLETED.equals(nextStatus) && newCompleted.compareTo(order.planQty()) < 0) {
            nextStatus = MesWorkOrderService.STATUS_IN_PROGRESS;
            actualEnd = null;
        }

        BigDecimal finalCompleted = newCompleted;
        BigDecimal finalScrap = newScrap;
        String finalStatus = nextStatus;
        LocalDateTime finalActualStart = actualStart;
        LocalDateTime finalActualEnd = actualEnd;

        MesWorkOrder updatedOrder = MesWorkOrderDraft.$.produce(draft -> {
            draft.setId(order.id());
            draft.setCompletedQty(finalCompleted);
            draft.setScrapQty(finalScrap);
            draft.setStatus(finalStatus);
            if (finalActualStart != null) {
                draft.setActualStartTime(finalActualStart);
            }
            draft.setActualEndTime(finalActualEnd);
        });
        sqlClient.saveCommand(updatedOrder).setMode(SaveMode.UPDATE_ONLY).execute();
    }
}
