package com.grandy.web.agent;

import cn.hutool.core.date.DateUtil;
import com.grandy.web.domain.Message;
import com.grandy.web.domain.MessageDraft;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * MES 智能体主动定时巡检与异常归因服务：
 * 汇总工单进度、延期派工、高等级未闭环异常、缺陷柏拉图、低 OEE/故障设备与安全库存预警，
 * 生成结构化巡检简报并推送至系统消息中心（sys_message）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MesInspectionService {

    private final MesWorkOrderService workOrderService;
    private final MesDispatchTaskService dispatchTaskService;
    private final MesExceptionService exceptionService;
    private final MesDefectCodeService defectCodeService;
    private final MesEquipmentService equipmentService;
    private final MesEquipmentOeeService oeeService;
    private final MesInventoryService inventoryService;
    private final MessageService messageService;

    @Value("${mes.agent.inspection.enabled:true}")
    private boolean inspectionEnabled;

    private volatile Map<String, Object> latestBrief;

    @Scheduled(cron = "${mes.agent.inspection.cron:0 0 8,14,20 * * ?}")
    public void scheduledInspection() {
        if (!inspectionEnabled) return;
        try {
            log.info("开始执行 MES 定时智能巡检...");
            runInspectionBrief(1L, true);
        } catch (Exception e) {
            log.warn("MES 定时巡检执行失败: {}", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> runInspectionBrief(Long receiverId, boolean pushMessage) {
        Map<String, Object> prodSummary = workOrderService.getProductionSummary();
        Map<String, Object> gantt = dispatchTaskService.getGanttSchedule(null, null);
        Map<String, Object> ganttSummary = (Map<String, Object>) gantt.getOrDefault("summary", Map.of());
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) gantt.getOrDefault("tasks", List.of());

        List<MesExceptionPageView> exceptions = exceptionService.selectMesExceptionList(new MesExceptionSpecification());
        List<MesExceptionPageView> openExceptions = exceptions.stream()
                .filter(e -> !"CLOSED".equalsIgnoreCase(e.getStatus()))
                .toList();

        Map<String, Object> pareto = defectCodeService.getDefectPareto(3);
        List<Map<String, Object>> topDefects = (List<Map<String, Object>>) pareto.getOrDefault("items", List.of());

        List<MesEquipmentPageView> equipments = equipmentService.selectMesEquipmentList(new MesEquipmentSpecification());
        List<MesEquipmentPageView> faultEquipments = equipments.stream()
                .filter(e -> "FAULT".equalsIgnoreCase(e.getStatus()))
                .toList();

        Map<String, Object> oeeDashboard = oeeService.getOeeDashboard(null);
        Map<String, Object> oeeSummary = (Map<String, Object>) oeeDashboard.getOrDefault("summary", Map.of());
        List<Map<String, Object>> eqOees = (List<Map<String, Object>>) oeeDashboard.getOrDefault("equipmentComparison", List.of());
        List<Map<String, Object>> lowOeeEqs = eqOees.stream()
                .filter(e -> ((Number) e.getOrDefault("oeeRate", 100)).doubleValue() < 75.0)
                .toList();

        List<MesInventoryPageView> inventories = inventoryService.selectMesInventoryList(new MesInventorySpecification());
        List<MesInventoryPageView> lowStocks = inventories.stream()
                .filter(i -> i.getSafetyStock() != null && i.getQty() != null
                        && i.getQty().compareTo(i.getSafetyStock()) < 0)
                .toList();

        int overdueDispatch = ((Number) ganttSummary.getOrDefault("overdueCount", 0)).intValue();
        int riskCount = overdueDispatch + openExceptions.size() + faultEquipments.size() + lowOeeEqs.size() + lowStocks.size();
        String riskLevel = riskCount >= 6 ? "HIGH" : riskCount >= 3 ? "MEDIUM" : "LOW";

        List<String> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        if (overdueDispatch > 0) {
            List<String> overdueNos = tasks.stream()
                    .filter(t -> Boolean.TRUE.equals(t.get("overdue")))
                    .map(t -> String.valueOf(t.get("taskNo")) + "(" + t.get("orderNo") + ")")
                    .limit(5)
                    .toList();
            findings.add("延期派工任务 **" + overdueDispatch + "** 项：" + String.join("、", overdueNos));
            recommendations.add("优先调整延期工位班次或分流至空闲工位，避免影响主工单交期。");
        }
        if (!openExceptions.isEmpty()) {
            long highSev = openExceptions.stream()
                    .filter(e -> "HIGH".equalsIgnoreCase(e.getSeverity()) || "CRITICAL".equalsIgnoreCase(e.getSeverity()))
                    .count();
            findings.add("未闭环生产异常 **" + openExceptions.size() + "** 项（其中高等级 **" + highSev + "** 项）");
            recommendations.add("立即跟进高等级异常责任人并核查关联工单是否需要隔离复检。");
        }
        if (!faultEquipments.isEmpty() || !lowOeeEqs.isEmpty()) {
            findings.add("故障设备 **" + faultEquipments.size() + "** 台，低 OEE(<75%) 设备 **" + lowOeeEqs.size() + "** 台（平均 OEE **"
                    + oeeSummary.getOrDefault("avgOee", 0) + "%**）");
            recommendations.add("对低 OEE 及故障设备安排预防性维护，并核查主要停机原因占比。");
        }
        if (!lowStocks.isEmpty()) {
            List<String> lowNames = lowStocks.stream()
                    .map(i -> i.getMaterialName() + "(" + i.getQty() + "/" + i.getSafetyStock() + ")")
                    .limit(5)
                    .toList();
            findings.add("低于安全库存物料 **" + lowStocks.size() + "** 项：" + String.join("、", lowNames));
            recommendations.add("执行待下达工单的 BOM 齐套检查，并及时发起线边补料。");
        }
        if (!topDefects.isEmpty()) {
            Map<String, Object> top1 = topDefects.get(0);
            findings.add("高频不良 Top1：**" + top1.get("defect") + "**（占比 " + top1.get("ratioPercent") + "%）");
            recommendations.add("围绕高频缺陷制定过程防错与首件加严抽检措施。");
        }
        if (findings.isEmpty()) {
            findings.add("当前产线运行平稳，无延期派工、故障设备或低库存预警。");
            recommendations.add("保持当前排产节奏与常规点检频率。");
        }

        String inspectTime = DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss");
        StringBuilder md = new StringBuilder();
        md.append("### MES 全厂智能巡检简报（").append(inspectTime).append("）\n\n");
        md.append("- **综合风险等级**：`").append(riskLevel).append("`（风险项总数：").append(riskCount).append("）\n");
        md.append("- **生产总览**：工单总数 ").append(prodSummary.getOrDefault("totalOrders", 0))
                .append("，综合良率 **").append(prodSummary.getOrDefault("yieldRatePercent", BigDecimal.ZERO)).append("%**，平均 OEE **")
                .append(oeeSummary.getOrDefault("avgOee", 0)).append("%**\n\n");
        md.append("#### 重点发现\n");
        for (int i = 0; i < findings.size(); i++) {
            md.append(i + 1).append(". ").append(findings.get(i)).append("\n");
        }
        md.append("\n#### 归因与处置建议\n");
        for (int i = 0; i < recommendations.size(); i++) {
            md.append(i + 1).append(". ").append(recommendations.get(i)).append("\n");
        }

        Map<String, Object> brief = new LinkedHashMap<>();
        brief.put("inspectTime", inspectTime);
        brief.put("riskLevel", riskLevel);
        brief.put("riskCount", riskCount);
        brief.put("overdueDispatchCount", overdueDispatch);
        brief.put("openExceptionCount", openExceptions.size());
        brief.put("faultEquipmentCount", faultEquipments.size());
        brief.put("lowOeeEquipmentCount", lowOeeEqs.size());
        brief.put("lowStockCount", lowStocks.size());
        brief.put("avgOee", oeeSummary.getOrDefault("avgOee", 0));
        brief.put("yieldRate", prodSummary.getOrDefault("yieldRatePercent", 0));
        brief.put("findings", findings);
        brief.put("recommendations", recommendations);
        brief.put("markdown", md.toString());

        this.latestBrief = brief;

        if (pushMessage && receiverId != null) {
            try {
                Message msg = MessageDraft.$.produce(draft -> {
                    draft.setType("INSPECTION");
                    draft.setTitle("[" + riskLevel + "] MES 智能巡检简报 (" + DateUtil.format(new Date(), "MM-dd HH:mm") + ")");
                    draft.setContent(md.toString());
                    draft.applyReceiver(u -> u.setId(receiverId));
                    draft.setRead(false);
                    draft.setExtras(Map.of("riskLevel", riskLevel, "riskCount", riskCount, "generatedAt", LocalDateTime.now().toString()));
                });
                messageService.sendMessage(msg);
            } catch (Exception e) {
                log.warn("推送巡检简报至消息中心失败: {}", e.getMessage());
            }
        }
        return brief;
    }

    public Map<String, Object> getLatestBrief() {
        if (latestBrief == null) {
            return runInspectionBrief(null, false);
        }
        return latestBrief;
    }
}
