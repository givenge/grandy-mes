package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesInspectTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/inspectTemplate")
public class MesInspectTemplateController {

    private final MesInspectTemplateService templateService;

    @SaCheckPermission("mes:inspectTemplate:list")
    @GetMapping("/page")
    public Result<Page<MesInspectTemplatePageView>> page(MesInspectTemplateSpecification spec, PageQuery pageQuery) {
        return Result.ok(templateService.selectPage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesInspectTemplatePageView>> list(MesInspectTemplateSpecification spec) {
        return Result.ok(templateService.selectList(spec));
    }

    @GetMapping("/match")
    public Result<MesInspectTemplateDetailView> match(
            @RequestParam(required = false) Long materialId,
            @RequestParam(required = false) String inspectType
    ) {
        return Result.ok(templateService.matchTemplate(materialId, inspectType));
    }

    @SaCheckPermission("mes:inspectTemplate:list")
    @GetMapping("/{id}")
    public Result<MesInspectTemplateDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(templateService.selectById(id));
    }

    @SaCheckPermission("mes:inspectTemplate:add")
    @Log(title = "检验方案模板", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesInspectTemplateSaveInput input) {
        return Result.ok(templateService.insert(input));
    }

    @SaCheckPermission("mes:inspectTemplate:edit")
    @Log(title = "检验方案模板", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesInspectTemplateUpdateInput input) {
        return templateService.update(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:inspectTemplate:remove")
    @Log(title = "检验方案模板", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return templateService.deleteByIds(ids) ? Result.ok() : Result.fail();
    }
}
