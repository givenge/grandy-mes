package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.StrUtil;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.annotation.RateLimit;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.MesInventoryTxnSaveInput;
import com.grandy.web.domain.dto.MesWorkOrderSaveInput;
import com.grandy.web.service.MesInventoryTxnService;
import com.grandy.web.service.MesWorkOrderService;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 外围 ERP / WMS 轻量集成网关：
 * - POST /mes/integration/erp/workOrderSync：幂等接收 ERP 生产订单并下发至 MES 工单
 * - POST /mes/integration/wms/finishedInbound：工单完工成品入库回传至线边/成品库
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/integration")
public class MesIntegrationController {

    private final JSqlClient sqlClient;
    private final MesWorkOrderService workOrderService;
    private final MesInventoryTxnService inventoryTxnService;

    @RateLimit(key = "rate:erp:sync:", windowSeconds = 60, maxRequests = 60, byUser = true)
    @SaCheckPermission("mes:workOrder:add")
    @Log(title = "ERP工单同步", businessType = BusinessType.INSERT)
    @PostMapping("/erp/workOrderSync")
    public Result<Map<String, Object>> syncErpWorkOrder(@RequestBody Map<String, Object> body) {
        String orderNo = body.get("orderNo") != null ? String.valueOf(body.get("orderNo")).trim() : "";
        String materialCode = body.get("materialCode") != null ? String.valueOf(body.get("materialCode")).trim() : "";
        BigDecimal planQty = body.get("planQty") != null ? new BigDecimal(String.valueOf(body.get("planQty"))) : BigDecimal.ZERO;
        if (StrUtil.isBlank(orderNo) || StrUtil.isBlank(materialCode) || planQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "orderNo、materialCode、planQty(>0) 为必填项");
        }

        MesWorkOrderTable woTable = MesWorkOrderTable.$;
        MesWorkOrder existing = sqlClient.createQuery(woTable)
                .where(woTable.orderNo().eq(orderNo))
                .select(woTable)
                .fetchOneOrNull();

        Map<String, Object> resp = new LinkedHashMap<>();
        if (existing != null) {
            // 幂等更新计划量（仅未完工工单）
            if (!MesWorkOrderService.STATUS_COMPLETED.equals(existing.status())
                    && !MesWorkOrderService.STATUS_CLOSED.equals(existing.status())) {
                MesWorkOrder updated = MesWorkOrderDraft.$.produce(draft -> {
                    draft.setId(existing.id());
                    draft.setPlanQty(planQty);
                    if (body.get("remark") != null) draft.setRemark(String.valueOf(body.get("remark")));
                });
                sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute();
            }
            resp.put("action", "UPDATED");
            resp.put("workOrderId", existing.id());
            resp.put("orderNo", existing.orderNo());
            return Result.ok(resp);
        }

        MesMaterialTable mTable = MesMaterialTable.$;
        MesMaterial material = sqlClient.createQuery(mTable)
                .where(mTable.materialCode().eq(materialCode))
                .select(mTable)
                .fetchOneOrNull();
        if (material == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "未找到物料编码: " + materialCode);
        }

        MesWorkOrderSaveInput input = new MesWorkOrderSaveInput();
        input.setOrderNo(orderNo);
        input.setMaterialId(material.id());
        input.setPlanQty(planQty);
        input.setPriority(body.get("priority") != null ? ((Number) body.get("priority")).intValue() : 2);
        input.setRemark(body.get("remark") != null ? String.valueOf(body.get("remark")) : "ERP同步下发");

        Long id = workOrderService.insertMesWorkOrder(input);
        resp.put("action", "CREATED");
        resp.put("workOrderId", id);
        resp.put("orderNo", orderNo);
        return Result.ok(resp);
    }

    @RateLimit(key = "rate:wms:inbound:", windowSeconds = 60, maxRequests = 60, byUser = true)
    @SaCheckPermission("mes:inventory:txn")
    @Log(title = "WMS成品入库回传", businessType = BusinessType.INSERT)
    @PostMapping("/wms/finishedInbound")
    public Result<Map<String, Object>> finishedInbound(@RequestBody Map<String, Object> body) {
        String orderNo = body.get("orderNo") != null ? String.valueOf(body.get("orderNo")).trim() : "";
        BigDecimal qty = body.get("qty") != null ? new BigDecimal(String.valueOf(body.get("qty"))) : BigDecimal.ZERO;
        if (StrUtil.isBlank(orderNo) || qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "orderNo 与 qty(>0) 为必填项");
        }

        MesWorkOrderTable woTable = MesWorkOrderTable.$;
        MesWorkOrder order = sqlClient.createQuery(woTable)
                .where(woTable.orderNo().eq(orderNo))
                .select(woTable.fetch(MesWorkOrderFetcher.$.allScalarFields().material().workshop()))
                .fetchOneOrNull();
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在: " + orderNo);
        }

        MesInventoryTxnSaveInput txnInput = new MesInventoryTxnSaveInput();
        txnInput.setTxnType("INBOUND");
        txnInput.setMaterialId(order.material().id());
        if (order.workshop() != null) txnInput.setWorkshopId(order.workshop().id());
        txnInput.setWorkOrderId(order.id());
        txnInput.setLocation(body.get("location") != null ? String.valueOf(body.get("location")) : "FG-01");
        txnInput.setBatchNo(body.get("batchNo") != null ? String.valueOf(body.get("batchNo")) : orderNo);
        txnInput.setChangeQty(qty);
        txnInput.setRemark("WMS成品入库回传 (" + orderNo + ")");

        Long txnId = inventoryTxnService.executeInventoryTxn(txnInput);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("txnId", txnId);
        resp.put("orderNo", orderNo);
        resp.put("inboundQty", qty);
        return Result.ok(resp);
    }
}
