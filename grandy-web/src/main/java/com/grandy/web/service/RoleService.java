package com.grandy.web.service;

import cn.dev33.satoken.stp.StpUtil;
import com.grandy.framework.satoken.RolePermsCacheService;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.RoleInput;
import com.grandy.web.domain.dto.RoleSpecification;
import com.grandy.web.domain.dto.RoleView;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.JSqlClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@RequiredArgsConstructor
@Service
public class RoleService {

    private final JSqlClient sqlClient;
    private final RolePermsCacheService rolePermsCacheService;

    public List<RoleView> list(RoleSpecification specification) {
        RoleTable table = RoleTable.$;
        return sqlClient.createQuery(table)
                .where(specification)
                .orderBy(table.roleSort())
                .select(table.fetch(RoleView.class))
                .execute();
    }

    public Role findById(long id) {
        return sqlClient.findById(RoleFetcher.$.allScalarFields().menus(MenuFetcher.$.allScalarFields().recursiveChildren()), id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(RoleInput input) {
        String oldRoleKey = null;
        if (input.getId() != null) {
            Role oldRole = sqlClient.findById(RoleFetcher.$.roleKey(), input.getId());
            if (oldRole != null) {
                oldRoleKey = oldRole.roleKey();
            }
        }

        Role role = sqlClient.saveCommand(input).execute().getModifiedEntity();
        if (oldRoleKey != null && !oldRoleKey.equals(role.roleKey())) {
            rolePermsCacheService.evictRolePerms(oldRoleKey);
        }
        refreshRolePerms(role.id());
        kickOutUsersByRoleIds(List.of(role.id()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> ids) {
        // 先获取要删除的角色信息，以便清除缓存
        List<Role> roles = sqlClient.findByIds(Role.class, ids);
        List<Long> userIds = findUserIdsByRoleIds(ids);
        sqlClient.deleteByIds(Role.class, ids);
        // 清除缓存
        for (Role role : roles) {
            rolePermsCacheService.evictRolePerms(role.roleKey());
        }
        userIds.forEach(StpUtil::kickout);
    }

    private void kickOutUsersByRoleIds(List<Long> roleIds) {
        findUserIdsByRoleIds(roleIds).forEach(StpUtil::kickout);
    }

    private List<Long> findUserIdsByRoleIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }

        UserTable table = UserTable.$;
        return sqlClient.createQuery(table)
                .where(table.roles(role -> role.id().in(roleIds)))
                .select(table.id())
                .execute();
    }

    /**
     * 刷新角色权限缓存
     *
     * @param roleId 角色ID
     */
    public void refreshRolePerms(long roleId) {
        Role role = sqlClient.findById(RoleFetcher.$.roleKey().menus(MenuFetcher.$.perms().status()), roleId);
        if (role != null) {
            // 获取角色对应的所有启用菜单与按钮权限
            List<String> perms = role.menus().stream()
                    .filter(menu -> !"0".equals(menu.status()))
                    .map(Menu::perms)
                    .filter(StringUtils::hasText)
                    .toList();
            rolePermsCacheService.refreshRolePerms(role.roleKey(), perms);
        }
    }
}
