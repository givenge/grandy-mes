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
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MesReworkOrderService {

    public static final String STATUS_OPEN = "OPEN";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_CLOSED = "CLOSED";

    private final JSqlClient sqlClient;

    public MesReworkOrderDetailView selectById(Long id) {
        return sqlClient.findById(MesReworkOrderDetailView.class, id);
    }

    public Page<MesReworkOrderPageView> selectPage(MesReworkOrderSpecification spec, PageQuery pageQuery) {
        MesReworkOrderTable table = MesReworkOrderTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesReworkOrderPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesReworkOrderPageView> selectList(MesReworkOrderSpecification spec) {
        MesReworkOrderTable table = MesReworkOrderTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesReworkOrderPageView.class))
                .execute();
    }

    /**
     * 由不合格质检记录一键生成返工/CAPA 单
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createFromQualityRecord(Long qualityRecordId) {
        MesQualityRecord qr = sqlClient.findById(
                MesQualityRecordFetcher.$.allScalarFields()
                        .workOrder(MesWorkOrderFetcher.$.allScalarFields().material()),
                qualityRecordId
        );
        if (qr == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "质检记录不存在");
        }
        String reworkNo = "RW" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
        BigDecimal qty = qr.unqualifiedQty() != null && qr.unqualifiedQty().compareTo(BigDecimal.ZERO) > 0
                ? qr.unqualifiedQty()
                : BigDecimal.ONE;

        MesReworkOrder entity = MesReworkOrderDraft.$.produce(draft -> {
            draft.setReworkNo(reworkNo);
            draft.applyQualityRecord(q -> q.setId(qr.id()));
            draft.applyWorkOrder(o -> o.setId(qr.workOrder().id()));
            draft.applyMaterial(m -> m.setId(qr.workOrder().material().id()));
            draft.setDefectCode(StrUtil.nullToEmpty(qr.defectReason()));
            draft.setReworkQty(qty);
            draft.setCompletedQty(BigDecimal.ZERO);
            draft.setScrapQty(BigDecimal.ZERO);
            draft.setCorrectiveAction(StrUtil.nullToEmpty(qr.disposition()));
            draft.setOwnerName(StrUtil.nullToEmpty(qr.inspectorName()));
            draft.setStatus(STATUS_OPEN);
            draft.setPlanFinishTime(LocalDateTime.now().plusDays(1));
            draft.setRemark("由质检单 " + qr.recordNo() + " 一键发起");
        });

        return sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insert(MesReworkOrderSaveInput input) {
        String reworkNo = StrUtil.isNotBlank(input.getReworkNo())
                ? input.getReworkNo().trim()
                : "RW" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();

        MesReworkOrder entity = MesReworkOrderDraft.$.produce(input.toEntity(), draft -> {
            draft.setReworkNo(reworkNo);
            if (input.getReworkQty() == null) draft.setReworkQty(BigDecimal.ZERO);
            if (input.getCompletedQty() == null) draft.setCompletedQty(BigDecimal.ZERO);
            if (input.getScrapQty() == null) draft.setScrapQty(BigDecimal.ZERO);
            if (StrUtil.isBlank(input.getStatus())) draft.setStatus(STATUS_OPEN);
        });
        return sqlClient.saveCommand(entity).setMode(SaveMode.INSERT_ONLY).execute().getModifiedEntity().id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean update(MesReworkOrderUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean startRework(Long id) {
        MesReworkOrder existing = sqlClient.findById(MesReworkOrder.class, id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "返工单不存在");
        }
        MesReworkOrder updated = MesReworkOrderDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus(STATUS_IN_PROGRESS);
        });
        return sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute().getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean closeRework(Long id, MesReworkOrderCloseInput input) {
        MesReworkOrder existing = sqlClient.findById(MesReworkOrder.class, id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "返工单不存在");
        }
        MesReworkOrder updated = MesReworkOrderDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus(STATUS_CLOSED);
            draft.setActualFinishTime(LocalDateTime.now());
            if (input != null) {
                if (input.getCompletedQty() != null) draft.setCompletedQty(input.getCompletedQty());
                if (input.getScrapQty() != null) draft.setScrapQty(input.getScrapQty());
                if (StrUtil.isNotBlank(input.getRootCause())) draft.setRootCause(input.getRootCause());
                if (StrUtil.isNotBlank(input.getCorrectiveAction())) draft.setCorrectiveAction(input.getCorrectiveAction());
                if (StrUtil.isNotBlank(input.getOwnerName())) draft.setOwnerName(input.getOwnerName());
                if (StrUtil.isNotBlank(input.getRemark())) draft.setRemark(input.getRemark());
            }
        });
        return sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute().getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesReworkOrder.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
