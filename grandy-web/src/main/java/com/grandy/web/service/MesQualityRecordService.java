package com.grandy.web.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.grandy.web.domain.MesQualityRecord;
import com.grandy.web.domain.MesQualityRecordDraft;
import com.grandy.web.domain.MesQualityRecordTable;
import com.grandy.web.domain.PageQuery;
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
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MesQualityRecordService {

    private final JSqlClient sqlClient;

    public MesQualityRecordDetailView selectMesQualityRecordById(Long id) {
        return sqlClient.findById(MesQualityRecordDetailView.class, id);
    }

    public Page<MesQualityRecordPageView> selectMesQualityRecordPage(MesQualityRecordSpecification spec, PageQuery pageQuery) {
        MesQualityRecordTable table = MesQualityRecordTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesQualityRecordPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesQualityRecordPageView> selectMesQualityRecordList(MesQualityRecordSpecification spec) {
        MesQualityRecordTable table = MesQualityRecordTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesQualityRecordPageView.class))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesQualityRecord(MesQualityRecordSaveInput input) {
        String recordNo = StrUtil.isNotBlank(input.getRecordNo())
                ? input.getRecordNo().trim()
                : "QC" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
        MesQualityRecord entity = MesQualityRecordDraft.$.produce(input.toEntity(), draft -> {
            draft.setRecordNo(recordNo);
            if (StrUtil.isBlank(input.getInspectType())) draft.setInspectType("IPQC");
            if (input.getSampleQty() == null) draft.setSampleQty(BigDecimal.ZERO);
            if (input.getQualifiedQty() == null) draft.setQualifiedQty(BigDecimal.ZERO);
            if (input.getUnqualifiedQty() == null) draft.setUnqualifiedQty(BigDecimal.ZERO);
            if (StrUtil.isBlank(input.getResult())) {
                BigDecimal unq = input.getUnqualifiedQty() != null ? input.getUnqualifiedQty() : BigDecimal.ZERO;
                draft.setResult(unq.compareTo(BigDecimal.ZERO) > 0 ? "FAIL" : "PASS");
            }
            draft.setInspectorName(CurrentUserContext.bindOperatorName(input.getInspectorName()));
            if (input.getInspectTime() == null) draft.setInspectTime(LocalDateTime.now());
        });
        return sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesQualityRecord(MesQualityRecordUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesQualityRecordByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesQualityRecord.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
