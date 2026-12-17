package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesWorkstationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/workstation")
public class MesWorkstationController {

    private final MesWorkstationService mesWorkstationService;

    @SaCheckPermission("mes:workshop:list")
    @GetMapping("/page")
    public Result<Page<MesWorkstationPageView>> page(MesWorkstationSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesWorkstationService.selectMesWorkstationPage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesWorkstationPageView>> list(MesWorkstationSpecification spec) {
        return Result.ok(mesWorkstationService.selectMesWorkstationList(spec));
    }

    @SaCheckPermission("mes:workshop:list")
    @GetMapping("/{id}")
    public Result<MesWorkstationDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesWorkstationService.selectMesWorkstationById(id));
    }

    @SaCheckPermission("mes:workshop:add")
    @Log(title = "产线工位", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesWorkstationSaveInput input) {
        return Result.ok(mesWorkstationService.insertMesWorkstation(input));
    }

    @SaCheckPermission("mes:workshop:edit")
    @Log(title = "产线工位", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesWorkstationUpdateInput input) {
        return mesWorkstationService.updateMesWorkstation(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:workshop:remove")
    @Log(title = "产线工位", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesWorkstationService.deleteMesWorkstationByIds(ids) ? Result.ok() : Result.fail();
    }
}
