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
import com.grandy.web.domain.dto.MesBomItemPageView;
import com.grandy.web.domain.dto.MesBomItemDetailView;
import com.grandy.web.domain.dto.MesBomItemSpecification;
import com.grandy.web.domain.dto.MesBomItemSaveInput;
import com.grandy.web.domain.dto.MesBomItemUpdateInput;
import com.grandy.web.service.MesBomItemService;
import org.babyfish.jimmer.Page;


/**
 * 物料清单明细表Controller
 *
 * @author grandy
 * @since 2026-12-17 11:52:28
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/mesBomItem")
public class MesBomItemController {
    private final MesBomItemService mesBomItemService;

    /**
     * 查询物料清单明细表列表
     */
    @GetMapping("/page")
    public Result<Page<MesBomItemPageView>> page(MesBomItemSpecification mesBomItem, PageQuery pageQuery) {
        Page<MesBomItemPageView> page = mesBomItemService.selectMesBomItemPage(mesBomItem, pageQuery);
        return Result.ok(page);
    }



    /**
     * 获取物料清单明细表详细信息
     */
    @GetMapping(value = "/{id}")
    public Result<MesBomItemDetailView> getInfo(@PathVariable("id") Long id) {
        return Result.ok(mesBomItemService.selectMesBomItemById(id));
    }

    /**
     * 新增物料清单明细表
     */
    @Log(title = "物料清单明细表", businessType = BusinessType.INSERT)
    @PostMapping
    public Result<Long> add(@RequestBody MesBomItemSaveInput mesBomItem) {
        return Result.ok(mesBomItemService.insertMesBomItem(mesBomItem)) ;
    }

    /**
     * 修改物料清单明细表
     */
    @Log(title = "物料清单明细表", businessType = BusinessType.UPDATE)
    @PutMapping
    public Result<Void> edit(@RequestBody MesBomItemUpdateInput mesBomItem) {
        return mesBomItemService.updateMesBomItem(mesBomItem) ? Result.ok() : Result.fail();
    }

    /**
     * 删除物料清单明细表
     */
    @Log(title = "物料清单明细表", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return mesBomItemService.deleteMesBomItemByIds(ids) ? Result.ok() : Result.fail();
    }
}
