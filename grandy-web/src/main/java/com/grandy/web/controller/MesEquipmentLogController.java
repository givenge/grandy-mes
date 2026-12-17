package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesEquipmentLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/equipmentLog")
public class MesEquipmentLogController {

    private final MesEquipmentLogService mesEquipmentLogService;

    @SaCheckPermission("mes:equipment:list")
    @GetMapping("/page")
    public Result<Page<MesEquipmentLogPageView>> page(MesEquipmentLogSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesEquipmentLogService.selectMesEquipmentLogPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:equipment:log")
    @Log(title = "设备点检报修", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesEquipmentLogSaveInput input) {
        return Result.ok(mesEquipmentLogService.insertMesEquipmentLog(input));
    }

    @SaCheckPermission("mes:equipment:log")
    @Log(title = "设备点检报修", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesEquipmentLogUpdateInput input) {
        return mesEquipmentLogService.updateMesEquipmentLog(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:equipment:log")
    @Log(title = "设备点检报修", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesEquipmentLogService.deleteMesEquipmentLogByIds(ids) ? Result.ok() : Result.fail();
    }
}
