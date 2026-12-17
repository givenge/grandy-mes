package com.grandy.web.agent;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.*;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * MES 领域 AgentScope 工具集：
 * - 只读查询分析工具（readOnly = true）：直接查询数据库并汇总返回 JSON
 * - 受控写操作工具（readOnly = false）：校验登录用户权限后创建待确认动作，等待用户在确认弹窗中确认后落库
 */
@Component
@RequiredArgsConstructor
public class MesAgentTools {

    private final MesWorkOrderService workOrderService;
    private final MesWorkReportService workReportService;
    private final MesQualityRecordService qualityRecordService;
    private final MesExceptionService exceptionService;
    private final MesMaterialService materialService;
    private final MesBomService bomService;
    private final MesRouteService routeService;
    private final MesEquipmentService equipmentService;
    private final MesInventoryService inventoryService;
    private final MesTraceRecordService traceRecordService;
    private final MesDefectCodeService defectCodeService;
    private final MesDispatchTaskService dispatchTaskService;
    private final MesEquipmentOeeService equipmentOeeService;
    private final MesInspectionService inspectionService;
    private final MesAgentActionService actionService;

    @Tool(
            name = "get_production_summary",
            description = "获取当前生产总览：工单总数、各状态工单分布、总计划量、总完工量、总报废量及综合良率。",
            readOnly = true,
            concurrencySafe = true
    )
    public String getProductionSummary() {
        return JSON.toJSONString(workOrderService.getProductionSummary());
    }

    @Tool(
            name = "query_work_orders",
            description = "按条件查询生产工单列表（支持工单号模糊匹配和状态过滤，如 DRAFT/RELEASED/IN_PROGRESS/COMPLETED/CLOSED）。",
            readOnly = true,
            concurrencySafe = true
    )
    public String queryWorkOrders(
            @ToolParam(name = "orderNo", description = "工单编号关键字，可为空", required = false) String orderNo,
            @ToolParam(name = "status", description = "工单状态，可为空", required = false) String status
    ) {
        MesWorkOrderSpecification spec = new MesWorkOrderSpecification();
        if (StrUtil.isNotBlank(orderNo)) spec.setOrderNo(orderNo);
        if (StrUtil.isNotBlank(status)) spec.setStatus(status);
        List<MesWorkOrderPageView> list = workOrderService.selectMesWorkOrderList(spec);
        return JSON.toJSONString(list.size() > 20 ? list.subList(0, 20) : list);
    }

    @Tool(
            name = "query_exceptions_and_quality",
            description = "查询当前生产异常记录和质检记录，用于分析异常状态、等级分布和不良原因。",
            readOnly = true,
            concurrencySafe = true
    )
    public String queryExceptionsAndQuality(
            @ToolParam(name = "exceptionStatus", description = "异常状态过滤（OPEN/HANDLING/CLOSED），可为空", required = false) String exceptionStatus,
            @ToolParam(name = "qualityResult", description = "质检结果过滤（PASS/FAIL），可为空", required = false) String qualityResult
    ) {
        MesExceptionSpecification exSpec = new MesExceptionSpecification();
        if (StrUtil.isNotBlank(exceptionStatus)) exSpec.setStatus(exceptionStatus);
        List<MesExceptionPageView> exceptions = exceptionService.selectMesExceptionList(exSpec);

        MesQualityRecordSpecification qcSpec = new MesQualityRecordSpecification();
        if (StrUtil.isNotBlank(qualityResult)) qcSpec.setResult(qualityResult);
        List<MesQualityRecordPageView> qualities = qualityRecordService.selectMesQualityRecordList(qcSpec);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("exceptionCount", exceptions.size());
        result.put("exceptions", exceptions.size() > 15 ? exceptions.subList(0, 15) : exceptions);
        result.put("qualityCount", qualities.size());
        result.put("qualityRecords", qualities.size() > 15 ? qualities.subList(0, 15) : qualities);
        return JSON.toJSONString(result);
    }

