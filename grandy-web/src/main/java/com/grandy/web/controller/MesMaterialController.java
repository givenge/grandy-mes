package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.annotation.RateLimit;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesExcelService;
import com.grandy.web.service.MesMaterialService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/material")
public class MesMaterialController {

    private final MesMaterialService mesMaterialService;
    private final MesExcelService mesExcelService;

    @SaCheckPermission("mes:material:list")
    @GetMapping("/page")
    public Result<Page<MesMaterialPageView>> page(MesMaterialSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesMaterialService.selectMesMaterialPage(spec, pageQuery));
    }

    @GetMapping("/list")
    public Result<List<MesMaterialPageView>> list(MesMaterialSpecification spec) {
        return Result.ok(mesMaterialService.selectMesMaterialList(spec));
    }

    @SaCheckPermission("mes:material:list")
    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("物料导入模板.xlsx", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName);
        mesExcelService.writeMaterialTemplate(response.getOutputStream());
    }

    @SaCheckPermission("mes:material:list")
    @GetMapping("/export")
    public void export(MesMaterialSpecification spec, HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("物料清单.xlsx", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName);
        mesExcelService.exportMaterials(spec, response.getOutputStream());
    }

    @RateLimit(key = "rate:excel:import:", windowSeconds = 60, maxRequests = 10, byUser = true, message = "导入频率过高，请稍后再试")
    @SaCheckPermission("mes:material:add")
    @Log(title = "物料批量导入", businessType = BusinessType.INSERT)
    @PostMapping("/import")
    public Result<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.ok(mesExcelService.importMaterials(file.getInputStream()));
    }

    @SaCheckPermission("mes:material:list")
    @GetMapping("/{id}")
    public Result<MesMaterialDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesMaterialService.selectMesMaterialById(id));
    }

    @SaCheckPermission("mes:material:add")
    @Log(title = "物料主数据", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesMaterialSaveInput input) {
        return Result.ok(mesMaterialService.insertMesMaterial(input));
    }

    @SaCheckPermission("mes:material:edit")
    @Log(title = "物料主数据", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesMaterialUpdateInput input) {
        return mesMaterialService.updateMesMaterial(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:material:remove")
    @Log(title = "物料主数据", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesMaterialService.deleteMesMaterialByIds(ids) ? Result.ok() : Result.fail();
    }
}
