package com.grandy.web.service;

import cn.hutool.core.util.StrUtil;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.*;
import com.grandy.web.security.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MesTraceRecordService {

    private final JSqlClient sqlClient;

    public MesTraceRecordDetailView selectMesTraceRecordById(Long id) {
        return sqlClient.findById(MesTraceRecordDetailView.class, id);
    }

    public Page<MesTraceRecordPageView> selectMesTraceRecordPage(MesTraceRecordSpecification spec, PageQuery pageQuery) {
        MesTraceRecordTable table = MesTraceRecordTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.traceTime().desc(), table.id().desc())
                .select(table.fetch(MesTraceRecordPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesTraceRecord(MesTraceRecordSaveInput input) {
        MesTraceRecord entity = MesTraceRecordDraft.$.produce(input.toEntity(), draft -> {
            draft.setSnCode(input.getSnCode().trim());
            if (input.getBatchNo() == null) draft.setBatchNo("");
            draft.setOperatorName(CurrentUserContext.bindOperatorName(input.getOperatorName()));
            if (StrUtil.isBlank(input.getQcResult())) draft.setQcResult("PASS");
            if (input.getTraceTime() == null) draft.setTraceTime(LocalDateTime.now());
        });
        return sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesTraceRecord(MesTraceRecordUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesTraceRecordByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesTraceRecord.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 正反向生产追溯查询：
     * - direction = FORWARD：按原料/关键件批次号追去向（影响了哪些工单、成品 SN、质检与异常）
     * - direction = BACKWARD：按成品 SN / 生产批次 / 工单号追来源（用了哪些原料批次、工序、工位、设备）
     */
    public Map<String, Object> trace(String direction, String keyword) {
        String dir = "FORWARD".equalsIgnoreCase(direction) ? "FORWARD" : "BACKWARD";
        String kw = keyword != null ? keyword.trim() : "";

        MesTraceRecordTable table = MesTraceRecordTable.$;
        List<MesTraceRecordPageView> records;
        if (StrUtil.isBlank(kw)) {
            records = Collections.emptyList();
        } else if ("FORWARD".equals(dir)) {
            records = sqlClient.createQuery(table)
                    .where(table.componentBatchNo().ilike(kw))
                    .orderBy(table.traceTime().asc())
                    .select(table.fetch(MesTraceRecordPageView.class))
                    .execute();
        } else {
            records = sqlClient.createQuery(table)
                    .where(org.babyfish.jimmer.sql.ast.Predicate.or(
                            table.snCode().ilike(kw),
                            table.batchNo().ilike(kw),
                            table.workOrder().orderNo().ilike(kw)
                    ))
                    .orderBy(table.traceTime().asc())
                    .select(table.fetch(MesTraceRecordPageView.class))
                    .execute();
        }

        Set<Long> workOrderIds = new LinkedHashSet<>();
        Set<String> affectedSns = new LinkedHashSet<>();
        Set<String> affectedOrders = new LinkedHashSet<>();
        Set<String> componentBatches = new LinkedHashSet<>();
        long failCount = 0;

        for (MesTraceRecordPageView r : records) {
            workOrderIds.add(r.getWorkOrderId());
            if (StrUtil.isNotBlank(r.getSnCode())) affectedSns.add(r.getSnCode());
            if (StrUtil.isNotBlank(r.getOrderNo())) affectedOrders.add(r.getOrderNo());
            if (StrUtil.isNotBlank(r.getComponentBatchNo())) componentBatches.add(r.getComponentBatchNo());
            if ("FAIL".equalsIgnoreCase(r.getQcResult())) failCount++;
        }

        List<MesQualityRecordPageView> qualityRecords = Collections.emptyList();
        List<MesExceptionPageView> exceptions = Collections.emptyList();
        if (!workOrderIds.isEmpty()) {
            MesQualityRecordTable qTable = MesQualityRecordTable.$;
            qualityRecords = sqlClient.createQuery(qTable)
                    .where(qTable.workOrder().id().in(workOrderIds))
                    .orderBy(qTable.inspectTime().desc())
                    .select(qTable.fetch(MesQualityRecordPageView.class))
                    .execute();

            MesExceptionTable eTable = MesExceptionTable.$;
            exceptions = sqlClient.createQuery(eTable)
                    .where(eTable.workOrder().id().in(workOrderIds))
                    .orderBy(eTable.occurTime().desc())
                    .select(eTable.fetch(MesExceptionPageView.class))
                    .execute();
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("direction", dir);
        summary.put("keyword", kw);
        summary.put("recordCount", records.size());
        summary.put("affectedSnCount", affectedSns.size());
        summary.put("affectedSns", affectedSns);
        summary.put("affectedOrders", affectedOrders);
        summary.put("componentBatches", componentBatches);
        summary.put("failRecordCount", failCount);
        summary.put("relatedQualityCount", qualityRecords.size());
        summary.put("relatedExceptionCount", exceptions.size());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("summary", summary);
        res.put("records", records);
        res.put("qualityRecords", qualityRecords);
        res.put("exceptions", exceptions);
        return res;
    }
}
