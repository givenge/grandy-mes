package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesExcelService;
import com.grandy.web.service.MesWorkOrderService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/workOrder")
public class MesWorkOrderController {

    private final MesWorkOrderService mesWorkOrderService;
    private final MesExcelService mesExcelService;

    @SaCheckPermission("mes:workOrder:list")
    @GetMapping("/page")
    public Result<Page<MesWorkOrderPageView>> page(MesWorkOrderSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesWorkOrderService.selectMesWorkOrderPage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesWorkOrderPageView>> list(MesWorkOrderSpecification spec) {
        return Result.ok(mesWorkOrderService.selectMesWorkOrderList(spec));
    }

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        return Result.ok(mesWorkOrderService.getProductionSummary());
    }

    @SaCheckPermission("mes:workOrder:list")
    @GetMapping("/export")
    public void export(MesWorkOrderSpecification spec, HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("生产工单.xlsx", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName);
        mesExcelService.exportWorkOrders(spec, response.getOutputStream());
    }

    @SaCheckPermission("mes:workOrder:list")
    @GetMapping("/{id}")
    public Result<MesWorkOrderDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesWorkOrderService.selectMesWorkOrderById(id));
    }

    @SaCheckPermission("mes:workOrder:list")
    @GetMapping("/{id}/kitting")
    public Result<Map<String, Object>> checkKitting(@PathVariable Long id) {
        return Result.ok(mesWorkOrderService.checkKitting(id));
    }

    @SaCheckPermission("mes:workOrder:list")
    @GetMapping("/{id}/traveler")
    public Result<Map<String, Object>> traveler(@PathVariable Long id) {
        return Result.ok(mesWorkOrderService.getTravelerCard(id));
    }

    @SaCheckPermission("mes:workOrder:list")
    @GetMapping("/{id}/zpl")
    public Result<String> zpl(@PathVariable Long id) {
        return Result.ok(mesWorkOrderService.generateZplLabel(id));
    }

    @SaCheckPermission("mes:workOrder:add")
    @Log(title = "生产工单", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesWorkOrderSaveInput input) {
        return Result.ok(mesWorkOrderService.insertMesWorkOrder(input));
    }

    @SaCheckPermission("mes:workOrder:edit")
    @Log(title = "生产工单", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesWorkOrderUpdateInput input) {
        return mesWorkOrderService.updateMesWorkOrder(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:workOrder:release")
    @Log(title = "工单下达", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/release")
    public Result<Void> release(@PathVariable Long id) {
        mesWorkOrderService.release(id);
        return Result.ok();
    }

    @SaCheckPermission("mes:workOrder:start")
    @Log(title = "工单开工", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/start")
    public Result<Void> start(@PathVariable Long id) {
        mesWorkOrderService.start(id);
        return Result.ok();
    }

    @SaCheckPermission("mes:workOrder:complete")
    @Log(title = "工单完工", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id) {
        mesWorkOrderService.complete(id);
        return Result.ok();
    }

    @SaCheckPermission("mes:workOrder:complete")
    @Log(title = "工单关闭", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        mesWorkOrderService.close(id);
        return Result.ok();
    }

    @SaCheckPermission("mes:workOrder:remove")
    @Log(title = "生产工单", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesWorkOrderService.deleteMesWorkOrderByIds(ids) ? Result.ok() : Result.fail();
    }
}
