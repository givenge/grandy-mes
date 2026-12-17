package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesWorkReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/workReport")
public class MesWorkReportController {

    private final MesWorkReportService mesWorkReportService;

    @SaCheckPermission("mes:workReport:list")
    @GetMapping("/page")
    public Result<Page<MesWorkReportPageView>> page(MesWorkReportSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesWorkReportService.selectMesWorkReportPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:workReport:list")
    @GetMapping("/checkPokaYoke")
    public Result<Map<String, Object>> checkPokaYoke(
            @RequestParam(required = false) Long workOrderId,
            @RequestParam(required = false) Long processId
    ) {
        return Result.ok(mesWorkReportService.checkPokaYoke(workOrderId, processId));
    }

    @SaCheckPermission("mes:workReport:list")
    @GetMapping("/{id}")
    public Result<MesWorkReportDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesWorkReportService.selectMesWorkReportById(id));
    }

    @SaCheckPermission("mes:workReport:add")
    @Log(title = "工序报工", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesWorkReportSaveInput input) {
        return Result.ok(mesWorkReportService.insertMesWorkReport(input));
    }

    @SaCheckPermission("mes:workReport:add")
    @Log(title = "工序报工", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesWorkReportUpdateInput input) {
        return mesWorkReportService.updateMesWorkReport(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:workReport:add")
    @Log(title = "工序报工", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesWorkReportService.deleteMesWorkReportByIds(ids) ? Result.ok() : Result.fail();
    }
}
