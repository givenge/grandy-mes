package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;

import java.util.List;

@Table(name = "sys_role")
@Entity
public interface Role extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String roleName();

    @Key
    String roleKey();

    @Default("0")
    int roleSort();

    /**
     * 角色状态（1正常 0停用）
     */
    @Default("1")
    String status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();

    @ManyToMany
    @JoinTable(
            name = "sys_role_menu",
            joinColumnName = "role_id",
            inverseJoinColumnName = "menu_id"
    )
    List<Menu> menus();

    @ManyToMany(mappedBy = "roles")
    List<User> users();
}
