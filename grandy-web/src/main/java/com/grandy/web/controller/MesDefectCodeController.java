package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesDefectCodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/defectCode")
public class MesDefectCodeController {

    private final MesDefectCodeService mesDefectCodeService;

    @SaCheckPermission("mes:defect:list")
    @GetMapping("/page")
    public Result<Page<MesDefectCodePageView>> page(MesDefectCodeSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesDefectCodeService.selectMesDefectCodePage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesDefectCodePageView>> list(MesDefectCodeSpecification spec) {
        return Result.ok(mesDefectCodeService.selectMesDefectCodeList(spec));
    }

    @GetMapping("/pareto")
    public Result<Map<String, Object>> pareto(@RequestParam(defaultValue = "10") int topN) {
        return Result.ok(mesDefectCodeService.getDefectPareto(topN));
    }

    @SaCheckPermission("mes:defect:list")
    @GetMapping("/{id}")
    public Result<MesDefectCodeDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesDefectCodeService.selectMesDefectCodeById(id));
    }

    @SaCheckPermission("mes:defect:list")
    @Log(title = "标准缺陷代码", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesDefectCodeSaveInput input) {
        return Result.ok(mesDefectCodeService.insertMesDefectCode(input));
    }

    @SaCheckPermission("mes:defect:list")
    @Log(title = "标准缺陷代码", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesDefectCodeUpdateInput input) {
        return mesDefectCodeService.updateMesDefectCode(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:defect:list")
    @Log(title = "标准缺陷代码", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesDefectCodeService.deleteMesDefectCodeByIds(ids) ? Result.ok() : Result.fail();
    }
}
