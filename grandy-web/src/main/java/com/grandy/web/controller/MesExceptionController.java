package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesExceptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/exception")
public class MesExceptionController {

    private final MesExceptionService mesExceptionService;

    @SaCheckPermission("mes:exception:list")
    @GetMapping("/page")
    public Result<Page<MesExceptionPageView>> page(MesExceptionSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesExceptionService.selectMesExceptionPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:exception:list")
    @GetMapping("/{id}")
    public Result<MesExceptionDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesExceptionService.selectMesExceptionById(id));
    }

    @SaCheckPermission("mes:exception:add")
    @Log(title = "生产异常", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesExceptionSaveInput input) {
        return Result.ok(mesExceptionService.insertMesException(input));
    }

    @SaCheckPermission("mes:exception:handle")
    @Log(title = "处理生产异常", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/handle")
    public Result<Void> handle(@PathVariable Long id, @RequestBody(required = false) MesExceptionHandleInput input) {
        mesExceptionService.handleException(id, input);
        return Result.ok();
    }

    @SaCheckPermission("mes:exception:close")
    @Log(title = "关闭生产异常", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id, @RequestBody(required = false) MesExceptionHandleInput input) {
        mesExceptionService.closeException(id, input);
        return Result.ok();
    }

    @SaCheckPermission("mes:exception:handle")
    @Log(title = "生产异常", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesExceptionUpdateInput input) {
        return mesExceptionService.updateMesException(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:exception:close")
    @Log(title = "生产异常", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesExceptionService.deleteMesExceptionByIds(ids) ? Result.ok() : Result.fail();
    }
}
