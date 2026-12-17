package com.grandy.web.service;

import java.util.Arrays;
import java.util.List;

import com.grandy.web.domain.PageQuery;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.babyfish.jimmer.sql.JSqlClient;
import org.springframework.stereotype.Service;
import org.babyfish.jimmer.Page;
import org.springframework.transaction.annotation.Transactional;
import com.grandy.web.domain.MesBomItem;
import com.grandy.web.domain.MesBomItemTable;
import com.grandy.web.domain.dto.MesBomItemPageView;
import com.grandy.web.domain.dto.MesBomItemDetailView;
import com.grandy.web.domain.dto.MesBomItemSpecification;
import com.grandy.web.domain.dto.MesBomItemSaveInput;
import com.grandy.web.domain.dto.MesBomItemUpdateInput;

/**
 * 物料清单明细表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:52:28
 */
@Service
@RequiredArgsConstructor
public class MesBomItemService {

    private final JSqlClient sqlClient;

    /**
     * 查询物料清单明细表
     *
     * @param id 物料清单明细表主键
     * @return 物料清单明细表
     */
    public MesBomItemDetailView selectMesBomItemById(Long id) {
        return sqlClient.findById(MesBomItemDetailView.class,id);
    }

    /**
     * 查询物料清单明细表列表
     *
     * @param mesBomItem 物料清单明细表
     * @return 物料清单明细表
     */
    public Page<MesBomItemPageView> selectMesBomItemPage(MesBomItemSpecification mesBomItem, PageQuery pageQuery) {
        MesBomItemTable table = MesBomItemTable.$;
        return sqlClient.createQuery(table)
                .where(mesBomItem)
                .orderBy(table.id().desc())
                .select(table.fetch(MesBomItemPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 查询物料清单明细表列表
     *
     * @param mesBomItem 物料清单明细表
     * @return 物料清单明细表
     */
    public List<MesBomItemPageView> selectMesBomItemList(MesBomItemSpecification mesBomItem) {
        MesBomItemTable table = MesBomItemTable.$;
        return sqlClient.createQuery(table)
                .where(mesBomItem)
                .orderBy(table.id().desc())
                .select(table.fetch(MesBomItemPageView.class))
                .execute();
    }


    /**
     * 新增物料清单明细表
     *
     * @param mesBomItem 物料清单明细表
     * @return 结果
     */
    public Long insertMesBomItem(MesBomItemSaveInput mesBomItem) {
        MesBomItem entity = sqlClient.saveCommand(mesBomItem.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改物料清单明细表
     *
     * @param mesBomItem 物料清单明细表
     * @return 结果
     */
    public Boolean updateMesBomItem(MesBomItemUpdateInput mesBomItem) {
        return sqlClient.saveCommand(mesBomItem.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除物料清单明细表
     *
     * @param ids 需要删除的物料清单明细表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesBomItemByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesBomItem. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除物料清单明细表信息
     *
     * @param id 物料清单明细表主键
     * @return 结果
     */
    public Boolean deleteMesBomItemById(Long id) {
        return sqlClient.deleteById(MesBomItem. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
