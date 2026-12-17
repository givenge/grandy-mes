package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesWorkshopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/workshop")
public class MesWorkshopController {

    private final MesWorkshopService mesWorkshopService;

    @SaCheckPermission("mes:workshop:list")
    @GetMapping("/page")
    public Result<Page<MesWorkshopPageView>> page(MesWorkshopSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesWorkshopService.selectMesWorkshopPage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesWorkshopPageView>> list(MesWorkshopSpecification spec) {
        return Result.ok(mesWorkshopService.selectMesWorkshopList(spec));
    }

    @SaCheckPermission("mes:workshop:list")
    @GetMapping("/{id}")
    public Result<MesWorkshopDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesWorkshopService.selectMesWorkshopById(id));
    }

    @SaCheckPermission("mes:workshop:add")
    @Log(title = "生产车间", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesWorkshopSaveInput input) {
        return Result.ok(mesWorkshopService.insertMesWorkshop(input));
    }

    @SaCheckPermission("mes:workshop:edit")
    @Log(title = "生产车间", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesWorkshopUpdateInput input) {
        return mesWorkshopService.updateMesWorkshop(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:workshop:remove")
    @Log(title = "生产车间", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesWorkshopService.deleteMesWorkshopByIds(ids) ? Result.ok() : Result.fail();
    }
}
