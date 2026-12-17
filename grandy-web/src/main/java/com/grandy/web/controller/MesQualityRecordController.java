package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesQualityRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/quality")
public class MesQualityRecordController {

    private final MesQualityRecordService mesQualityRecordService;

    @SaCheckPermission("mes:quality:list")
    @GetMapping("/page")
    public Result<Page<MesQualityRecordPageView>> page(MesQualityRecordSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesQualityRecordService.selectMesQualityRecordPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:quality:list")
    @GetMapping("/{id}")
    public Result<MesQualityRecordDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesQualityRecordService.selectMesQualityRecordById(id));
    }

    @SaCheckPermission("mes:quality:add")
    @Log(title = "质检记录", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesQualityRecordSaveInput input) {
        return Result.ok(mesQualityRecordService.insertMesQualityRecord(input));
    }

    @SaCheckPermission("mes:quality:edit")
    @Log(title = "质检记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesQualityRecordUpdateInput input) {
        return mesQualityRecordService.updateMesQualityRecord(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:quality:edit")
    @Log(title = "质检记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesQualityRecordService.deleteMesQualityRecordByIds(ids) ? Result.ok() : Result.fail();
    }
}
