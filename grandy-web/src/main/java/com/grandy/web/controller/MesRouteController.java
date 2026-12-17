package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesRouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/route")
public class MesRouteController {

    private final MesRouteService mesRouteService;

    @SaCheckPermission("mes:route:list")
    @GetMapping("/page")
    public Result<Page<MesRoutePageView>> page(MesRouteSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesRouteService.selectMesRoutePage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesRoutePageView>> list(MesRouteSpecification spec) {
        return Result.ok(mesRouteService.selectMesRouteList(spec));
    }

    @SaCheckPermission("mes:route:list")
    @GetMapping("/{id}")
    public Result<MesRouteDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesRouteService.selectMesRouteById(id));
    }

    @SaCheckPermission("mes:route:add")
    @Log(title = "工艺路线", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesRouteSaveInput input) {
        return Result.ok(mesRouteService.insertMesRoute(input));
    }

    @SaCheckPermission("mes:route:edit")
    @Log(title = "工艺路线", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesRouteUpdateInput input) {
        return mesRouteService.updateMesRoute(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:route:remove")
    @Log(title = "工艺路线", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesRouteService.deleteMesRouteByIds(ids) ? Result.ok() : Result.fail();
    }
}
