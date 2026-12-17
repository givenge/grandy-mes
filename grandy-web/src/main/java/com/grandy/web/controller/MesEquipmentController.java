package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesEquipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/equipment")
public class MesEquipmentController {

    private final MesEquipmentService mesEquipmentService;

    @SaCheckPermission("mes:equipment:list")
    @GetMapping("/page")
    public Result<Page<MesEquipmentPageView>> page(MesEquipmentSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesEquipmentService.selectMesEquipmentPage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesEquipmentPageView>> list(MesEquipmentSpecification spec) {
        return Result.ok(mesEquipmentService.selectMesEquipmentList(spec));
    }

    @SaCheckPermission("mes:equipment:list")
    @GetMapping("/{id}")
    public Result<MesEquipmentDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesEquipmentService.selectMesEquipmentById(id));
    }

    @SaCheckPermission("mes:equipment:add")
    @Log(title = "设备台账", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesEquipmentSaveInput input) {
        return Result.ok(mesEquipmentService.insertMesEquipment(input));
    }

    @SaCheckPermission("mes:equipment:edit")
    @Log(title = "设备台账", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesEquipmentUpdateInput input) {
        return mesEquipmentService.updateMesEquipment(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:equipment:edit")
    @Log(title = "设备台账", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesEquipmentService.deleteMesEquipmentByIds(ids) ? Result.ok() : Result.fail();
    }
}
