package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.grandy.framework.domain.Result;
import com.grandy.web.domain.Role;
import com.grandy.web.domain.dto.RoleInput;
import com.grandy.web.domain.dto.RoleSpecification;
import com.grandy.web.domain.dto.RoleView;
import com.grandy.web.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@SaCheckRole("admin")
@RequiredArgsConstructor
@RestController
@RequestMapping("/role")
public class RoleController {

    private final RoleService roleService;

    @GetMapping("/list")
    public Result<List<RoleView>> list(RoleSpecification specification) {
        return Result.ok(roleService.list(specification));
    }

    @GetMapping(value = "/{roleId}")
    public Result<Role> getInfo(@PathVariable Long roleId) {
        return Result.ok(roleService.findById(roleId));
    }

    @PostMapping
    public Result<Void> add(@RequestBody RoleInput role) {
        roleService.save(role);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> edit(@RequestBody RoleInput role) {
        roleService.save(role);
        return Result.ok();
    }

    @DeleteMapping("/{roleIds}")
    public Result<Void> remove(@PathVariable List<Long> roleIds) {
        roleService.delete(roleIds);
        return Result.ok();
    }

}
