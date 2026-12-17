package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesDispatchTaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/dispatch")
public class MesDispatchTaskController {

    private final MesDispatchTaskService mesDispatchTaskService;

    @SaCheckPermission("mes:dispatch:list")
    @GetMapping("/page")
    public Result<Page<MesDispatchTaskPageView>> page(MesDispatchTaskSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesDispatchTaskService.selectMesDispatchTaskPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:dispatch:list")
    @GetMapping("/list")
    public Result<List<MesDispatchTaskPageView>> list(MesDispatchTaskSpecification spec) {
        return Result.ok(mesDispatchTaskService.selectMesDispatchTaskList(spec));
    }

    @SaCheckPermission("mes:dispatch:list")
    @GetMapping("/gantt")
    public Result<Map<String, Object>> gantt(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long workshopId
    ) {
        return Result.ok(mesDispatchTaskService.getGanttSchedule(status, workshopId));
    }

    @SaCheckPermission("mes:dispatch:list")
    @GetMapping("/{id}")
    public Result<MesDispatchTaskDetailView> getInfo(@PathVariable Long id) {
        return Result.ok(mesDispatchTaskService.selectMesDispatchTaskById(id));
    }

    @SaCheckPermission("mes:dispatch:add")
    @Log(title = "工单自动排产", businessType = BusinessType.INSERT)
    @PostMapping("/autoSchedule/{workOrderId}")
    public Result<List<Long>> autoSchedule(
            @PathVariable Long workOrderId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) String shiftName
    ) {
        return Result.ok(mesDispatchTaskService.autoScheduleWorkOrder(workOrderId, startTime, shiftName));
    }

    @SaCheckPermission("mes:dispatch:add")
    @Log(title = "派工任务", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody MesDispatchTaskSaveInput input) {
        return Result.ok(mesDispatchTaskService.insertMesDispatchTask(input));
    }

    @SaCheckPermission("mes:dispatch:edit")
    @Log(title = "派工任务", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@Valid @RequestBody MesDispatchTaskUpdateInput input) {
        return mesDispatchTaskService.updateMesDispatchTask(input) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:dispatch:edit")
    @Log(title = "派工开工", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/start")
    public Result<Void> start(@PathVariable Long id) {
        return mesDispatchTaskService.startTask(id) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:dispatch:edit")
    @Log(title = "派工暂停", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/pause")
    public Result<Void> pause(@PathVariable Long id) {
        return mesDispatchTaskService.pauseTask(id) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:dispatch:edit")
    @Log(title = "派工完工", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id) {
        return mesDispatchTaskService.completeTask(id) ? Result.ok() : Result.fail();
    }

    @SaCheckPermission("mes:dispatch:remove")
    @Log(title = "派工任务", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesDispatchTaskService.deleteMesDispatchTaskByIds(ids) ? Result.ok() : Result.fail();
    }
}
