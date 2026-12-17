package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesBomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/bom")
public class MesBomController {

    private final MesBomService mesBomService;

    @SaCheckPermission("mes:bom:list")
    @GetMapping("/page")
    public Result<Page<MesBomPageView>> page(MesBomSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesBomService.selectMesBomPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:bom:list")
    @GetMapping("/{id}")
    public Result<MesBomDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesBomService.selectMesBomById(id));
    }

    @SaCheckPermission("mes:bom:add")
    @Log(title = "BOM清单", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesBomSaveInput input) {
        return Result.ok(mesBomService.insertMesBom(input));
    }

    @SaCheckPermission("mes:bom:edit")
    @Log(title = "BOM清单", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesBomUpdateInput input) {
        return mesBomService.updateMesBom(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:bom:remove")
    @Log(title = "BOM清单", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesBomService.deleteMesBomByIds(ids) ? Result.ok() : Result.fail();
    }
}
