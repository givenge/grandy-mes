package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.util.List;

@Entity
@Table(name = "sys_menu")
public interface Menu extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String menuName();

    @Default("0")
    int orderNum();

    @Nullable
    String path();

    @Nullable
    String component();

    @Column(name = "is_frame")
    @Default("true")
    boolean isFrame();

    @Column(name = "is_cache")
    @Default("false")
    boolean isCache();

    @Default("M")
    @Nullable
    String menuType();

    @Default("0")
    @Nullable
    String visible();

    /**
     * 菜单状态:1正常 0-停用
     */
    @Default("1")
    @Nullable
    String status();

    @Nullable
    String perms();

    @Nullable
    String icon();

    @ManyToMany(mappedBy = "menus")
    List<Role> roles();

    @Nullable
    @ManyToOne
    Menu parent();

    @OneToMany(mappedBy = "parent")
    List<Menu> children();
}
