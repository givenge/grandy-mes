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
import com.grandy.web.domain.MesWorkstation;
import com.grandy.web.domain.MesWorkstationTable;
import com.grandy.web.domain.dto.MesWorkstationPageView;
import com.grandy.web.domain.dto.MesWorkstationDetailView;
import com.grandy.web.domain.dto.MesWorkstationSpecification;
import com.grandy.web.domain.dto.MesWorkstationSaveInput;
import com.grandy.web.domain.dto.MesWorkstationUpdateInput;

/**
 * 产线工位表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:53:47
 */
@Service
@RequiredArgsConstructor
public class MesWorkstationService {

    private final JSqlClient sqlClient;

    /**
     * 查询产线工位表
     *
     * @param id 产线工位表主键
     * @return 产线工位表
     */
    public MesWorkstationDetailView selectMesWorkstationById(Long id) {
        return sqlClient.findById(MesWorkstationDetailView.class,id);
    }

    /**
     * 查询产线工位表列表
     *
     * @param mesWorkstation 产线工位表
     * @return 产线工位表
     */
    public Page<MesWorkstationPageView> selectMesWorkstationPage(MesWorkstationSpecification mesWorkstation, PageQuery pageQuery) {
        MesWorkstationTable table = MesWorkstationTable.$;
        return sqlClient.createQuery(table)
                .where(mesWorkstation)
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkstationPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 查询产线工位表列表
     *
     * @param mesWorkstation 产线工位表
     * @return 产线工位表
     */
    public List<MesWorkstationPageView> selectMesWorkstationList(MesWorkstationSpecification mesWorkstation) {
        MesWorkstationTable table = MesWorkstationTable.$;
        return sqlClient.createQuery(table)
                .where(mesWorkstation)
                .orderBy(table.id().desc())
                .select(table.fetch(MesWorkstationPageView.class))
                .execute();
    }


    /**
     * 新增产线工位表
     *
     * @param mesWorkstation 产线工位表
     * @return 结果
     */
    public Long insertMesWorkstation(MesWorkstationSaveInput mesWorkstation) {
        MesWorkstation entity = sqlClient.saveCommand(mesWorkstation.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改产线工位表
     *
     * @param mesWorkstation 产线工位表
     * @return 结果
     */
    public Boolean updateMesWorkstation(MesWorkstationUpdateInput mesWorkstation) {
        return sqlClient.saveCommand(mesWorkstation.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除产线工位表
     *
     * @param ids 需要删除的产线工位表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesWorkstationByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesWorkstation. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除产线工位表信息
     *
     * @param id 产线工位表主键
     * @return 结果
     */
    public Boolean deleteMesWorkstationById(Long id) {
        return sqlClient.deleteById(MesWorkstation. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
