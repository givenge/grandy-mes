package com.grandy.framework.satoken;

import com.grandy.framework.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 角色权限缓存服务
 *
 * @author grandy
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RolePermsCacheService {

    private static final String CACHE_PREFIX = "perms:";

    private final RedisUtil redisUtil;

    /**
     * 刷新角色权限缓存
     *
     * @param roleKey 角色标识
     * @param perms   权限列表
     */
    public void refreshRolePerms(String roleKey, List<String> perms) {
        if (!StringUtils.hasText(roleKey)) {
            return;
        }
        String cacheKey = CACHE_PREFIX + roleKey;
        // 清除旧缓存
        redisUtil.deleteObject(cacheKey);
        // 设置新缓存
        if (perms != null && !perms.isEmpty()) {
            redisUtil.setCacheSet(cacheKey, new HashSet<>(perms));
            log.debug("刷新角色权限缓存: roleKey={}, perms={}", roleKey, perms);
        }
    }

    /**
     * 获取角色权限列表
     *
     * @param roleKey 角色标识
     * @return 权限集合
     */
    public Set<String> getRolePerms(String roleKey) {
        if (!StringUtils.hasText(roleKey)) {
            return Collections.emptySet();
        }
        String cacheKey = CACHE_PREFIX + roleKey;
        return redisUtil.getCacheSet(cacheKey);
    }

    /**
     * 删除角色权限缓存
     *
     * @param roleKey 角色标识
     */
    public void evictRolePerms(String roleKey) {
        if (!StringUtils.hasText(roleKey)) {
            return;
        }
        String cacheKey = CACHE_PREFIX + roleKey;
        redisUtil.deleteObject(cacheKey);
        log.debug("删除角色权限缓存: roleKey={}", roleKey);
    }
}