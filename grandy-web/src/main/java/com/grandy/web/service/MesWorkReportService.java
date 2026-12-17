package com.grandy.web.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.*;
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
     * 提交工序报工，并执行工序防错校验 + 自动累计回写生产工单的完工数量、报废数量与状态
     */
    @Transactional(rollbackFor = Exception.class)
    public Long insertMesWorkReport(MesWorkReportSaveInput input) {
        MesWorkOrder order = sqlClient.findById(MesWorkOrder.class, input.getWorkOrderId());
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
            draft.setReportTime(reportTime);
        });

        Long reportId = sqlClient.saveCommand(report)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();

        BigDecimal newCompleted = order.completedQty().add(qualified);
        BigDecimal newScrap = order.scrapQty().add(unqualified);
        String nextStatus = order.status();
        LocalDateTime actualStart = order.actualStartTime();
        LocalDateTime actualEnd = order.actualEndTime();

        if (MesWorkOrderService.STATUS_RELEASED.equals(nextStatus)) {
            nextStatus = MesWorkOrderService.STATUS_IN_PROGRESS;
            if (actualStart == null) {
                actualStart = reportTime;
            }
        }
        if (newCompleted.compareTo(order.planQty()) >= 0) {
            nextStatus = MesWorkOrderService.STATUS_COMPLETED;
            actualEnd = reportTime;
        }

        String finalStatus = nextStatus;
        LocalDateTime finalActualStart = actualStart;
        LocalDateTime finalActualEnd = actualEnd;
        MesWorkOrder updatedOrder = MesWorkOrderDraft.$.produce(draft -> {
            draft.setId(order.id());
            draft.setCompletedQty(newCompleted);
            draft.setScrapQty(newScrap);
            draft.setStatus(finalStatus);
            if (finalActualStart != null) {
                draft.setActualStartTime(finalActualStart);
            }
            if (finalActualEnd != null) {
                draft.setActualEndTime(finalActualEnd);
            }
        });
        sqlClient.saveCommand(updatedOrder).setMode(SaveMode.UPDATE_ONLY).execute();
        return reportId;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesWorkReport(MesWorkReportUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesWorkReportByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesWorkReport.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
