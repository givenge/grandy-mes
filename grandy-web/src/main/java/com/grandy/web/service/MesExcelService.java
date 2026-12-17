package com.grandy.web.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcel;
import com.grandy.web.domain.MesMaterial;
import com.grandy.web.domain.MesMaterialDraft;
import com.grandy.web.domain.MesMaterialTable;
import com.grandy.web.domain.dto.*;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.*;

/**
 * 基于 EasyExcel 的无模型批量导入导出服务（物料主数据、生产工单）
 */
@Service
@RequiredArgsConstructor
public class MesExcelService {

    private final JSqlClient sqlClient;
    private final MesMaterialService materialService;
    private final MesWorkOrderService workOrderService;

    private static List<List<String>> head(String... titles) {
        List<List<String>> list = new ArrayList<>();
        for (String t : titles) {
            list.add(List.of(t));
        }
        return list;
    }

    public void writeMaterialTemplate(OutputStream out) {
        List<List<String>> headers = head("物料编码*", "物料名称*", "规格型号", "类型(RAW/SEMI/FINISHED)", "单位", "安全库存", "备注");
        List<List<Object>> sample = List.of(
                List.of("MAT-RAW-901", "示例电阻 10KΩ", "0603 ±1%", "RAW", "PCS", 500, "模板示例行，可修改后导入")
        );
        EasyExcel.write(out).head(headers).sheet("物料导入模板").doWrite(sample);
    }

    public void exportMaterials(MesMaterialSpecification spec, OutputStream out) {
        List<MesMaterialPageView> list = materialService.selectMesMaterialList(spec);
        List<List<String>> headers = head("物料编码", "物料名称", "规格型号", "类型", "单位", "安全库存", "状态", "备注");
        List<List<Object>> rows = new ArrayList<>(list.size());
        for (MesMaterialPageView m : list) {
            rows.add(List.of(
                    StrUtil.nullToEmpty(m.getMaterialCode()),
                    StrUtil.nullToEmpty(m.getMaterialName()),
                    StrUtil.nullToEmpty(m.getSpec()),
                    StrUtil.nullToEmpty(m.getMaterialType()),
                    StrUtil.nullToEmpty(m.getUnit()),
                    m.getSafetyStock() != null ? m.getSafetyStock() : BigDecimal.ZERO,
                    m.getStatus() == 1 ? "启用" : "停用",
                    StrUtil.nullToEmpty(m.getRemark())
            ));
        }
        EasyExcel.write(out).head(headers).sheet("物料清单").doWrite(rows);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importMaterials(InputStream in) {
        List<Map<Integer, String>> rawRows = EasyExcel.read(in).sheet().headRowNumber(1).doReadSync();
        int inserted = 0;
        int updated = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        MesMaterialTable table = MesMaterialTable.$;
        int rowNo = 1;
        for (Map<Integer, String> row : rawRows) {
            rowNo++;
            String code = StrUtil.trim(row.get(0));
            String name = StrUtil.trim(row.get(1));
            if (StrUtil.isBlank(code) && StrUtil.isBlank(name)) {
                continue;
            }
            if (StrUtil.isBlank(code) || StrUtil.isBlank(name)) {
                skipped++;
                errors.add("第 " + rowNo + " 行缺少必填的物料编码或名称");
                continue;
            }
            String spec = StrUtil.nullToEmpty(StrUtil.trim(row.get(2)));
            String rawType = StrUtil.trim(row.get(3));
            String type = StrUtil.isNotBlank(rawType) ? rawType.toUpperCase() : "RAW";
            if (!List.of("RAW", "SEMI", "FINISHED").contains(type)) {
                type = "RAW";
            }
            String unit = StrUtil.isNotBlank(row.get(4)) ? StrUtil.trim(row.get(4)) : "PCS";
            BigDecimal safetyStock = BigDecimal.ZERO;
            String stockStr = StrUtil.trim(row.get(5));
            if (StrUtil.isNotBlank(stockStr)) {
                try {
                    safetyStock = new BigDecimal(stockStr);
                } catch (NumberFormatException ignored) {
                    safetyStock = BigDecimal.ZERO;
                }
            }
            String remark = StrUtil.nullToEmpty(StrUtil.trim(row.get(6)));

            MesMaterial existing = sqlClient.createQuery(table)
                    .where(table.materialCode().eq(code))
                    .select(table)
                    .fetchOneOrNull();

            String finalType = type;
            BigDecimal finalStock = safetyStock;
            if (existing != null) {
                MesMaterial entity = MesMaterialDraft.$.produce(draft -> {
                    draft.setId(existing.id());
                    draft.setMaterialName(name);
                    draft.setSpec(spec);
                    draft.setMaterialType(finalType);
                    draft.setUnit(unit);
                    draft.setSafetyStock(finalStock);
                    draft.setRemark(remark);
                });
                sqlClient.saveCommand(entity).setMode(SaveMode.UPDATE_ONLY).execute();
                updated++;
            } else {
                MesMaterial entity = MesMaterialDraft.$.produce(draft -> {
                    draft.setMaterialCode(code);
                    draft.setMaterialName(name);
                    draft.setSpec(spec);
                    draft.setMaterialType(finalType);
                    draft.setUnit(unit);
                    draft.setSafetyStock(finalStock);
                    draft.setStatus(1);
                    draft.setRemark(remark);
                });
                sqlClient.saveCommand(entity).setMode(SaveMode.INSERT_ONLY).execute();
                inserted++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", inserted + updated + skipped);
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("skipped", skipped);
        result.put("errors", errors);
        return result;
    }

    public void exportWorkOrders(MesWorkOrderSpecification spec, OutputStream out) {
        List<MesWorkOrderPageView> list = workOrderService.selectMesWorkOrderList(spec);
        List<List<String>> headers = head("工单编号", "产品编码", "产品名称", "车间", "计划数量", "完工数量", "报废数量", "状态", "优先级", "计划开始", "计划结束", "备注");
        List<List<Object>> rows = new ArrayList<>(list.size());
        for (MesWorkOrderPageView o : list) {
            rows.add(List.of(
                    StrUtil.nullToEmpty(o.getOrderNo()),
                    StrUtil.nullToEmpty(o.getMaterialCode()),
                    StrUtil.nullToEmpty(o.getMaterialName()),
                    StrUtil.nullToEmpty(o.getWorkshopName()),
                    o.getPlanQty() != null ? o.getPlanQty() : BigDecimal.ZERO,
                    o.getCompletedQty() != null ? o.getCompletedQty() : BigDecimal.ZERO,
                    o.getScrapQty() != null ? o.getScrapQty() : BigDecimal.ZERO,
                    StrUtil.nullToEmpty(o.getStatus()),
                    o.getPriority(),
                    o.getPlanStartTime() != null ? o.getPlanStartTime().toString().replace('T', ' ') : "",
                    o.getPlanEndTime() != null ? o.getPlanEndTime().toString().replace('T', ' ') : "",
                    StrUtil.nullToEmpty(o.getRemark())
            ));
        }
        EasyExcel.write(out).head(headers).sheet("生产工单").doWrite(rows);
    }
}
