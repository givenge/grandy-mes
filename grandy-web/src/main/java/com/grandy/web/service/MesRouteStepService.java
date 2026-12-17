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
import com.grandy.web.domain.MesRouteStep;
import com.grandy.web.domain.MesRouteStepTable;
import com.grandy.web.domain.dto.MesRouteStepPageView;
import com.grandy.web.domain.dto.MesRouteStepDetailView;
import com.grandy.web.domain.dto.MesRouteStepSpecification;
import com.grandy.web.domain.dto.MesRouteStepSaveInput;
import com.grandy.web.domain.dto.MesRouteStepUpdateInput;

/**
 * 工艺路线工序步骤表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:53:48
 */
@Service
@RequiredArgsConstructor
public class MesRouteStepService {

    private final JSqlClient sqlClient;

    /**
     * 查询工艺路线工序步骤表
     *
     * @param id 工艺路线工序步骤表主键
     * @return 工艺路线工序步骤表
     */
    public MesRouteStepDetailView selectMesRouteStepById(Long id) {
        return sqlClient.findById(MesRouteStepDetailView.class,id);
    }

    /**
     * 查询工艺路线工序步骤表列表
     *
     * @param mesRouteStep 工艺路线工序步骤表
     * @return 工艺路线工序步骤表
     */
    public Page<MesRouteStepPageView> selectMesRouteStepPage(MesRouteStepSpecification mesRouteStep, PageQuery pageQuery) {
        MesRouteStepTable table = MesRouteStepTable.$;
        return sqlClient.createQuery(table)
                .where(mesRouteStep)
                .orderBy(table.id().desc())
                .select(table.fetch(MesRouteStepPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 查询工艺路线工序步骤表列表
     *
     * @param mesRouteStep 工艺路线工序步骤表
     * @return 工艺路线工序步骤表
     */
    public List<MesRouteStepPageView> selectMesRouteStepList(MesRouteStepSpecification mesRouteStep) {
        MesRouteStepTable table = MesRouteStepTable.$;
        return sqlClient.createQuery(table)
                .where(mesRouteStep)
                .orderBy(table.id().desc())
                .select(table.fetch(MesRouteStepPageView.class))
                .execute();
    }


    /**
     * 新增工艺路线工序步骤表
     *
     * @param mesRouteStep 工艺路线工序步骤表
     * @return 结果
     */
    public Long insertMesRouteStep(MesRouteStepSaveInput mesRouteStep) {
        MesRouteStep entity = sqlClient.saveCommand(mesRouteStep.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改工艺路线工序步骤表
     *
     * @param mesRouteStep 工艺路线工序步骤表
     * @return 结果
     */
    public Boolean updateMesRouteStep(MesRouteStepUpdateInput mesRouteStep) {
        return sqlClient.saveCommand(mesRouteStep.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除工艺路线工序步骤表
     *
     * @param ids 需要删除的工艺路线工序步骤表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesRouteStepByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesRouteStep. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除工艺路线工序步骤表信息
     *
     * @param id 工艺路线工序步骤表主键
     * @return 结果
     */
    public Boolean deleteMesRouteStepById(Long id) {
        return sqlClient.deleteById(MesRouteStep. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