    @Tool(
            name = "query_bom_and_route",
            description = "按物料编码或名称检索物料主数据、对应 BOM 明细及工艺路线。",
            readOnly = true,
            concurrencySafe = true
    )
    public String queryBomAndRoute(
            @ToolParam(name = "keyword", description = "物料名称关键字", required = false) String keyword,
            @ToolParam(name = "materialId", description = "物料ID，可为空", required = false) Long materialId
    ) {
        Map<String, Object> res = new LinkedHashMap<>();
        if (materialId != null) {
            res.put("material", materialService.selectMesMaterialById(materialId));
            res.put("boms", bomService.selectMesBomByMaterialId(materialId));
            MesRouteSpecification routeSpec = new MesRouteSpecification();
            routeSpec.setMaterialId(materialId);
            res.put("routes", routeService.selectMesRouteList(routeSpec));
            return JSON.toJSONString(res);
        }
        MesMaterialSpecification mSpec = new MesMaterialSpecification();
        if (StrUtil.isNotBlank(keyword)) mSpec.setMaterialName(keyword);
        List<MesMaterialPageView> materials = materialService.selectMesMaterialList(mSpec);
        res.put("materials", materials.size() > 15 ? materials.subList(0, 15) : materials);
        return JSON.toJSONString(res);
    }

    @Tool(
            name = "query_equipment_and_inventory",
            description = "查询设备运行状态与线边库存情况，自动标出低于安全库存的预警物料。",
            readOnly = true,
            concurrencySafe = true
    )
    public String queryEquipmentAndInventory(
            @ToolParam(name = "equipmentStatus", description = "设备状态过滤（RUNNING/IDLE/MAINTENANCE/FAULT），可为空", required = false) String equipmentStatus
    ) {
        MesEquipmentSpecification eqSpec = new MesEquipmentSpecification();
        if (StrUtil.isNotBlank(equipmentStatus)) eqSpec.setStatus(equipmentStatus);
        List<MesEquipmentPageView> equipments = equipmentService.selectMesEquipmentList(eqSpec);

        List<MesInventoryPageView> inventories = inventoryService.selectMesInventoryList(new MesInventorySpecification());
        List<MesInventoryPageView> lowStocks = inventories.stream()
                .filter(inv -> inv.getSafetyStock() != null && inv.getQty() != null
                        && inv.getQty().compareTo(inv.getSafetyStock()) < 0)
                .toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("equipmentCount", equipments.size());
        res.put("equipments", equipments.size() > 15 ? equipments.subList(0, 15) : equipments);
        res.put("inventoryCount", inventories.size());
        res.put("lowStockAlerts", lowStocks);
        return JSON.toJSONString(res);
    }

    @Tool(
            name = "trace_production",
            description = "正反向生产追溯查询。direction=FORWARD 时按原料/关键件批次号追去向（影响了哪些工单和成品SN）；direction=BACKWARD 时按成品SN、生产批次号或工单号追来源（用了哪些原料批次、工序、工位、设备及相关质检异常）。",
            readOnly = true,
            concurrencySafe = true
    )
    public String traceProduction(
            @ToolParam(name = "direction", description = "追溯方向：FORWARD（正向追去向）或 BACKWARD（反向追来源）") String direction,
            @ToolParam(name = "keyword", description = "查询关键字，如原料批次号 LOT-261210、成品SN SN-GD3000-261217-0001 或工单号 WO20261217002") String keyword
    ) {
        return JSON.toJSONString(traceRecordService.trace(direction, keyword));
    }

    @Tool(
            name = "check_work_order_kitting",
            description = "执行生产工单 BOM 齐套检查，按剩余计划量×BOM单耗×(1+损耗率)对比线边可用库存，返回齐套率与缺料清单。",
            readOnly = true,
            concurrencySafe = true
    )
    public String checkWorkOrderKitting(
            @ToolParam(name = "workOrderId", description = "生产工单ID，可为空（若提供 orderNo）", required = false) Long workOrderId,
            @ToolParam(name = "orderNo", description = "生产工单编号，如 WO20261217004，可为空", required = false) String orderNo
    ) {
        Long targetId = workOrderId;
        if (targetId == null && StrUtil.isNotBlank(orderNo)) {
            MesWorkOrderSpecification spec = new MesWorkOrderSpecification();
            spec.setOrderNo(orderNo.trim());
            List<MesWorkOrderPageView> list = workOrderService.selectMesWorkOrderList(spec);
            if (list.isEmpty()) {
                return JSON.toJSONString(Map.of("error", "未找到工单: " + orderNo));
            }
            targetId = list.get(0).getId();
        }
        if (targetId == null) {
            return JSON.toJSONString(Map.of("error", "请提供 workOrderId 或 orderNo"));
        }
        return JSON.toJSONString(workOrderService.checkKitting(targetId));
    }

