package com.grandy.web.service;

import com.grandy.web.domain.Menu;
import com.grandy.web.domain.MenuTable;
import com.grandy.web.domain.RoleTable;
import com.grandy.web.domain.dto.MenuInput;
import com.grandy.web.domain.dto.MenuSpecification;
import com.grandy.web.domain.dto.MenuTreeView;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class MenuService {

    private final JSqlClient sqlClient;
    private final RoleService roleService;

    public MenuService(JSqlClient sqlClient, RoleService roleService) {
        this.sqlClient = sqlClient;
        this.roleService = roleService;
    }


    public MenuTreeView findById(int id) {
        return sqlClient.findById(MenuTreeView.class, id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(MenuInput input) {
        Set<Long> affectedRoleIds = input.getId() == null
                ? Set.of()
                : findRoleIdsByMenuIds(List.of(input.getId()));
        sqlClient.saveCommand(input).execute();
        refreshRolePerms(affectedRoleIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Integer> ids) {
        List<Long> menuIds = ids.stream().map(Integer::longValue).toList();
        Set<Long> affectedRoleIds = findRoleIdsByMenuIds(menuIds);
        sqlClient.deleteByIds(Menu.class, ids);
        refreshRolePerms(affectedRoleIds);
    }

    public List<MenuTreeView> selectMenuTreeByUserId(long userId) {
        MenuTable table = MenuTable.$;
        Set<Long> authorizedMenuIds = new HashSet<>(sqlClient.createQuery(table)
                .where(table.roles(role -> Predicate.and(
                        role.status().eq("1"),
                        role.users(user -> user.id().eq(userId))
                )))
                .where(table.status().eq("1"))
                .where(table.visible().eq("0"))
                .where(table.menuType().in(List.of("M", "C")))
                .select(table.id())
                .execute());
        if (authorizedMenuIds.isEmpty()) {
            return List.of();
        }

        // 先查询完整的启用菜单树，再按授权 ID 裁剪，保证父目录和子菜单关系完整。
        List<MenuTreeView> roots = sqlClient.createQuery(table)
                .where(table.parentId().eq(0L))
                .where(table.status().eq("1"))
                .where(table.visible().eq("0"))
                .where(table.menuType().in(List.of("M", "C")))
                .orderBy(table.parentId(), table.orderNum())
                .select(table.fetch(MenuTreeView.class))
                .execute();
        return retainAuthorizedTrees(roots, authorizedMenuIds);
    }

    public List<MenuTreeView> treeSelect(MenuSpecification specification) {
        MenuTable table = MenuTable.$;
        specification.setParentId(specification.getParentId() == null ? 0 : specification.getParentId());
        return sqlClient.createQuery(table)
                .where(specification)
                .orderBy(table.orderNum())
                .select(table.fetch(MenuTreeView.class))
                .execute();
    }

    private Set<Long> findRoleIdsByMenuIds(List<Long> menuIds) {
        if (menuIds.isEmpty()) {
            return Set.of();
        }

        RoleTable table = RoleTable.$;
        return new HashSet<>(sqlClient.createQuery(table)
                .where(table.menus(menu -> menu.id().in(menuIds)))
                .select(table.id())
                .execute());
    }

    private void refreshRolePerms(Set<Long> roleIds) {
        roleIds.forEach(roleService::refreshRolePerms);
    }

    private List<MenuTreeView> retainAuthorizedTrees(List<MenuTreeView> menus, Set<Long> authorizedMenuIds) {
        List<MenuTreeView> result = new ArrayList<>();
        for (MenuTreeView menu : menus) {
            MenuTreeView retained = retainAuthorizedTree(menu, authorizedMenuIds);
            if (retained != null) {
                result.add(retained);
            }
        }
        return result;
    }

    private MenuTreeView retainAuthorizedTree(MenuTreeView menu, Set<Long> authorizedMenuIds) {
        List<MenuTreeView> retainedChildren = retainAuthorizedTrees(
                menu.getChildren() == null ? List.of() : menu.getChildren(),
                authorizedMenuIds
        );
        if (!authorizedMenuIds.contains(menu.getId()) && retainedChildren.isEmpty()) {
            return null;
        }

        MenuTreeView copy = new MenuTreeView();
        copy.setId(menu.getId());
        copy.setCreateTime(menu.getCreateTime());
        copy.setUpdateTime(menu.getUpdateTime());
        copy.setRemark(menu.getRemark());
        copy.setMenuName(menu.getMenuName());
        copy.setOrderNum(menu.getOrderNum());
        copy.setPath(menu.getPath());
        copy.setComponent(menu.getComponent());
        copy.setFrame(menu.isFrame());
        copy.setCache(menu.isCache());
        copy.setMenuType(menu.getMenuType());
        copy.setVisible(menu.getVisible());
        copy.setStatus(menu.getStatus());
        copy.setPerms(menu.getPerms());
        copy.setIcon(menu.getIcon());
        copy.setParentId(menu.getParentId());
        copy.setChildren(retainedChildren);
        return copy;
    }
}
