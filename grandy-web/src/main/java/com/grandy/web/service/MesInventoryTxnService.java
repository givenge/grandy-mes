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
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MesInventoryTxnService {

    private final JSqlClient sqlClient;

    public Page<MesInventoryTxnPageView> selectMesInventoryTxnPage(MesInventoryTxnSpecification spec, PageQuery pageQuery) {
        MesInventoryTxnTable table = MesInventoryTxnTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesInventoryTxnPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesInventoryTxnPageView> selectMesInventoryTxnList(MesInventoryTxnSpecification spec) {
        MesInventoryTxnTable table = MesInventoryTxnTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesInventoryTxnPageView.class))
                .execute();
    }

    /**
     * 执行线边库存出入库流水（ISSUE领料扣减 / RETURN退料增加 / INBOUND入库增加 / ADJUST盘点直接调整）
     */
    @Transactional(rollbackFor = Exception.class)
    public Long executeInventoryTxn(MesInventoryTxnSaveInput input) {
        String txnType = input.getTxnType().toUpperCase();
        String location = StrUtil.isNotBlank(input.getLocation()) ? input.getLocation().trim() : "DEFAULT";
        String batchNo = StrUtil.isNotBlank(input.getBatchNo()) ? input.getBatchNo().trim() : "";

        MesInventoryTable invTable = MesInventoryTable.$;
        // 悲观行锁（SELECT ... FOR UPDATE），防止高并发领料/调整导致超扣与脏写
        MesInventory existing = sqlClient.createQuery(invTable)
                .where(invTable.material().id().eq(input.getMaterialId()))
                .where(invTable.location().eq(location))
                .where(invTable.batchNo().eq(batchNo))
                .select(invTable)
                .forUpdate()
                .fetchOneOrNull();

        BigDecimal currentQty = existing != null ? existing.qty() : BigDecimal.ZERO;
        BigDecimal lockedQty = existing != null && existing.lockedQty() != null ? existing.lockedQty() : BigDecimal.ZERO;
        BigDecimal availableQty = currentQty.subtract(lockedQty);
        BigDecimal signedDelta = switch (txnType) {
            case "ISSUE" -> input.getChangeQty().negate();
            case "RETURN", "INBOUND" -> input.getChangeQty();
            case "ADJUST" -> input.getChangeQty().subtract(currentQty);
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的库存流水类型: " + txnType);
        };

        if ("ISSUE".equals(txnType) && availableQty.compareTo(input.getChangeQty()) < 0) {
            throw new BusinessException(ResultCode.FAIL, "线边可用库存不足，当前可用: " + availableQty + "，尝试领用: " + input.getChangeQty());
        }
        BigDecimal balanceQty = currentQty.add(signedDelta);
        if (balanceQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ResultCode.FAIL, "线边库存不足，当前库存: " + currentQty + "，尝试领用: " + input.getChangeQty());
        }

        if (existing == null) {
            MesInventory newInv = MesInventoryDraft.$.produce(draft -> {
                draft.applyMaterial(m -> m.setId(input.getMaterialId()));
                if (input.getWorkshopId() != null) {
                    draft.applyWorkshop(w -> w.setId(input.getWorkshopId()));
                }
                draft.setLocation(location);
                draft.setBatchNo(batchNo);
                draft.setQty(balanceQty);
                draft.setLockedQty(BigDecimal.ZERO);
            });
            sqlClient.saveCommand(newInv).setMode(SaveMode.INSERT_ONLY).execute();
        } else {
            MesInventory updatedInv = MesInventoryDraft.$.produce(draft -> {
                draft.setId(existing.id());
                draft.setQty(balanceQty);
            });
            sqlClient.saveCommand(updatedInv).setMode(SaveMode.UPDATE_ONLY).execute();
        }

        String txnNo = StrUtil.isNotBlank(input.getTxnNo())
                ? input.getTxnNo().trim()
                : "TX" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();

        MesInventoryTxn txn = MesInventoryTxnDraft.$.produce(input.toEntity(), draft -> {
            draft.setTxnNo(txnNo);
            draft.setTxnType(txnType);
            draft.setLocation(location);
            draft.setBatchNo(batchNo);
            draft.setChangeQty(signedDelta);
            draft.setBalanceQty(balanceQty);
            draft.setOperatorName(CurrentUserContext.bindOperatorName(input.getOperatorName()));
            draft.setTxnTime(input.getTxnTime() != null ? input.getTxnTime() : LocalDateTime.now());
        });

        return sqlClient.saveCommand(txn)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }
}
