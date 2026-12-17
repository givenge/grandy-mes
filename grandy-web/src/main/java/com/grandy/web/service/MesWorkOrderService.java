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
public class MesWorkOrderService {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_RELEASED = "RELEASED";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CLOSED = "CLOSED";

    private final JSqlClient sqlClient;

    public MesWorkOrderDetailView selectMesWorkOrderById(Long id) {
        return sqlClient.findById(MesWorkOrderDetailView.class, id);
    }

    public Page<MesWorkOrderPageView> selectMesWorkOrderPage(MesWorkOrderSpecification spec, PageQuery pageQuery) {
        MesWorkOrderTable table = MesWorkOrderTable.$;
        Long scopedWorkshopId = CurrentUserContext.scopedWorkshopId();
        return sqlClient.createQuery(table)
                .where(spec)
                .whereIf(scopedWorkshopId != null, () -> table.workshopId().eq(scopedWorkshopId))
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkOrderPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesWorkOrderPageView> selectMesWorkOrderList(MesWorkOrderSpecification spec) {
        MesWorkOrderTable table = MesWorkOrderTable.$;
        Long scopedWorkshopId = CurrentUserContext.scopedWorkshopId();
        return sqlClient.createQuery(table)
                .where(spec)
                .whereIf(scopedWorkshopId != null, () -> table.workshopId().eq(scopedWorkshopId))
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkOrderPageView.class))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesWorkOrder(MesWorkOrderSaveInput input) {
        String orderNo = StrUtil.isNotBlank(input.getOrderNo())
                ? input.getOrderNo().trim()
                : "WO" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
        MesWorkOrder entity = MesWorkOrderDraft.$.produce(input.toEntity(), draft -> {
            draft.setOrderNo(orderNo);
            draft.setStatus(STATUS_DRAFT);
            draft.setCompletedQty(BigDecimal.ZERO);
            draft.setScrapQty(BigDecimal.ZERO);
            if (input.getPriority() == null) {
                draft.setPriority(2);
            }
        });
        return sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesWorkOrder(MesWorkOrderUpdateInput input) {
        MesWorkOrder existing = sqlClient.findById(MesWorkOrder.class, input.getId());
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在");
        }
        if (!STATUS_DRAFT.equals(existing.status()) && !STATUS_RELEASED.equals(existing.status())) {
            throw new BusinessException(ResultCode.FAIL, "仅草稿或已下达状态的工单允许修改");
        }
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public void release(Long id) {
        MesWorkOrder order = requireOrder(id);
        if (!STATUS_DRAFT.equals(order.status())) {
            throw new BusinessException(ResultCode.FAIL, "仅草稿状态工单可下达");
        }
        updateStatus(id, STATUS_RELEASED, null, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void start(Long id) {
        MesWorkOrder order = requireOrder(id);
        if (!STATUS_RELEASED.equals(order.status())) {
            throw new BusinessException(ResultCode.FAIL, "仅已下达状态工单可开工");
        }
        updateStatus(id, STATUS_IN_PROGRESS, LocalDateTime.now(), null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void complete(Long id) {
        MesWorkOrder order = requireOrder(id);
        if (!STATUS_IN_PROGRESS.equals(order.status())) {
            throw new BusinessException(ResultCode.FAIL, "仅生产中状态工单可完工");
        }
        updateStatus(id, STATUS_COMPLETED, null, LocalDateTime.now());
    }

    @Transactional(rollbackFor = Exception.class)
    public void close(Long id) {
        MesWorkOrder order = requireOrder(id);
        if (STATUS_CLOSED.equals(order.status())) {
            return;
        }
        updateStatus(id, STATUS_CLOSED, null, order.actualEndTime() == null ? LocalDateTime.now() : null);
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesWorkOrderByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesWorkOrder.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 生产概览汇总（供前端看板与 Agent 工具共用）
     */
    public Map<String, Object> getProductionSummary() {
        MesWorkOrderTable table = MesWorkOrderTable.$;
        List<MesWorkOrderPageView> orders = sqlClient.createQuery(table)
                .select(table.fetch(MesWorkOrderPageView.class))
                .execute();

        Map<String, Long> statusCount = new LinkedHashMap<>();
        BigDecimal totalPlan = BigDecimal.ZERO;
        BigDecimal totalCompleted = BigDecimal.ZERO;
        BigDecimal totalScrap = BigDecimal.ZERO;

        for (MesWorkOrderPageView o : orders) {
            statusCount.merge(o.getStatus(), 1L, Long::sum);
            if (o.getPlanQty() != null) totalPlan = totalPlan.add(o.getPlanQty());
            if (o.getCompletedQty() != null) totalCompleted = totalCompleted.add(o.getCompletedQty());
            if (o.getScrapQty() != null) totalScrap = totalScrap.add(o.getScrapQty());
        }

        BigDecimal totalOutput = totalCompleted.add(totalScrap);
        double yieldRate = totalOutput.compareTo(BigDecimal.ZERO) > 0
                ? totalCompleted.doubleValue() * 100.0 / totalOutput.doubleValue()
                : 100.0;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalOrders", orders.size());
        summary.put("statusDistribution", statusCount);
        summary.put("totalPlanQty", totalPlan);
        summary.put("totalCompletedQty", totalCompleted);
        summary.put("totalScrapQty", totalScrap);
        summary.put("yieldRatePercent", Math.round(yieldRate * 100.0) / 100.0);
        return summary;
    }

    /**
     * 工单 BOM 齐套检查：按「剩余计划量 × BOM单耗 × (1 + 损耗率%)」对比线边可用库存（qty - lockedQty）
     */
    public Map<String, Object> checkKitting(Long workOrderId) {
        MesWorkOrderDetailView order = sqlClient.findById(MesWorkOrderDetailView.class, workOrderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在: " + workOrderId);
        }

        BigDecimal remainingQty = order.getPlanQty().subtract(order.getCompletedQty() != null ? order.getCompletedQty() : BigDecimal.ZERO);
        if (remainingQty.compareTo(BigDecimal.ZERO) < 0) {
            remainingQty = BigDecimal.ZERO;
        }

        MesBomTable bomTable = MesBomTable.$;
        List<MesBomDetailView> boms = sqlClient.createQuery(bomTable)
                .where(bomTable.material().id().eq(order.getMaterialId()))
                .where(bomTable.status().eq(1))
                .orderBy(bomTable.defaultFlag().desc(), bomTable.id().desc())
                .select(bomTable.fetch(MesBomDetailView.class))
                .execute();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("workOrderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("materialCode", order.getMaterialCode());
        result.put("materialName", order.getMaterialName());
        result.put("planQty", order.getPlanQty());
        result.put("completedQty", order.getCompletedQty());
        result.put("remainingQty", remainingQty);

        if (boms.isEmpty()) {
            result.put("hasBom", false);
            result.put("isReady", false);
            result.put("kittingRatePercent", 0.0);
            result.put("message", "该产品尚未维护启用的 BOM 清单");
            result.put("items", Collections.emptyList());
            return result;
        }

        MesBomDetailView bom = boms.get(0);
        result.put("hasBom", true);
        result.put("bomCode", bom.getBomCode());
        result.put("bomVersion", bom.getVersion());

        List<MesBomDetailView.TargetOf_items> bomItems = bom.getItems();
        Set<Long> childIds = new LinkedHashSet<>();
        for (MesBomDetailView.TargetOf_items item : bomItems) {
            childIds.add(item.getChildMaterialId());
        }

        Map<Long, BigDecimal> availableMap = new HashMap<>();
        if (!childIds.isEmpty()) {
            MesInventoryTable invTable = MesInventoryTable.$;
            List<MesInventoryPageView> invList = sqlClient.createQuery(invTable)
                    .where(invTable.material().id().in(childIds))
                    .select(invTable.fetch(MesInventoryPageView.class))
                    .execute();
            for (MesInventoryPageView inv : invList) {
                BigDecimal qty = inv.getQty() != null ? inv.getQty() : BigDecimal.ZERO;
                BigDecimal locked = inv.getLockedQty() != null ? inv.getLockedQty() : BigDecimal.ZERO;
                BigDecimal avail = qty.subtract(locked);
                if (avail.compareTo(BigDecimal.ZERO) < 0) avail = BigDecimal.ZERO;
                availableMap.merge(inv.getMaterialId(), avail, BigDecimal::add);
            }
        }

        List<Map<String, Object>> details = new ArrayList<>();
        int readyCount = 0;
        int shortageCount = 0;
        BigDecimal minRate = BigDecimal.valueOf(100);

        for (MesBomDetailView.TargetOf_items item : bomItems) {
            BigDecimal unitQty = item.getQuantity() != null ? item.getQuantity() : BigDecimal.ZERO;
            BigDecimal lossRate = item.getLossRate() != null ? item.getLossRate() : BigDecimal.ZERO;
            BigDecimal factor = BigDecimal.ONE.add(lossRate.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
            BigDecimal requiredQty = remainingQty.multiply(unitQty).multiply(factor).setScale(4, RoundingMode.CEILING);
            BigDecimal availableQty = availableMap.getOrDefault(item.getChildMaterialId(), BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP);
            BigDecimal shortageQty = requiredQty.subtract(availableQty);
            if (shortageQty.compareTo(BigDecimal.ZERO) < 0) shortageQty = BigDecimal.ZERO;

            boolean ready = shortageQty.compareTo(BigDecimal.ZERO) == 0;
            if (ready) readyCount++;
            else shortageCount++;

            BigDecimal itemRate;
            if (requiredQty.compareTo(BigDecimal.ZERO) == 0) {
                itemRate = BigDecimal.valueOf(100);
            } else {
                itemRate = availableQty.multiply(BigDecimal.valueOf(100))
                        .divide(requiredQty, 2, RoundingMode.HALF_UP);
                if (itemRate.compareTo(BigDecimal.valueOf(100)) > 0) {
                    itemRate = BigDecimal.valueOf(100);
                }
            }
            if (itemRate.compareTo(minRate) < 0) {
                minRate = itemRate;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("materialId", item.getChildMaterialId());
            row.put("materialCode", item.getChildMaterialCode());
            row.put("materialName", item.getChildMaterialName());
            row.put("unit", item.getChildUnit());
            row.put("unitQty", unitQty);
            row.put("lossRate", lossRate);
            row.put("requiredQty", requiredQty);
            row.put("availableQty", availableQty);
            row.put("shortageQty", shortageQty);
            row.put("kittingRatePercent", itemRate.doubleValue());
            row.put("ready", ready);
            details.add(row);
        }

        double overallRate = bomItems.isEmpty() ? 100.0 : minRate.doubleValue();
        result.put("totalItemCount", bomItems.size());
        result.put("readyItemCount", readyCount);
        result.put("shortageItemCount", shortageCount);
        result.put("isReady", shortageCount == 0);
        result.put("kittingRatePercent", overallRate);
        result.put("items", details);
        return result;
    }

    /**
     * 组装工单流转卡（Digital Traveler）打印数据：工单主信息 + 工艺路线工序表 + BOM 领料清单 + 派工明细
     */
    public Map<String, Object> getTravelerCard(Long workOrderId) {
        MesWorkOrderDetailView order = selectMesWorkOrderById(workOrderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在: " + workOrderId);
        }

        Long routeId = order.getRouteId();
        if (routeId == null && order.getMaterialId() > 0) {
            MesRouteTable rt = MesRouteTable.$;
            List<Long> fallbackRouteIds = sqlClient.createQuery(rt)
                    .where(rt.materialId().eq(order.getMaterialId()))
                    .where(rt.status().eq(1))
                    .orderBy(rt.defaultFlag().desc(), rt.id().desc())
                    .select(rt.id())
                    .limit(1)
                    .execute();
            if (!fallbackRouteIds.isEmpty()) {
                routeId = fallbackRouteIds.get(0);
            }
        }

        List<Map<String, Object>> steps = new ArrayList<>();
        if (routeId != null) {
            Long finalRouteId = routeId;
            MesRouteStepTable st = MesRouteStepTable.$;
            List<MesRouteStep> routeSteps = sqlClient.createQuery(st)
                    .where(st.routeId().eq(finalRouteId))
                    .orderBy(st.stepOrder().asc())
                    .select(st.fetch(MesRouteStepFetcher.$.allScalarFields().process(MesProcessFetcher.$.allScalarFields())))
                    .execute();
            for (MesRouteStep s : routeSteps) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("stepOrder", s.stepOrder());
                item.put("processCode", s.process().processCode());
                item.put("processName", s.process().processName());
                item.put("standardTime", s.standardTime());
                item.put("checkPoint", s.checkPoint());
                item.put("sopTitle", s.process().sopTitle());
                steps.add(item);
            }
        }

        MesDispatchTaskTable dt = MesDispatchTaskTable.$;
        List<MesDispatchTaskPageView> dispatches = sqlClient.createQuery(dt)
                .where(dt.workOrderId().eq(workOrderId))
                .orderBy(dt.planStartTime().asc())
                .select(dt.fetch(MesDispatchTaskPageView.class))
                .execute();

        Map<String, Object> kitting = checkKitting(workOrderId);

        Map<String, Object> card = new LinkedHashMap<>();
        card.put("order", order);
        card.put("steps", steps);
        card.put("dispatches", dispatches);
        card.put("kitting", kitting);
        card.put("qrPayload", "MES:WO:" + order.getOrderNo());
        card.put("zpl", buildZplLabel(order));
        return card;
    }

    /**
     * 生成斑马工业条码打印机标准 ZPL 指令（Code128 + QR 码 + 工单/物料信息）
     */
    public String generateZplLabel(Long workOrderId) {
        MesWorkOrderDetailView order = selectMesWorkOrderById(workOrderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在: " + workOrderId);
        }
        return buildZplLabel(order);
    }

    private String buildZplLabel(MesWorkOrderDetailView order) {
        String wo = StrUtil.nullToEmpty(order.getOrderNo());
        String matCode = StrUtil.nullToEmpty(order.getMaterialCode());
        String matName = StrUtil.nullToEmpty(order.getMaterialName());
        String qty = (order.getPlanQty() != null ? order.getPlanQty().stripTrailingZeros().toPlainString() : "0")
                + " " + StrUtil.nullToEmpty(order.getUnit());
        return "^XA\n"
                + "^CI28\n"
                + "^PW600\n"
                + "^LL400\n"
                + "^FO30,25^A0N,32,32^FDGRANDY MES TRAVELER^FS\n"
                + "^FO30,68^BY2,3,65^BCN,65,Y,N,N^FD" + wo + "^FS\n"
                + "^FO30,168^A0N,26,26^FDORDER: " + wo + "^FS\n"
                + "^FO30,204^A0N,24,24^FDMAT: " + matCode + " " + matName + "^FS\n"
                + "^FO30,240^A0N,24,24^FDPLAN QTY: " + qty + "^FS\n"
                + "^FO420,165^BQN,2,5^FDQA,MES:WO:" + wo + "^FS\n"
                + "^XZ";
    }

    private MesWorkOrder requireOrder(Long id) {
        MesWorkOrder order = sqlClient.findById(MesWorkOrder.class, id);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产工单不存在: " + id);
        }
        return order;
    }

    private void updateStatus(Long id, String status, LocalDateTime actualStart, LocalDateTime actualEnd) {
        MesWorkOrder updated = MesWorkOrderDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus(status);
            if (actualStart != null) {
                draft.setActualStartTime(actualStart);
            }
            if (actualEnd != null) {
                draft.setActualEndTime(actualEnd);
            }
        });
        sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute();
    }
}
