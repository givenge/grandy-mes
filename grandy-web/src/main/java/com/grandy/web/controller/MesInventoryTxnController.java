package com.grandy.web.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.grandy.framework.domain.Result;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesInventoryTxnService;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/inventoryTxn")
public class MesInventoryTxnController {

    private final MesInventoryTxnService mesInventoryTxnService;

    @SaCheckPermission("mes:inventory:list")
    @GetMapping("/page")
    public Result<Page<MesInventoryTxnPageView>> page(MesInventoryTxnSpecification spec, PageQuery pageQuery) {
        return Result.ok(mesInventoryTxnService.selectMesInventoryTxnPage(spec, pageQuery));
    }
}
