package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesReworkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/rework")
public class MesReworkOrderController {

    private final MesReworkOrderService reworkService;

    @SaCheckPermission("mes:rework:list")
    @GetMapping("/page")
    public Result<Page<MesReworkOrderPageView>> page(MesReworkOrderSpecification spec, PageQuery pageQuery) {
        return Result.ok(reworkService.selectPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:rework:list")
    @GetMapping("/list")
    public Result<List<MesReworkOrderPageView>> list(MesReworkOrderSpecification spec) {
        return Result.ok(reworkService.selectList(spec));
    }

    @SaCheckPermission("mes:rework:list")
    @GetMapping("/{id}")
    public Result<MesReworkOrderDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(reworkService.selectById(id));
    }

    @SaCheckPermission("mes:rework:add")
    @Log(title = "由质检单发起返工", businessType = BusinessType.INSERT)
    @PostMapping("/fromQuality/{qualityRecordId}")
    public Result<Long> createFromQuality(@PathVariable Long qualityRecordId) {
        return Result.ok(reworkService.createFromQualityRecord(qualityRecordId));
    }

    @SaCheckPermission("mes:rework:add")
    @Log(title = "返工与CAPA单", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesReworkOrderSaveInput input) {
        return Result.ok(reworkService.insert(input));
    }

    @SaCheckPermission("mes:rework:edit")
    @Log(title = "返工与CAPA单", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesReworkOrderUpdateInput input) {
        return reworkService.update(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:rework:edit")
    @Log(title = "返工开工", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/start")
    public Result<Void> start(@PathVariable Long id) {
        return reworkService.startRework(id) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:rework:edit")
    @Log(title = "返工与CAPA闭环", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id, @RequestBody(required = false) MesReworkOrderCloseInput input) {
        return reworkService.closeRework(id, input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:rework:remove")
    @Log(title = "返工与CAPA单", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return reworkService.deleteByIds(ids) ? Result.ok() : Result.fail();
    }
}
