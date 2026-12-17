package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesTraceRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/trace")
public class MesTraceRecordController {

    private final MesTraceRecordService mesTraceRecordService;

    @SaCheckPermission("mes:trace:list")
    @GetMapping("/page")
    public Result<Page<MesTraceRecordPageView>> page(MesTraceRecordSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesTraceRecordService.selectMesTraceRecordPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:trace:list")
    @GetMapping("/search")
    public Result<Map<String, Object>> search(
            @RequestParam(defaultValue = "BACKWARD") String direction,
            @RequestParam String keyword
    ) {
        return Result.ok(mesTraceRecordService.trace(direction, keyword));
    }

    @SaCheckPermission("mes:trace:list")
    @Log(title = "生产追溯记录", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesTraceRecordSaveInput input) {
        return Result.ok(mesTraceRecordService.insertMesTraceRecord(input));
    }

    @SaCheckPermission("mes:trace:list")
    @Log(title = "生产追溯记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesTraceRecordUpdateInput input) {
        return mesTraceRecordService.updateMesTraceRecord(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:trace:list")
    @Log(title = "生产追溯记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesTraceRecordService.deleteMesTraceRecordByIds(ids) ? Result.ok() : Result.fail();
    }
}
