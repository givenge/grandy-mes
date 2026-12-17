package com.grandy.web.service;

import cn.dev33.satoken.stp.StpUtil;
import com.grandy.web.domain.Message;
import com.grandy.web.domain.MessageFetcher;
import com.grandy.web.domain.MessageTable;
import com.grandy.web.domain.PageQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 消息服务
 *
 * @author grandy
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageService {

    private final JSqlClient sqlClient;

    /**
     * 发送消息
     *
     * @param message 消息实体
     */
    public void sendMessage(Message message) {
        sqlClient.saveCommand(message).setMode(SaveMode.INSERT_ONLY).execute();
        log.info("发送消息: type={}, title={}, receiverId={}",
                message.type(), message.title(), message.receiver().id());
    }

    /**
     * 获取用户未读消息数量
     *
     * @return 数量
     */
    public long getUnreadCount() {
        MessageTable table = MessageTable.$;
        return sqlClient.createQuery(table)
                .where(table.receiver().id().eq(StpUtil.getLoginIdAsLong()))
                .where(table.read().eq(false))
                .select(table.count())
                .fetchOne();
    }

    /**
     * 获取用户消息列表
     *
     * @return 消息列表
     */
    public Page<Message> selectMessagePage(PageQuery pageQuery) {
        MessageTable table = MessageTable.$;
        return sqlClient.createQuery(table)
                .where(table.receiver().id().eq(StpUtil.getLoginIdAsLong()))
                .orderBy(table.id().desc())
                .select(table.fetch(MessageFetcher.$
                        .type()
                        .title()
                        .content()
                        .createTime()
                        .extras()
                        .read()))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 标记已读
     *
     * @param id 消息ID
     */
    public void readMessage(long id) {
        MessageTable table = MessageTable.$;
        sqlClient.createUpdate(table)
                .set(table.read(), true)
                .where(table.id().eq(id))
                .where(table.receiver().id().eq(StpUtil.getLoginIdAsLong()))
                .execute();
    }

    /**
     * 全部已读
     */
    public void readAll() {
        MessageTable table = MessageTable.$;
        sqlClient.createUpdate(table)
                .set(table.read(), true)
                .where(table.receiver().id().eq(StpUtil.getLoginIdAsLong()))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMessageByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            return false;
        }

        MessageTable table = MessageTable.$;
        List<Long> ownedIds = sqlClient.createQuery(table)
                .where(table.id().in(Arrays.asList(ids)))
                .where(table.receiver().id().eq(StpUtil.getLoginIdAsLong()))
                .select(table.id())
                .execute();
        if (ownedIds.isEmpty()) {
            return false;
        }

        return sqlClient.deleteByIds(Message.class, ownedIds)
                .getTotalAffectedRowCount() > 0;
    }
}
