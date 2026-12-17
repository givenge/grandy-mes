package com.grandy.web.service;


import cn.hutool.crypto.digest.BCrypt;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


@RequiredArgsConstructor
@Slf4j
@Service
public class UserService {
    private final JSqlClient sqlClient;
    private final WxService wxService;

    private static final long LOGIN_TIMEOUT = 86400L;           // 普通登录有效期：1天
    private static final long WX_LOGIN_TIMEOUT = 2592000L;      // 微信登录有效期：30天

    /**
     * 用户登录
     *
     * @param userInput 登录信息
     */
    public void login(UserLoginInput userInput) {
        User user = getByUserName(userInput.getUserName());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        if (!BCrypt.checkpw(userInput.getPassword(), user.password())) {
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
        }
        doLogin(user, LOGIN_TIMEOUT);
    }

    /**
     * 微信手机号登录
     *
     * @param userInput 登录信息
     */
    public void wxLogin(WxLoginInput userInput) {
        String openid = wxService.wxLogin(userInput.getJsCode());
        UserView userView = getByOpenId(openid);
        if (userView == null) {
            String phone = wxService.getPhone(userInput.getPhoneCode());
            try {
                sqlClient.saveCommand(
                        UserDraft.$.produce(
                                draft -> draft
                                        .setOpenid(openid)
                                        .setUserName(phone)
                                        .setNickName(phone)
                                        .setPhone(phone)
                                        .setPassword(BCrypt.hashpw(phone))
                                        .setSex(1)
                        )
                ).setMode(SaveMode.INSERT_ONLY).execute();
            } catch (RuntimeException exception) {
                // 并发请求可能由另一请求先完成注册；以唯一 openid 结果收敛到同一用户。
                try {
                    userView = getByOpenId(openid);
                } catch (RuntimeException lookupException) {
                    exception.addSuppressed(lookupException);
                    throw exception;
                }
                if (userView == null) {
                    throw exception;
                }
            }
            if (userView == null) {
                userView = getByOpenId(openid);
            }
        }
        doLogin(userView.toEntity(), WX_LOGIN_TIMEOUT);
    }

    /**
     * 执行登录操作
     *
     * @param user    用户信息
     * @param timeout 超时时间（秒）
     */
    private void doLogin(User user, long timeout) {
        Set<String> roleKeys = user.roles()
                .stream()
                .map(Role::roleKey)
                .collect(Collectors.toSet());
        StpUtil.login(user.id(), timeout);
        SaSession session = StpUtil.getSession();
        session.set("roles", roleKeys);
        session.set("userName", user.userName());
        session.set("nickName", user.nickName() != null && !user.nickName().isBlank() ? user.nickName() : user.userName());
        if (user.workshopId() != null) {
            session.set("workshopId", user.workshopId());
        } else {
            session.delete("workshopId");
        }
    }

    /**
     * 根据用户名查询用户信息
     *
     * @param userName 用户名
     * @return 返回匹配的用户对象，如果未找到则返回null
     */
    public User getByUserName(String userName) {
        UserTable userTable = UserTable.$;
        return sqlClient.createQuery(userTable)
                .where(userTable.userName().eq(userName))
                .select(userTable.fetch(Fetchers.USER_FETCHER
                        .userName()
                        .nickName()
                        .workshopId()
                        .password()
                        .roles(
                                Fetchers.ROLE_FETCHER.roleKey()
                        )))
                .fetchOneOrNull();
    }

    /**
     * 检查用户名是否存在
     *
     * @param userName 用户名
     * @return true表示用户名已存在，false表示用户名不存在
     */
    public boolean checkUserNameExists(String userName) {
        UserTable userTable = UserTable.$;
        return sqlClient.createQuery(userTable).where(userTable.userName().eq(userName)).exists();
    }

    public boolean checkPhoneExists(String phone) {
        UserTable userTable = UserTable.$;
        return sqlClient.createQuery(userTable).where(userTable.phone().eq(phone)).exists();
    }

    /**
     * 添加用户
     *
     * @param input 用户对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void add(UserInput input) {
        input.setPassword(BCrypt.hashpw(input.getPassword()));
        sqlClient.saveCommand(input).execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(UserUpdateInput input) {
        sqlClient.saveCommand(input).execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updatePassword(long userId, String newPassword) {
        if (sqlClient.findById(User.class, userId) == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        savePasswordHash(userId, newPassword);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeOwnPassword(long userId, String oldPassword, String newPassword) {
        User user = sqlClient.findById(UserFetcher.$.password(), userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        boolean passwordMatches;
        try {
            passwordMatches = BCrypt.checkpw(oldPassword, user.password());
        } catch (IllegalArgumentException exception) {
            passwordMatches = false;
        }
        if (!passwordMatches) {
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
        }
        savePasswordHash(userId, newPassword);
    }

    private void savePasswordHash(long userId, String newPassword) {
        User passwordUpdate = UserDraft.$.produce(draft -> draft
                .setId(userId)
                .setPassword(BCrypt.hashpw(newPassword)));
        sqlClient.saveCommand(passwordUpdate)
                .setMode(SaveMode.UPDATE_ONLY)
                .execute();
    }

    /**
     * 根据用户ID查询用户信息
     *
     * @param id 用户ID
     * @return 返回匹配的用户对象，如果未找到则返回null
     */
    public UserDetailView getUserViewById(Long id) {
        return sqlClient.findById(UserDetailView.class, id);
    }

    /**
     * 分页查询用户信息
     *
     * @param user      查询条件
     * @param pageQuery 分页参数
     * @return 返回分页后的用户列表
     */
    public Page<UserView> page(UserSpecification user, PageQuery pageQuery) {
        UserTable userTable = UserTable.$;
        return sqlClient.createQuery(userTable)
                .where(user)
                .orderBy(userTable.id().desc())
                .select(userTable.fetch(UserView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }


    public List<UserExportView> selectExportList(UserSpecification user) {
        UserTable userTable = UserTable.$;
        return sqlClient.createQuery(userTable)
                .where(user)
                .orderBy(userTable.id().desc())
                .select(userTable.fetch(UserExportView.class))
                .execute();
    }

    public UserView getByOpenId(String openid) {
        UserTable userTable = UserTable.$;
        return sqlClient.createQuery(userTable)
                .where(userTable.openid().eq(openid))
                .select(userTable.fetch(UserView.class))
                .fetchOneOrNull();
    }

    public UserView findById(Long userId) {
        return sqlClient.findById(UserView.class, userId);
    }
}
