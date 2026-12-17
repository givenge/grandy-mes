package com.grandy.web.service;

import cn.hutool.core.util.StrUtil;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.MesEquipment;
import com.grandy.web.domain.MesEquipmentDraft;
import com.grandy.web.domain.MesEquipmentLog;
import com.grandy.web.domain.MesEquipmentLogDraft;
import com.grandy.web.domain.MesEquipmentLogTable;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MesEquipmentLogService {

    private final JSqlClient sqlClient;

    public MesEquipmentLogDetailView selectMesEquipmentLogById(Long id) {
        return sqlClient.findById(MesEquipmentLogDetailView.class, id);
    }

    public Page<MesEquipmentLogPageView> selectMesEquipmentLogPage(MesEquipmentLogSpecification spec, PageQuery pageQuery) {
        MesEquipmentLogTable table = MesEquipmentLogTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesEquipmentLogPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesEquipmentLogPageView> selectMesEquipmentLogList(MesEquipmentLogSpecification spec) {
        MesEquipmentLogTable table = MesEquipmentLogTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesEquipmentLogPageView.class))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesEquipmentLog(MesEquipmentLogSaveInput input) {
        MesEquipment equipment = sqlClient.findById(MesEquipment.class, input.getEquipmentId());
        if (equipment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "设备不存在");
        }
        String logType = StrUtil.isNotBlank(input.getLogType()) ? input.getLogType() : "INSPECTION";
        LocalDateTime logTime = input.getLogTime() != null ? input.getLogTime() : LocalDateTime.now();

        MesEquipmentLog entity = MesEquipmentLogDraft.$.produce(input.toEntity(), draft -> {
            draft.setLogType(logType);
            if (StrUtil.isBlank(input.getStatus())) {
                draft.setStatus("INSPECTION".equalsIgnoreCase(logType) ? "DONE" : "OPEN");
            }
            draft.setLogTime(logTime);
        });

        Long logId = sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();

        if ("INSPECTION".equalsIgnoreCase(logType)) {
            MesEquipment eqUpdate = MesEquipmentDraft.$.produce(draft -> {
                draft.setId(equipment.id());
                draft.setLastInspectionTime(logTime);
            });
            sqlClient.saveCommand(eqUpdate).setMode(SaveMode.UPDATE_ONLY).execute();
        } else if ("REPAIR".equalsIgnoreCase(logType)) {
            MesEquipment eqUpdate = MesEquipmentDraft.$.produce(draft -> {
                draft.setId(equipment.id());
                draft.setStatus("FAULT");
            });
            sqlClient.saveCommand(eqUpdate).setMode(SaveMode.UPDATE_ONLY).execute();
        }
        return logId;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesEquipmentLog(MesEquipmentLogUpdateInput input) {
        MesEquipmentLog existing = sqlClient.findById(MesEquipmentLog.class, input.getId());
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "设备记录不存在");
        }
        boolean ok = sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
        if (ok && "REPAIR".equalsIgnoreCase(existing.logType()) && "DONE".equalsIgnoreCase(input.getStatus())) {
            MesEquipment eqUpdate = MesEquipmentDraft.$.produce(draft -> {
                draft.setId(existing.equipment().id());
                draft.setStatus("IDLE");
            });
            sqlClient.saveCommand(eqUpdate).setMode(SaveMode.UPDATE_ONLY).execute();
        }
        return ok;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesEquipmentLogByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesEquipmentLog.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
