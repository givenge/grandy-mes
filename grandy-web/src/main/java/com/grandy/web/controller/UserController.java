package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.excel.EasyExcel;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.annotation.RateLimit;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.User;
import com.grandy.web.domain.UserDraft;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MenuService;
import com.grandy.web.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;


@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/user")
public class UserController {

    private final UserService userService;
    private final MenuService menuService;


    /**
     * 添加用户
     *
     * @param user 添加的用户信息
     * @return 添加结果
     */
    @Log(title = "用户", businessType = BusinessType.INSERT)
    @SaCheckRole("admin")
    @PostMapping
    public Result<Void> addUser(@Valid @RequestBody UserInput user) {
        if (userService.checkUserNameExists(user.getUserName())) {
            throw new BusinessException(ResultCode.USER_EXISTS);
        }
        if (userService.checkPhoneExists(user.getPhone())) {
            throw new BusinessException(ResultCode.PHONE_EXISTS);
        }
        userService.add(user);
        return Result.ok();
    }

    /**
     * 修改用户
     *
     * @param user 修改的用户信息
     * @return 修改结果
     */
    @Log(title = "用户", businessType = BusinessType.UPDATE)
    @SaCheckRole("admin")
    @PutMapping
    public Result<Void> updateUser(@Valid @RequestBody UserUpdateInput user) {
        userService.update(user);
        // 角色变更后使旧会话失效，避免权限继续沿用旧的 Session 快照。
        StpUtil.kickout(user.getId());
        return Result.ok();
    }

    /**
     * 重置用户密码
     */
    @Log(title = "用户密码", businessType = BusinessType.UPDATE)
    @SaCheckRole("admin")
    @PutMapping("/{userId}/password")
    public Result<Void> updatePassword(
            @PathVariable Long userId,
            @Valid @RequestBody UserPasswordInput input
    ) {
        userService.updatePassword(userId, input.getPassword());
        StpUtil.kickout(userId);
        return Result.ok();
    }

    /**
     * 修改当前用户密码
     */
    @Log(title = "修改密码", businessType = BusinessType.UPDATE)
    @PutMapping("/password")
    public Result<Void> changeOwnPassword(@Valid @RequestBody ChangeOwnPasswordInput input) {
        userService.changeOwnPassword(
                StpUtil.getLoginIdAsLong(),
                input.getOldPassword(),
                input.getNewPassword()
        );
        return Result.ok();
    }

    /**
     * 登录方法
     * 用于处理用户登录请求，验证用户名和密码，并生成登录令牌
     *
     * @param userInput 登录信息
     * @return 登录结果
     */
    @RateLimit(key = "rate:auth:login:", windowSeconds = 60, maxRequests = 20, message = "登录尝试过于频繁，请1分钟后再试")
    @Log(title = "用户登录")
    @SaIgnore
    @PostMapping("/login")
    public Result<Void> login(@Valid @RequestBody UserLoginInput userInput) {
        userService.login(userInput);
        return Result.ok();
    }


    /**
     * 微信手机号登陆
     *
     * @param userInput 登录信息
     * @return 登录结果
     */
    @Log(title = "微信手机号登录")
    @SaIgnore
    @PostMapping("/wxLogin")
    public Result<Void> wxLogin(@Valid @RequestBody WxLoginInput userInput) {
        userService.wxLogin(userInput);
        return Result.ok();
    }

    /**
     * 登出
     *
     * @return 登出结果
     */
    @Log(title = "用户登出")
    @GetMapping("/logout")
    public Result<Void> logout() {
        StpUtil.logout();
        return Result.ok();
    }

    /**
     * 获取当前登录用户信息
     *
     * @return 当前登录用户信息
     */
    @GetMapping("/info")
    public Result<UserDetailView> info() {
        return Result.ok(userService.getUserViewById(StpUtil.getLoginIdAsLong()));
    }

    /**
     * 获取当前用户可访问的菜单树。
     */
    @GetMapping("/menus")
    public Result<List<MenuTreeView>> menus() {
        return Result.ok(menuService.selectMenuTreeByUserId(StpUtil.getLoginIdAsLong()));
    }


    /**
     * 分页查询用户
     *
     * @param user      查询条件
     * @param pageQuery 分页参数
     * @return 用户列表
     */
    @SaCheckRole("admin")
    @GetMapping("/page")
    public Result<Page<UserView>> page(UserSpecification user, PageQuery pageQuery) {
        return Result.ok(userService.page(user, pageQuery));
    }

    @SaCheckRole("admin")
    @GetMapping(value = "/{userId}")
    public Result<UserView> getInfo(@PathVariable Long userId) {
        return Result.ok(userService.findById(userId));
    }

    /**
     * 导出用户
     *
     * @param user     查询条件
     * @param response 响应对象
     */
    @SaCheckRole("admin")
    @Log(title = "用户", businessType = BusinessType.EXPORT)
    @GetMapping("/export")
    public void export(UserSpecification user, HttpServletResponse response) throws IOException {
        List<UserExportView> list = userService.selectExportList(user);
        response.setContentType("application/vnd.ms-excel");
        response.setCharacterEncoding("utf-8");
        String fileName = java.net.URLEncoder.encode("用户信息.xlsx", StandardCharsets.UTF_8);
        response.setHeader("Content-disposition", "attachment; filename*=UTF-8''" + fileName);
        EasyExcel.write(response.getOutputStream(), UserExportView.class).sheet("用户信息").doWrite(list);
    }


    /**
     * 获取当前登录用户列表
     *
     * @return 当前登录用户列表
     */
    @SaCheckRole("admin")
    @GetMapping("/onlineUsers")
    public Result<List<User>> onlineUsers(Long userId) {
        String keyword = userId == null ? null : userId.toString();
        List<String> list = StpUtil.searchSessionId(keyword, 0, -1, false);
        List<User> userList = new ArrayList<>();
        list.forEach(sessionId -> {
            String[] split = sessionId.split(":");
            String id = split[split.length - 1];
            User user = UserDraft.$.produce(draft -> draft.setId(Integer.parseInt(id))
                    .setUserName(StpUtil.getSessionByLoginId(id).get("userName").toString())
            );
            userList.add(user);
        });
        return Result.ok(userList);
    }


    /**
     * 踢出用户
     *
     * @param id 用户ID
     * @return 踢出结果
     */
    @SaCheckRole("admin")
    @GetMapping("/kickOut/{id}")
    public Result<Void> kickOut(@PathVariable Long id) {
        StpUtil.kickout(id);
        return Result.ok();
    }
}
