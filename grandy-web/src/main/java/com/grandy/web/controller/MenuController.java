package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.grandy.framework.domain.Result;
import com.grandy.web.domain.Menu;
import com.grandy.web.domain.dto.MenuInput;
import com.grandy.web.domain.dto.MenuSpecification;
import com.grandy.web.domain.dto.MenuTreeView;
import com.grandy.web.service.MenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@SaCheckRole("admin")
@RestController
@RequestMapping("/menu")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;


    @GetMapping(value = "/{menuId}")
    public Result<MenuTreeView> getInfo(@PathVariable int menuId) {
        return Result.ok(menuService.findById(menuId));
    }

    @PostMapping
    public Result<Void> add(@RequestBody MenuInput menu) {
        menuService.save(menu);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> edit(@RequestBody MenuInput menu) {
        menuService.save(menu);
        return Result.ok();
    }

    @DeleteMapping("/{menuIds}")
    public Result<Void> remove(@PathVariable List<Integer> menuIds) {
        menuService.delete(menuIds);
        return Result.ok();
    }

    @GetMapping("/treeSelect")
    public Result<List<MenuTreeView>> treeSelect(MenuSpecification specification) {
        return Result.ok(menuService.treeSelect(specification));
    }

}
