package com.grandy.framework.satoken;

import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 自定义权限加载接口实现类
 */
@RequiredArgsConstructor
@Component
public class StpInterfaceImpl implements StpInterface {

    private final RolePermsCacheService rolePermsCacheService;

    /**
     * 返回一个账号所拥有的权限码集合
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        List<String> roleList = getRoleList(loginId, loginType);
        if (roleList.contains("admin")) {
            return List.of("*");
        }
        List<String> permissionList = new ArrayList<>();
        for (String role : roleList) {
            Set<String> perms = rolePermsCacheService.getRolePerms(role);
            permissionList.addAll(perms);
        }
        return permissionList;
    }

    /**
     * 返回一个账号所拥有的角色标识集合 (权限与角色可分开校验)
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Object value = StpUtil.getSession().get("roles");
        if (!(value instanceof Iterable<?> roles)) {
            return List.of();
        }

        List<String> roleList = new ArrayList<>();
        for (Object role : roles) {
            if (role != null) {
                roleList.add(role.toString());
            }
        }
        return roleList;
    }
}
