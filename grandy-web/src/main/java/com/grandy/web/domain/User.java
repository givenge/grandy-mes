package com.grandy.web.domain;

import com.grandy.web.resolver.UserMenuResolver;
import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.util.List;

@Table(name = "sys_user")
@Entity
public interface User extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String userName();

    String password();

    @Nullable
    String nickName();

    @Nullable
    String phone();

    @Nullable
    Integer sex();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();

    @ManyToMany
    @JoinTable(name = "sys_user_role", joinColumnName = "user_id", inverseJoinColumnName = "role_id")
    List<Role> roles();

    /**
     * 微信openid
     */
    @Nullable
    String openid();

    /**
     * 所属车间ID（为空表示全厂数据权限）
     */
    @Nullable
    Long workshopId();

    @Transient(UserMenuResolver.class)
    List<Menu> menus();
}
