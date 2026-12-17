package com.grandy.web.controller;


import com.grandy.framework.domain.Result;
import com.grandy.web.domain.PageQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.dto.MesRouteStepPageView;
import com.grandy.web.domain.dto.MesRouteStepDetailView;
import com.grandy.web.domain.dto.MesRouteStepSpecification;
import com.grandy.web.domain.dto.MesRouteStepSaveInput;
import com.grandy.web.domain.dto.MesRouteStepUpdateInput;
import com.grandy.web.service.MesRouteStepService;
import org.babyfish.jimmer.Page;


/**
 * 工艺路线工序步骤表Controller
 *
 * @author grandy
 * @since 2026-12-17 11:53:48
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/mesRouteStep")
public class MesRouteStepController {
    private final MesRouteStepService mesRouteStepService;

    /**
     * 查询工艺路线工序步骤表列表
     */
    @GetMapping("/page")
    public Result<Page<MesRouteStepPageView>> page(MesRouteStepSpecification mesRouteStep, PageQuery pageQuery) {
        Page<MesRouteStepPageView> page = mesRouteStepService.selectMesRouteStepPage(mesRouteStep, pageQuery);
        return Result.ok(page);
    }



    /**
     * 获取工艺路线工序步骤表详细信息
     */
    @GetMapping(value = "/{id}")
    public Result<MesRouteStepDetailView> getInfo(@PathVariable("id") Long id) {
        return Result.ok(mesRouteStepService.selectMesRouteStepById(id));
    }

    /**
     * 新增工艺路线工序步骤表
     */
    @Log(title = "工艺路线工序步骤表", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@RequestBody MesRouteStepSaveInput mesRouteStep) {
        return Result.ok(mesRouteStepService.insertMesRouteStep(mesRouteStep)) ;
    }

    /**
     * 修改工艺路线工序步骤表
     */
    @Log(title = "工艺路线工序步骤表", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@RequestBody MesRouteStepUpdateInput mesRouteStep) {
        return mesRouteStepService.updateMesRouteStep(mesRouteStep) ? Result.ok() : Result.fail();
    }

    /**
     * 删除工艺路线工序步骤表
     */
    @Log(title = "工艺路线工序步骤表", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesRouteStepService.deleteMesRouteStepByIds(ids) ? Result.ok() : Result.fail();
    }
}
