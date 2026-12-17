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
import com.grandy.web.domain.MesWorkshop;
import com.grandy.web.domain.MesWorkshopTable;
import com.grandy.web.domain.dto.MesWorkshopPageView;
import com.grandy.web.domain.dto.MesWorkshopDetailView;
import com.grandy.web.domain.dto.MesWorkshopSpecification;
import com.grandy.web.domain.dto.MesWorkshopSaveInput;
import com.grandy.web.domain.dto.MesWorkshopUpdateInput;

/**
 * 生产车间表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:52:31
 */
@Service
@RequiredArgsConstructor
public class MesWorkshopService {

    private final JSqlClient sqlClient;

    /**
     * 查询生产车间表
     *
     * @param id 生产车间表主键
     * @return 生产车间表
     */
    public MesWorkshopDetailView selectMesWorkshopById(Long id) {
        return sqlClient.findById(MesWorkshopDetailView.class,id);
    }

    /**
     * 查询生产车间表列表
     *
     * @param mesWorkshop 生产车间表
     * @return 生产车间表
     */
    public Page<MesWorkshopPageView> selectMesWorkshopPage(MesWorkshopSpecification mesWorkshop, PageQuery pageQuery) {
        MesWorkshopTable table = MesWorkshopTable.$;
        return sqlClient.createQuery(table)
                .where(mesWorkshop)
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkshopPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 查询生产车间表列表
     *
     * @param mesWorkshop 生产车间表
     * @return 生产车间表
     */
    public List<MesWorkshopPageView> selectMesWorkshopList(MesWorkshopSpecification mesWorkshop) {
        MesWorkshopTable table = MesWorkshopTable.$;
        return sqlClient.createQuery(table)
                .where(mesWorkshop)
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkshopPageView.class))
                .execute();
    }


    /**
     * 新增生产车间表
     *
     * @param mesWorkshop 生产车间表
     * @return 结果
     */
    public Long insertMesWorkshop(MesWorkshopSaveInput mesWorkshop) {
        MesWorkshop entity = sqlClient.saveCommand(mesWorkshop.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改生产车间表
     *
     * @param mesWorkshop 生产车间表
     * @return 结果
     */
    public Boolean updateMesWorkshop(MesWorkshopUpdateInput mesWorkshop) {
        return sqlClient.saveCommand(mesWorkshop.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除生产车间表
     *
     * @param ids 需要删除的生产车间表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesWorkshopByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesWorkshop. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除生产车间表信息
     *
     * @param id 生产车间表主键
     * @return 结果
     */
    public Boolean deleteMesWorkshopById(Long id) {
        return sqlClient.deleteById(MesWorkshop. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
