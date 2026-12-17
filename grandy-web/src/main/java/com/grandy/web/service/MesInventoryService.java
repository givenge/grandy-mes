package com.grandy.web.service;

import java.util.Arrays;
import java.util.List;

import com.grandy.web.domain.PageQuery;
import com.grandy.web.security.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.babyfish.jimmer.sql.JSqlClient;
import org.springframework.stereotype.Service;
import org.babyfish.jimmer.Page;
import org.springframework.transaction.annotation.Transactional;
import com.grandy.web.domain.MesInventory;
import com.grandy.web.domain.MesInventoryTable;
import com.grandy.web.domain.dto.MesInventoryPageView;
import com.grandy.web.domain.dto.MesInventoryDetailView;
import com.grandy.web.domain.dto.MesInventorySpecification;
import com.grandy.web.domain.dto.MesInventorySaveInput;
import com.grandy.web.domain.dto.MesInventoryUpdateInput;

/**
 * 线边物料库存表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:53:50
 */
@Service
@RequiredArgsConstructor
public class MesInventoryService {

    private final JSqlClient sqlClient;

    /**
     * 查询线边物料库存表
     *
     * @param id 线边物料库存表主键
     * @return 线边物料库存表
     */
    public MesInventoryDetailView selectMesInventoryById(Long id) {
        return sqlClient.findById(MesInventoryDetailView.class,id);
    }

    /**
     * 查询线边物料库存表列表
     *
     * @param mesInventory 线边物料库存表
     * @return 线边物料库存表
     */
    public Page<MesInventoryPageView> selectMesInventoryPage(MesInventorySpecification mesInventory, PageQuery pageQuery) {
        MesInventoryTable table = MesInventoryTable.$;
        Long scopedWorkshopId = CurrentUserContext.scopedWorkshopId();
        return sqlClient.createQuery(table)
                .where(mesInventory)
                .whereIf(scopedWorkshopId != null, () -> table.workshopId().eq(scopedWorkshopId))
                .orderBy(table.id().desc())
                .select(table.fetch(MesInventoryPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesInventoryPageView> selectMesInventoryList(MesInventorySpecification mesInventory) {
        MesInventoryTable table = MesInventoryTable.$;
        Long scopedWorkshopId = CurrentUserContext.scopedWorkshopId();
        return sqlClient.createQuery(table)
                .where(mesInventory)
                .whereIf(scopedWorkshopId != null, () -> table.workshopId().eq(scopedWorkshopId))
                .orderBy(table.id().desc())
                .select(table.fetch(MesInventoryPageView.class))
                .execute();
    }


    /**
     * 新增线边物料库存表
     *
     * @param mesInventory 线边物料库存表
     * @return 结果
     */
    public Long insertMesInventory(MesInventorySaveInput mesInventory) {
        MesInventory entity = sqlClient.saveCommand(mesInventory.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改线边物料库存表
     *
     * @param mesInventory 线边物料库存表
     * @return 结果
     */
    public Boolean updateMesInventory(MesInventoryUpdateInput mesInventory) {
        return sqlClient.saveCommand(mesInventory.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除线边物料库存表
     *
     * @param ids 需要删除的线边物料库存表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesInventoryByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesInventory. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除线边物料库存表信息
     *
     * @param id 线边物料库存表主键
     * @return 结果
     */
    public Boolean deleteMesInventoryById(Long id) {
        return sqlClient.deleteById(MesInventory. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
