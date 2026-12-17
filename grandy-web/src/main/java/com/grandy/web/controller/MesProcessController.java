package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesProcessService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/process")
public class MesProcessController {

    private final MesProcessService mesProcessService;

    @SaCheckPermission("mes:route:list")
    @GetMapping("/page")
    public Result<Page<MesProcessPageView>> page(MesProcessSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesProcessService.selectMesProcessPage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesProcessPageView>> list(MesProcessSpecification spec) {
        return Result.ok(mesProcessService.selectMesProcessList(spec));
    }

    @SaCheckPermission("mes:route:list")
    @GetMapping("/{id}")
    public Result<MesProcessDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesProcessService.selectMesProcessById(id));
    }

    @SaCheckPermission("mes:route:add")
    @Log(title = "标准工序", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesProcessSaveInput input) {
        return Result.ok(mesProcessService.insertMesProcess(input));
    }

    @SaCheckPermission("mes:route:edit")
    @Log(title = "标准工序", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesProcessUpdateInput input) {
        return mesProcessService.updateMesProcess(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:route:remove")
    @Log(title = "标准工序", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesProcessService.deleteMesProcessByIds(ids) ? Result.ok() : Result.fail();
    }
}
