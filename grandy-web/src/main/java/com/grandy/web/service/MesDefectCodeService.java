package com.grandy.web.service;

import cn.hutool.core.util.StrUtil;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.MesDefectCode;
import com.grandy.web.domain.MesDefectCodeDraft;
import com.grandy.web.domain.MesDefectCodeTable;
import com.grandy.web.domain.MesQualityRecordTable;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MesDefectCodeService {

    private final JSqlClient sqlClient;

    public MesDefectCodeDetailView selectMesDefectCodeById(Long id) {
        return sqlClient.findById(MesDefectCodeDetailView.class, id);
    }

    public Page<MesDefectCodePageView> selectMesDefectCodePage(MesDefectCodeSpecification spec, PageQuery pageQuery) {
        MesDefectCodeTable table = MesDefectCodeTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesDefectCodePageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesDefectCodePageView> selectMesDefectCodeList(MesDefectCodeSpecification spec) {
        MesDefectCodeTable table = MesDefectCodeTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesDefectCodePageView.class))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesDefectCode(MesDefectCodeSaveInput input) {
        MesDefectCodeTable table = MesDefectCodeTable.$;
        if (StrUtil.isNotBlank(input.getDefectCode()) &&
                sqlClient.createQuery(table).where(table.defectCode().eq(input.getDefectCode().trim())).exists()) {
            throw new BusinessException(ResultCode.DATA_EXISTS, "缺陷编码已存在");
        }
        MesDefectCode entity = MesDefectCodeDraft.$.produce(input.toEntity(), draft -> {
            draft.setDefectCode(input.getDefectCode().trim());
            if (StrUtil.isBlank(input.getCategory())) draft.setCategory("OTHER");
            if (StrUtil.isBlank(input.getSeverity())) draft.setSeverity("MEDIUM");
            if (input.getStatus() == null) draft.setStatus(1);
        });
        return sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesDefectCode(MesDefectCodeUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesDefectCodeByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesDefectCode.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 不良原因柏拉图（Pareto）Top N 统计
     */
    public Map<String, Object> getDefectPareto(int topN) {
        int limit = topN > 0 ? Math.min(topN, 20) : 10;
        MesQualityRecordTable qTable = MesQualityRecordTable.$;
        List<MesQualityRecordPageView> records = sqlClient.createQuery(qTable)
                .where(qTable.result().eq("FAIL"))
                .select(qTable.fetch(MesQualityRecordPageView.class))
                .execute();

        List<MesDefectCodePageView> codes = selectMesDefectCodeList(new MesDefectCodeSpecification());

        Map<String, BigDecimal> qtyMap = new LinkedHashMap<>();
        Map<String, Integer> countMap = new LinkedHashMap<>();
        for (MesQualityRecordPageView r : records) {
            String reason = StrUtil.isNotBlank(r.getDefectReason()) ? r.getDefectReason().trim() : "未分类不良";
            String label = matchDefectLabel(reason, codes);
            BigDecimal qty = r.getUnqualifiedQty() != null && r.getUnqualifiedQty().compareTo(BigDecimal.ZERO) > 0
                    ? r.getUnqualifiedQty()
                    : BigDecimal.ONE;
            qtyMap.merge(label, qty, BigDecimal::add);
            countMap.merge(label, 1, Integer::sum);
        }

        List<Map.Entry<String, BigDecimal>> sorted = qtyMap.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(limit)
                .toList();

        BigDecimal totalQty = qtyMap.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cumulative = BigDecimal.ZERO;
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : sorted) {
            cumulative = cumulative.add(entry.getValue());
            double ratio = totalQty.compareTo(BigDecimal.ZERO) > 0
                    ? entry.getValue().multiply(BigDecimal.valueOf(100)).divide(totalQty, 2, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;
            double cumRatio = totalQty.compareTo(BigDecimal.ZERO) > 0
                    ? cumulative.multiply(BigDecimal.valueOf(100)).divide(totalQty, 2, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("defect", entry.getKey());
            item.put("qty", entry.getValue());
            item.put("occurrences", countMap.getOrDefault(entry.getKey(), 0));
            item.put("ratioPercent", ratio);
            item.put("cumulativePercent", cumRatio);
            items.add(item);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalFailRecords", records.size());
        res.put("totalDefectQty", totalQty);
        res.put("items", items);
        return res;
    }

    private String matchDefectLabel(String reason, List<MesDefectCodePageView> codes) {
        for (MesDefectCodePageView c : codes) {
            if (StrUtil.isNotBlank(c.getDefectCode()) && reason.contains(c.getDefectCode())) {
                return c.getDefectCode() + " " + c.getDefectName();
            }
            if (StrUtil.isNotBlank(c.getDefectName()) && reason.contains(c.getDefectName())) {
                return c.getDefectCode() + " " + c.getDefectName();
            }
        }
        return reason.length() > 20 ? reason.substring(0, 20) + "..." : reason;
    }
}
