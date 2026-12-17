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
            draft.setOwnerName(CurrentUserContext.bindOperatorName(qr.inspectorName()));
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
            draft.setOwnerName(CurrentUserContext.bindOperatorName(input.getOwnerName()));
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
        MesReworkOrderTable rwTable = MesReworkOrderTable.$;
        MesReworkOrder existing = sqlClient.createQuery(rwTable)
                .where(rwTable.id().eq(id))
                .select(rwTable.fetch(MesReworkOrderFetcher.$.allScalarFields().workOrder()))
                .forUpdate()
                .fetchOneOrNull();
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "返工单不存在");
        }
        if (STATUS_CLOSED.equals(existing.status())) {
            throw new BusinessException(ResultCode.FAIL, "该返工单已闭环，禁止重复闭环");
        }

        BigDecimal completedQty = input != null && input.getCompletedQty() != null
                ? input.getCompletedQty()
                : existing.reworkQty();
        BigDecimal scrapQty = input != null && input.getScrapQty() != null
                ? input.getScrapQty()
                : BigDecimal.ZERO;
        LocalDateTime now = LocalDateTime.now();

        MesReworkOrder updated = MesReworkOrderDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus(STATUS_CLOSED);
            draft.setActualFinishTime(now);
            draft.setCompletedQty(completedQty);
            draft.setScrapQty(scrapQty);
            draft.setOwnerName(CurrentUserContext.bindOperatorName(
                    input != null && StrUtil.isNotBlank(input.getOwnerName()) ? input.getOwnerName() : existing.ownerName()
            ));
            if (input != null) {
                if (StrUtil.isNotBlank(input.getRootCause())) draft.setRootCause(input.getRootCause());
                if (StrUtil.isNotBlank(input.getCorrectiveAction())) draft.setCorrectiveAction(input.getCorrectiveAction());
                if (StrUtil.isNotBlank(input.getRemark())) draft.setRemark(input.getRemark());
            }
        });
        boolean ok = sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute().getTotalAffectedRowCount() > 0;

        // 返工闭环自动回写原生产工单完工数与报废数（悲观行锁）
        if (ok && (completedQty.compareTo(BigDecimal.ZERO) > 0 || scrapQty.compareTo(BigDecimal.ZERO) > 0)) {
            MesWorkOrderTable woTable = MesWorkOrderTable.$;
            MesWorkOrder wo = sqlClient.createQuery(woTable)
                    .where(woTable.id().eq(existing.workOrder().id()))
                    .select(woTable)
                    .forUpdate()
                    .fetchOneOrNull();
            if (wo != null && !MesWorkOrderService.STATUS_CLOSED.equals(wo.status())) {
                BigDecimal nextCompleted = wo.completedQty().add(completedQty);
                BigDecimal nextScrap = wo.scrapQty().add(scrapQty);
                String nextStatus = nextCompleted.compareTo(wo.planQty()) >= 0
                        ? MesWorkOrderService.STATUS_COMPLETED
                        : wo.status();
                MesWorkOrder updatedWo = MesWorkOrderDraft.$.produce(draft -> {
                    draft.setId(wo.id());
                    draft.setCompletedQty(nextCompleted);
                    draft.setScrapQty(nextScrap);
                    draft.setStatus(nextStatus);
                    if (MesWorkOrderService.STATUS_COMPLETED.equals(nextStatus) && wo.actualEndTime() == null) {
                        draft.setActualEndTime(now);
                    }
                });
                sqlClient.saveCommand(updatedWo).setMode(SaveMode.UPDATE_ONLY).execute();
            }
        }
        return ok;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesReworkOrder.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
