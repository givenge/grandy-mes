package com.grandy.web.controller;


import cn.dev33.satoken.annotation.SaCheckRole;
import com.grandy.framework.domain.Result;
import com.grandy.framework.domain.dto.OperLogDetailView;
import com.grandy.framework.domain.dto.OperLogPageView;
import com.grandy.framework.domain.dto.OperLogSpecification;
import com.grandy.web.domain.PageQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.grandy.web.service.OperLogService;
import org.babyfish.jimmer.Page;


/**
 * 操作日志记录Controller
 *
 * @author grandy
 * @since 2025-11-24 14:55:29
 */
@SaCheckRole("admin")
@RestController
@RequiredArgsConstructor
@RequestMapping("/operLog")
public class OperLogController {
    private final OperLogService operLogService;

    /**
     * 查询操作日志记录列表
     */
    @GetMapping("/page")
    public Result<Page<OperLogPageView>> page(OperLogSpecification operLog, PageQuery pageQuery) {
        Page<OperLogPageView> page = operLogService.selectOperLogPage(operLog, pageQuery);
        return Result.ok(page);
    }

    /**
     * 获取操作日志记录详细信息
     */
    @GetMapping(value = "/{operId}")
    public Result<OperLogDetailView> getInfo(@PathVariable("operId") Long operId) {
        return Result.ok(operLogService.selectOperLogByOperId(operId));
    }


}
