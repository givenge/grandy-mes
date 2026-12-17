package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.mqtt.MesMqttIngestionService;
import com.grandy.web.service.MesEquipmentOeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/oee")
public class MesEquipmentOeeController {

    private final MesEquipmentOeeService oeeService;
    private final MesMqttIngestionService mqttIngestionService;

    @SaCheckPermission("mes:oee:list")
    @GetMapping("/page")
    public Result<Page<MesEquipmentOeePageView>> page(MesEquipmentOeeSpecification spec, PageQuery pageQuery) {
        return Result.ok(oeeService.selectPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:oee:list")
    @GetMapping("/list")
    public Result<List<MesEquipmentOeePageView>> list(MesEquipmentOeeSpecification spec) {
        return Result.ok(oeeService.selectList(spec));
    }

    @SaCheckPermission("mes:oee:list")
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate recordDate
    ) {
        return Result.ok(oeeService.getOeeDashboard(recordDate));
    }

    @SaCheckPermission("mes:oee:list")
    @GetMapping("/mqtt/status")
    public Result<Map<String, Object>> mqttStatus() {
        return Result.ok(mqttIngestionService.getStatus());
    }

    @SaCheckPermission("mes:oee:add")
    @Log(title = "设备遥测上报", businessType = BusinessType.INSERT)
    @PostMapping("/telemetry/simulate")
    public Result<Map<String, Object>> simulateTelemetry(@RequestBody Map<String, Object> body) {
        String equipmentCode = body.get("equipmentCode") != null ? String.valueOf(body.get("equipmentCode")) : "";
        String status = body.get("status") != null ? String.valueOf(body.get("status")) : null;
        int outputDelta = body.get("outputDelta") != null ? ((Number) body.get("outputDelta")).intValue() : 0;
        int goodDelta = body.get("goodDelta") != null ? ((Number) body.get("goodDelta")).intValue() : 0;
        int downtimeDelta = body.get("downtimeDelta") != null ? ((Number) body.get("downtimeDelta")).intValue() : 0;
        String downtimeReason = body.get("downtimeReason") != null ? String.valueOf(body.get("downtimeReason")) : null;
        return Result.ok(oeeService.ingestTelemetry(equipmentCode, status, outputDelta, goodDelta, downtimeDelta, downtimeReason));
    }

    @SaCheckPermission("mes:oee:list")
    @GetMapping("/{id}")
    public Result<MesEquipmentOeeDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(oeeService.selectById(id));
    }

    @SaCheckPermission("mes:oee:add")
    @Log(title = "设备OEE", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesEquipmentOeeSaveInput input) {
        return Result.ok(oeeService.insert(input));
    }

    @SaCheckPermission("mes:oee:edit")
    @Log(title = "设备OEE", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesEquipmentOeeUpdateInput input) {
        return oeeService.update(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:oee:remove")
    @Log(title = "设备OEE", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return oeeService.deleteByIds(ids) ? Result.ok() : Result.fail();
    }
}
