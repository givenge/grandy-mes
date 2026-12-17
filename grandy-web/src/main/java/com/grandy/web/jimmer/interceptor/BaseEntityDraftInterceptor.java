package com.grandy.web.jimmer.interceptor;

import cn.dev33.satoken.stp.StpUtil;
import com.grandy.web.domain.BaseEntity;
import com.grandy.web.domain.BaseEntityDraft;
import com.grandy.web.domain.BaseEntityProps;
import org.babyfish.jimmer.ImmutableObjects;
import org.babyfish.jimmer.sql.DraftInterceptor;
import org.jetbrains.annotations.NotNull;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class BaseEntityDraftInterceptor
        implements DraftInterceptor<BaseEntity, BaseEntityDraft> {

    @Override
    public void beforeSave(@NotNull BaseEntityDraft draft, @Nullable BaseEntity original) {
        if (!ImmutableObjects.isLoaded(draft, BaseEntityProps.UPDATE_TIME)) {
            draft.setUpdateTime(LocalDateTime.now());
        }

        Integer loginId = getSafeLoginId();

        if (loginId != null && !ImmutableObjects.isLoaded(draft, BaseEntityProps.UPDATE_BY)) {
            draft.applyUpdateBy(user -> user.setId(loginId));
        }

        if (original == null) {
            if (!ImmutableObjects.isLoaded(draft, BaseEntityProps.CREATE_TIME)) {
                draft.setCreateTime(LocalDateTime.now());
            }
            if (loginId != null && !ImmutableObjects.isLoaded(draft, BaseEntityProps.CREATE_BY)) {
                draft.applyCreateBy(user -> user.setId(loginId));
            }
        }
    }

    /**
     * 安全获取登录人 ID：
     * - Web + 已登录：返回用户 ID
     * - 测试 / 定时任务 / 无登录态：返回 null
     */
    private Integer getSafeLoginId() {
        try {
            if (StpUtil.isLogin()) {
                return StpUtil.getLoginIdAsInt();
            }
        } catch (Exception ignored) {
            // SaTokenContext 未初始化等情况，直接忽略
        }
        return null;
    }
}