    @Tool(
            name = "get_defect_pareto",
            description = "获取不良原因柏拉图（Pareto）Top N 统计数据，用于质量改进与缺陷归因分析。",
            readOnly = true,
            concurrencySafe = true
    )
    public String getDefectPareto(
            @ToolParam(name = "topN", description = "返回前 N 项不良原因，默认 10", required = false) Integer topN
    ) {
        return JSON.toJSONString(defectCodeService.getDefectPareto(topN != null ? topN : 10));
    }

    @Tool(
            name = "draft_work_order",
            description = "创建生产工单草稿（受控写操作：权限校验通过后发起待确认操作，需用户在确认弹窗中确认后才真正落库）。",
            readOnly = false
    )
    public String draftWorkOrder(
            @ToolParam(name = "materialId", description = "产品物料ID") Long materialId,
            @ToolParam(name = "planQty", description = "计划生产数量") BigDecimal planQty,
            @ToolParam(name = "workshopId", description = "生产车间ID，可为空", required = false) Long workshopId,
            @ToolParam(name = "routeId", description = "工艺路线ID，可为空", required = false) Long routeId,
            @ToolParam(name = "priority", description = "优先级（1高 2中 3低），默认2", required = false) Integer priority,
            @ToolParam(name = "remark", description = "备注", required = false) String remark,
            AgentRequestContext ctx
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("materialId", materialId);
        payload.put("planQty", planQty);
        if (workshopId != null) payload.put("workshopId", workshopId);
        if (routeId != null) payload.put("routeId", routeId);
        payload.put("priority", priority != null ? priority : 2);
        if (StrUtil.isNotBlank(remark)) payload.put("remark", remark);

        MesAgentActionService.PendingAction action = actionService.createPendingAction(
                ctx,
                "draft_work_order",
                "mes:workOrder:add",
                "创建生产工单草稿",
                "物料ID " + materialId + "，计划数量 " + planQty,
                payload
        );
        return formatPendingActionResponse(action);
    }

    @Tool(
            name = "submit_work_report",
            description = "提交工序报工（受控写操作：权限校验通过后发起待确认操作，需用户在确认弹窗中确认后执行并回写工单进度）。",
            readOnly = false
    )
    public String submitWorkReport(
            @ToolParam(name = "workOrderId", description = "生产工单ID") Long workOrderId,
            @ToolParam(name = "qualifiedQty", description = "合格数量") BigDecimal qualifiedQty,
            @ToolParam(name = "unqualifiedQty", description = "不良数量，默认0", required = false) BigDecimal unqualifiedQty,
            @ToolParam(name = "workHours", description = "工时（小时），默认0", required = false) BigDecimal workHours,
            @ToolParam(name = "batchNo", description = "批次号", required = false) String batchNo,
            @ToolParam(name = "remark", description = "备注", required = false) String remark,
            AgentRequestContext ctx
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workOrderId", workOrderId);
        payload.put("qualifiedQty", qualifiedQty);
        payload.put("unqualifiedQty", unqualifiedQty != null ? unqualifiedQty : BigDecimal.ZERO);
        payload.put("workHours", workHours != null ? workHours : BigDecimal.ZERO);
        if (StrUtil.isNotBlank(batchNo)) payload.put("batchNo", batchNo);
        if (StrUtil.isNotBlank(remark)) payload.put("remark", remark);

        MesAgentActionService.PendingAction action = actionService.createPendingAction(
                ctx,
                "submit_work_report",
                "mes:workReport:add",
                "提交工序报工",
                "工单ID " + workOrderId + "，合格 " + qualifiedQty + "，不良 " + payload.get("unqualifiedQty"),
                payload
        );
        return formatPendingActionResponse(action);
    }

