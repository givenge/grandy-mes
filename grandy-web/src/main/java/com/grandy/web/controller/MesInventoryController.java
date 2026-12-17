package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesInventoryService;
import com.grandy.web.service.MesInventoryTxnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/inventory")
public class MesInventoryController {

    private final MesInventoryService mesInventoryService;
    private final MesInventoryTxnService mesInventoryTxnService;

    @SaCheckPermission("mes:inventory:list")
    @GetMapping("/page")
    public Result<Page<MesInventoryPageView>> page(MesInventorySpecification spec, PageQuery pageQuery) {
        return Result.ok(mesInventoryService.selectMesInventoryPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:inventory:list")
    @GetMapping("/txn/page")
    public Result<Page<MesInventoryTxnPageView>> txnPage(MesInventoryTxnSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesInventoryTxnService.selectMesInventoryTxnPage(spec, pageQuery));
    }

    @SaCheckPermission("mes:inventory:txn")
    @Log(title = "线边库存流水", businessType = BusinessType.INSERT)
    @PostMapping("/txn")
    public Result<Long> executeTxn(@Valid @RequestBody MesInventoryTxnSaveInput input) {
        return Result.ok(mesInventoryTxnService.executeInventoryTxn(input));
    }
}
