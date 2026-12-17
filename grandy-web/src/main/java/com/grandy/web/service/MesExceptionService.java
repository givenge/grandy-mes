package com.grandy.web.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.*;
import com.grandy.web.security.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class MesExceptionService {

    private final JSqlClient sqlClient;
    private final MessageService messageService;

    public MesExceptionDetailView selectMesExceptionById(Long id) {
        return sqlClient.findById(MesExceptionDetailView.class, id);
    }

    public Page<MesExceptionPageView> selectMesExceptionPage(MesExceptionSpecification spec, PageQuery pageQuery) {
        MesExceptionTable table = MesExceptionTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesExceptionPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesExceptionPageView> selectMesExceptionList(MesExceptionSpecification spec) {
        MesExceptionTable table = MesExceptionTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesExceptionPageView.class))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesException(MesExceptionSaveInput input) {
        String exceptionNo = StrUtil.isNotBlank(input.getExceptionNo())
                ? input.getExceptionNo().trim()
                : "EX" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
        String severity = StrUtil.isNotBlank(input.getSeverity()) ? input.getSeverity() : "MEDIUM";
        String exceptionType = StrUtil.isNotBlank(input.getExceptionType()) ? input.getExceptionType() : "PROCESS";

        MesException entity = MesExceptionDraft.$.produce(input.toEntity(), draft -> {
            draft.setExceptionNo(exceptionNo);
            draft.setExceptionType(exceptionType);
            draft.setSeverity(severity);
            draft.setStatus("OPEN");
            draft.setReporterName(CurrentUserContext.bindOperatorName(input.getReporterName()));
            if (input.getOccurTime() == null) {
                draft.setOccurTime(LocalDateTime.now());
            }
        });

        Long id = sqlClient.saveCommand(entity)
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();

        if ("HIGH".equalsIgnoreCase(severity) || "CRITICAL".equalsIgnoreCase(severity)) {
            sendAlarmNotification(id, exceptionNo, input.getTitle(), severity, input.getDescription());
        }
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleException(Long id, MesExceptionHandleInput input) {
        MesException existing = sqlClient.findById(MesException.class, id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产异常不存在");
        }
        MesException updated = MesExceptionDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus("HANDLING");
            if (input != null && StrUtil.isNotBlank(input.getHandlerName())) {
                draft.setHandlerName(input.getHandlerName());
            }
            if (input != null && StrUtil.isNotBlank(input.getHandleResult())) {
                draft.setHandleResult(input.getHandleResult());
            }
        });
        sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public void closeException(Long id, MesExceptionHandleInput input) {
        MesException existing = sqlClient.findById(MesException.class, id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "生产异常不存在");
        }
        MesException updated = MesExceptionDraft.$.produce(draft -> {
            draft.setId(id);
            draft.setStatus("CLOSED");
            draft.setCloseTime(LocalDateTime.now());
            if (input != null && StrUtil.isNotBlank(input.getHandlerName())) {
                draft.setHandlerName(input.getHandlerName());
            }
            if (input != null && StrUtil.isNotBlank(input.getHandleResult())) {
                draft.setHandleResult(input.getHandleResult());
            }
        });
        sqlClient.saveCommand(updated).setMode(SaveMode.UPDATE_ONLY).execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesException(MesExceptionUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesExceptionByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesException.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }

    private void sendAlarmNotification(Long exceptionId, String exceptionNo, String title, String severity, String desc) {
        try {
            long receiverId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : 1L;
            Message alarm = MessageDraft.$.produce(draft -> {
                draft.setType("ALARM");
                draft.setTitle("[" + severity + "] 生产异常: " + title);
                draft.setContent("异常编号 " + exceptionNo + (StrUtil.isNotBlank(desc) ? " - " + desc : ""));
                draft.applyReceiver(user -> user.setId(receiverId));
                draft.setRead(false);
                draft.setExtras(Map.of("exceptionId", exceptionId, "exceptionNo", exceptionNo, "severity", severity));
            });
            messageService.sendMessage(alarm);
        } catch (Exception e) {
            log.warn("发送生产异常告警消息失败: exceptionNo={}", exceptionNo, e);
        }
    }
}