    @Tool(
            name = "report_exception",
            description = "登记生产异常并在高等级时触发告警消息（受控写操作：权限校验通过后发起待确认操作）。",
            readOnly = false
    )
    public String reportException(
            @ToolParam(name = "title", description = "异常标题") String title,
            @ToolParam(name = "exceptionType", description = "异常类型：EQUIPMENT/MATERIAL/QUALITY/PROCESS", required = false) String exceptionType,
            @ToolParam(name = "severity", description = "严重等级：LOW/MEDIUM/HIGH/CRITICAL", required = false) String severity,
            @ToolParam(name = "workOrderId", description = "关联工单ID", required = false) Long workOrderId,
            @ToolParam(name = "description", description = "异常详细描述", required = false) String description,
            AgentRequestContext ctx
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", title);
        payload.put("exceptionType", StrUtil.isNotBlank(exceptionType) ? exceptionType : "PROCESS");
        payload.put("severity", StrUtil.isNotBlank(severity) ? severity : "MEDIUM");
        if (workOrderId != null) payload.put("workOrderId", workOrderId);
        if (StrUtil.isNotBlank(description)) payload.put("description", description);

        MesAgentActionService.PendingAction action = actionService.createPendingAction(
                ctx,
                "report_exception",
                "mes:exception:add",
                "登记生产异常",
                "[" + payload.get("severity") + "] " + title,
                payload
        );
        return formatPendingActionResponse(action);
    }

    @Tool(
            name = "request_material_issue",
            description = "发起线边领料出库（受控写操作：权限校验通过后发起待确认操作，确认后扣减线边库存）。",
            readOnly = false
    )
    public String requestMaterialIssue(
            @ToolParam(name = "materialId", description = "物料ID") Long materialId,
            @ToolParam(name = "qty", description = "领料数量") BigDecimal qty,
            @ToolParam(name = "workOrderId", description = "关联工单ID", required = false) Long workOrderId,
            @ToolParam(name = "location", description = "库位编码，默认DEFAULT", required = false) String location,
            @ToolParam(name = "batchNo", description = "批次号", required = false) String batchNo,
            @ToolParam(name = "remark", description = "备注", required = false) String remark,
            AgentRequestContext ctx
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("materialId", materialId);
        payload.put("qty", qty);
        if (workOrderId != null) payload.put("workOrderId", workOrderId);
        payload.put("location", StrUtil.isNotBlank(location) ? location : "DEFAULT");
        if (StrUtil.isNotBlank(batchNo)) payload.put("batchNo", batchNo);
        if (StrUtil.isNotBlank(remark)) payload.put("remark", remark);

        MesAgentActionService.PendingAction action = actionService.createPendingAction(
                ctx,
                "request_material_issue",
                "mes:inventory:txn",
                "线边领料出库",
                "物料ID " + materialId + "，数量 " + qty + "，库位 " + payload.get("location"),
                payload
        );
        return formatPendingActionResponse(action);
    }

    @Tool(
            name = "get_schedule_overview",
            description = "获取工位排产与派工总览：各状态派工数量、工位任务负荷、延期预警任务及排产明细，用于排产调度分析。",
            readOnly = true,
            concurrencySafe = true
    )
    public String getScheduleOverview(
            @ToolParam(name = "status", description = "派工状态过滤：PENDING/IN_PROGRESS/PAUSED/COMPLETED，可为空", required = false) String status
    ) {
        return JSON.toJSONString(dispatchTaskService.getGanttSchedule(status, null));
    }

    @Tool(
            name = "get_equipment_oee",
            description = "获取设备 OEE（时间稼动率、性能稼动率、良品率、综合 OEE）及停机原因分布，用于设备效率瓶颈分析。",
            readOnly = true,
            concurrencySafe = true
    )
    public String getEquipmentOee() {
        return JSON.toJSONString(equipmentOeeService.getOeeDashboard(null));
    }

    @Tool(
            name = "run_plant_inspection",
            description = "执行全厂综合巡检与异常归因，一次性汇总延期派工、未闭环异常、高频不良、故障/低OEE设备及安全库存预警。",
            readOnly = true,
            concurrencySafe = true
    )
    public String runPlantInspection() {
        return JSON.toJSONString(inspectionService.runInspectionBrief(null, false));
    }

    private String formatPendingActionResponse(MesAgentActionService.PendingAction action) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("requiresConfirmation", true);
        result.put("actionId", action.getActionId());
        result.put("toolName", action.getToolName());
        result.put("title", action.getTitle());
        result.put("summary", action.getSummary());
        result.put("payload", action.getPayload());
        result.put("hint", "已生成待确认操作，请告知用户在确认弹窗中确认后执行。");
        return JSON.toJSONString(result);
    }
}
