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
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MesDispatchTaskService {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_PAUSED = "PAUSED";
    public static final String STATUS_COMPLETED = "COMPLETED";

    private final JSqlClient sqlClient;

    public MesDispatchTaskDetailView selectMesDispatchTaskById(Long id) {
        return sqlClient.findById(MesDispatchTaskDetailView.class, id);
    }

    public Page<MesDispatchTaskPageView> selectMesDispatchTaskPage(MesDispatchTaskSpecification spec, PageQuery pageQuery) {
        MesDispatchTaskTable table = MesDispatchTaskTable.$;
        Long scopedWorkshopId = CurrentUserContext.scopedWorkshopId();
        return sqlClient.createQuery(table)
                .where(spec)
                .whereIf(scopedWorkshopId != null, () -> table.workshopId().eq(scopedWorkshopId))
                .orderBy(table.planStartTime().asc(), table.id().desc())
                .select(table.fetch(MesDispatchTaskPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesDispatchTaskPageView> selectMesDispatchTaskList(MesDispatchTaskSpecification spec) {
        MesDispatchTaskTable table = MesDispatchTaskTable.$;
        Long scopedWorkshopId = CurrentUserContext.scopedWorkshopId();
        return sqlClient.createQuery(table)
                .where(spec)
                .whereIf(scopedWorkshopId != null, () -> table.workshopId().eq(scopedWorkshopId))
                .orderBy(table.planStartTime().asc(), table.id().desc())
                .select(table.fetch(MesDispatchTaskPageView.class))
                .execute();
    }

    /**
     * 获取排产甘特图数据与工位负荷/延期预警统计
     */
    public Map<String, Object> getGanttSchedule(String status, Long workshopId) {
        MesDispatchTaskTable table = MesDispatchTaskTable.$;
        Long effectiveWorkshopId = workshopId != null ? workshopId : CurrentUserContext.scopedWorkshopId();
        List<MesDispatchTaskPageView> tasks = sqlClient.createQuery(table)
                .whereIf(StrUtil.isNotBlank(status), () -> table.status().eq(status.trim()))
                .whereIf(effectiveWorkshopId != null, () -> table.workshopId().eq(effectiveWorkshopId))
                .orderBy(table.planStartTime().asc(), table.id().asc())
                .select(table.fetch(MesDispatchTaskPageView.class))
                .execute();

        LocalDateTime now = LocalDateTime.now();
        int pending = 0;
        int inProgress = 0;
        int paused = 0;
        int completed = 0;
        int overdueCount = 0;

        Set<String> stations = new LinkedHashSet<>();
        List<Map<String, Object>> ganttItems = new ArrayList<>();
        Map<String, Integer> stationLoad = new LinkedHashMap<>();

        for (MesDispatchTaskPageView t : tasks) {
            boolean overdue = !STATUS_COMPLETED.equals(t.getStatus())
                    && t.getPlanEndTime() != null
                    && t.getPlanEndTime().isBefore(now);
            if (overdue) overdueCount++;
            switch (t.getStatus()) {
                case STATUS_PENDING -> pending++;
                case STATUS_IN_PROGRESS -> inProgress++;
                case STATUS_PAUSED -> paused++;
                case STATUS_COMPLETED -> completed++;
                default -> {}
            }
            String stationLabel = StrUtil.isNotBlank(t.getStationName())
                    ? t.getStationName()
                    : (StrUtil.isNotBlank(t.getProcessName()) ? t.getProcessName() + "（未指定工位）" : "未分配工位");
            stations.add(stationLabel);
            if (!STATUS_COMPLETED.equals(t.getStatus())) {
                stationLoad.merge(stationLabel, 1, Integer::sum);
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", t.getId());
            item.put("taskNo", t.getTaskNo());
            item.put("workOrderId", t.getWorkOrderId());
            item.put("orderNo", t.getOrderNo());
            item.put("materialName", t.getMaterialName());
            item.put("processId", t.getProcessId());
            item.put("processName", t.getProcessName());
            item.put("sopTitle", t.getSopTitle());
            item.put("sopUrl", t.getSopUrl());
            item.put("sopContent", t.getSopContent());
            item.put("workshopName", t.getWorkshopName());
            item.put("stationName", stationLabel);
            item.put("equipmentName", t.getEquipmentName());
            item.put("shiftName", t.getShiftName());
            item.put("operatorName", t.getOperatorName());
            item.put("planQty", t.getPlanQty());
            item.put("completedQty", t.getCompletedQty());
            item.put("planStartTime", t.getPlanStartTime());
            item.put("planEndTime", t.getPlanEndTime());
            item.put("actualStartTime", t.getActualStartTime());
            item.put("actualEndTime", t.getActualEndTime());
            item.put("priority", t.getPriority());
            item.put("status", t.getStatus());
            item.put("overdue", overdue);
            item.put("remark", t.getRemark());
            ganttItems.add(item);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", tasks.size());
        summary.put("pending", pending);
        summary.put("inProgress", inProgress);
        summary.put("paused", paused);
        summary.put("completed", completed);
        summary.put("overdueCount", overdueCount);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("workstations", new ArrayList<>(stations));
        result.put("stationLoad", stationLoad);
        result.put("tasks", ganttItems);
        return result;
    }

    /**
     * 按工单工艺路线自动拆分生成工位派工任务单
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Long> autoScheduleWorkOrder(Long workOrderId, LocalDateTime baseStartTime, String shiftName) {
        MesWorkOrder order = sqlClient.findById(
                MesWorkOrderFetcher.$.allScalarFields().route().workshop(),
                workOrderId
        );
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在");
        }
        if (order.route() == null) {
            throw new BusinessException(ResultCode.FAIL, "该工单未绑定工艺路线，无法自动排产");
        }

        MesRouteStepTable stepTable = MesRouteStepTable.$;
        List<MesRouteStep> steps = sqlClient.createQuery(stepTable)
                .where(stepTable.routeId().eq(order.route().id()))
                .orderBy(stepTable.stepOrder().asc())
                .select(stepTable.fetch(MesRouteStepFetcher.$.allScalarFields().process(MesProcessFetcher.$.allScalarFields())))
                .execute();
        if (steps.isEmpty()) {
            throw new BusinessException(ResultCode.FAIL, "工单关联的工艺路线下无工序步骤");
        }

        // 查询已有派工工序，避免重复排产
        MesDispatchTaskTable dt = MesDispatchTaskTable.$;
        List<Long> existingProcessIds = sqlClient.createQuery(dt)
                .where(dt.workOrderId().eq(workOrderId))
                .select(dt.processId())
                .execute();
        Set<Long> scheduledSet = new HashSet<>(existingProcessIds);

        // 查询可用工位列表用于轮询分配
        MesWorkstationTable stTable = MesWorkstationTable.$;
        List<MesWorkstation> stations = sqlClient.createQuery(stTable)
                .whereIf(order.workshop() != null, () -> stTable.workshopId().eq(order.workshop().id()))
                .orderBy(stTable.id().asc())
                .select(stTable)
                .execute();

        LocalDateTime cursor = baseStartTime != null
                ? baseStartTime
                : (order.planStartTime() != null ? order.planStartTime() : LocalDateTime.now().withMinute(0).withSecond(0).withNano(0));
        String shift = StrUtil.isNotBlank(shiftName) ? shiftName.trim() : "白班";
        List<Long> createdIds = new ArrayList<>();

        int idx = 0;
        for (MesRouteStep step : steps) {
            long processId = step.process().id();
            if (scheduledSet.contains(processId)) {
                idx++;
                continue;
            }
            BigDecimal unitMinutes = step.standardTime() != null && step.standardTime().compareTo(BigDecimal.ZERO) > 0
                    ? step.standardTime()
                    : (step.process().standardTime() != null ? step.process().standardTime() : BigDecimal.valueOf(5));
            long totalMinutes = unitMinutes.multiply(order.planQty())
                    .setScale(0, RoundingMode.CEILING)
                    .longValue();
            long durationMinutes = Math.max(60L, Math.min(totalMinutes, 24L * 60L));

            LocalDateTime start = cursor;
            LocalDateTime end = start.plusMinutes(durationMinutes);
            cursor = end;

            Long stationId = stations.isEmpty() ? null : stations.get(idx % stations.size()).id();
            String taskNo = "DP" + DateUtil.format(new Date(), "yyyyMMddHHmmss")
                    + String.format("%02d", step.stepOrder())
                    + IdUtil.fastSimpleUUID().substring(0, 2).toUpperCase();

            MesDispatchTask task = MesDispatchTaskDraft.$.produce(draft -> {
                draft.setTaskNo(taskNo);
                draft.applyWorkOrder(o -> o.setId(workOrderId));
                draft.applyProcess(p -> p.setId(processId));
                if (order.workshop() != null) {
                    draft.applyWorkshop(w -> w.setId(order.workshop().id()));
                }
                if (stationId != null) {
                    draft.applyWorkstation(s -> s.setId(stationId));
                }
                draft.setShiftName(shift);
                draft.setPlanQty(order.planQty());
                draft.setCompletedQty(BigDecimal.ZERO);
                draft.setPlanStartTime(start);
                draft.setPlanEndTime(end);
                draft.setPriority(Math.min(9, Math.max(1, order.priority() * 2 + 1)));
                draft.setStatus(STATUS_PENDING);
                draft.setRemark("按工艺路线自动排产（第" + step.stepOrder() + "道工序）");
            });

            Long id = sqlClient.saveCommand(task)
                    .setMode(SaveMode.INSERT_ONLY)
                    .execute()
                    .getModifiedEntity()
                    .id();
            createdIds.add(id);
            idx++;
        }

        if (createdIds.isEmpty()) {
            throw new BusinessException(ResultCode.FAIL, "该工单的所有工艺步骤均已生成派工单");
        }
        return createdIds;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesDispatchTask(MesDispatchTaskSaveInput input) {
        if (input.getPlanEndTime().isBefore(input.getPlanStartTime())) {
            throw new BusinessException(ResultCode.FAIL, "计划结束时间不能早于计划开始时间");
        }
        String taskNo = StrUtil.isNotBlank(input.getTaskNo())
                ? input.getTaskNo().trim()
                : "DP" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();

        MesDispatchTask entity = MesDispatchTaskDraft.$.produce(input.toEntity(), draft -> {
            draft.setTaskNo(taskNo);
            if (StrUtil.isBlank(input.getShiftName())) {
                draft.setShiftName("白班");
            }
            if (input.getPlanQty() == null) {
                draft.setPlanQty(BigDecimal.ZERO);
            }
            if (input.getCompletedQty() == null) {
                draft.setCompletedQty(BigDecimal.ZERO);
            }
            if (input.getPriority() == null) {
                draft.setPriority(5);
            }
            if (StrUtil.isBlank(input.getStatus())) {
                draft.setStatus(STATUS_PENDING);
            }
        });
        return sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesDispatchTask(MesDispatchTaskUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean startTask(Long id) {
        MesDispatchTask task = sqlClient.findById(MesDispatchTask.class, id);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "派工单不存在");
        }
        if (STATUS_COMPLETED.equals(task.status())) {
            throw new BusinessException(ResultCode.FAIL, "已完工任务无法再次开工");
        }
        MesDispatchTask updated = MesDispatchTaskDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus(STATUS_IN_PROGRESS);
            if (task.actualStartTime() == null) {
                draft.setActualStartTime(LocalDateTime.now());
            }
        });
        return sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute().getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean pauseTask(Long id) {
        MesDispatchTask task = sqlClient.findById(MesDispatchTask.class, id);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "派工单不存在");
        }
        if (!STATUS_IN_PROGRESS.equals(task.status())) {
            throw new BusinessException(ResultCode.FAIL, "仅执行中的派工单允许暂停");
        }
        MesDispatchTask updated = MesDispatchTaskDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus(STATUS_PAUSED);
        });
        return sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute().getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean completeTask(Long id) {
        MesDispatchTask task = sqlClient.findById(MesDispatchTask.class, id);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "派工单不存在");
        }
        MesDispatchTask updated = MesDispatchTaskDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus(STATUS_COMPLETED);
            draft.setCompletedQty(task.planQty());
            if (task.actualStartTime() == null) {
                draft.setActualStartTime(LocalDateTime.now());
            }
            draft.setActualEndTime(LocalDateTime.now());
        });
        return sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute().getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesDispatchTaskByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesDispatchTask.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
