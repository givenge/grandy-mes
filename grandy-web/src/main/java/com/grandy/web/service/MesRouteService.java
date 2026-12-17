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
import com.grandy.web.domain.MesRoute;
import com.grandy.web.domain.MesRouteTable;
import com.grandy.web.domain.dto.MesRoutePageView;
import com.grandy.web.domain.dto.MesRouteDetailView;
import com.grandy.web.domain.dto.MesRouteSpecification;
import com.grandy.web.domain.dto.MesRouteSaveInput;
import com.grandy.web.domain.dto.MesRouteUpdateInput;

/**
 * 工艺路线主表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:53:48
 */
@Service
@RequiredArgsConstructor
public class MesRouteService {

    private final JSqlClient sqlClient;

    /**
     * 查询工艺路线主表
     *
     * @param id 工艺路线主表主键
     * @return 工艺路线主表
     */
    public MesRouteDetailView selectMesRouteById(Long id) {
        return sqlClient.findById(MesRouteDetailView.class,id);
    }

    /**
     * 查询工艺路线主表列表
     *
     * @param mesRoute 工艺路线主表
     * @return 工艺路线主表
     */
    public Page<MesRoutePageView> selectMesRoutePage(MesRouteSpecification mesRoute, PageQuery pageQuery) {
        MesRouteTable table = MesRouteTable.$;
        return sqlClient.createQuery(table)
                .where(mesRoute)
                .orderBy(table.id().desc())
                .select(table.fetch(MesRoutePageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 查询工艺路线主表列表
     *
     * @param mesRoute 工艺路线主表
     * @return 工艺路线主表
     */
    public List<MesRoutePageView> selectMesRouteList(MesRouteSpecification mesRoute) {
        MesRouteTable table = MesRouteTable.$;
        return sqlClient.createQuery(table)
                .where(mesRoute)
                .orderBy(table.id().desc())
                .select(table.fetch(MesRoutePageView.class))
                .execute();
    }


    /**
     * 新增工艺路线主表
     *
     * @param mesRoute 工艺路线主表
     * @return 结果
     */
    public Long insertMesRoute(MesRouteSaveInput mesRoute) {
        MesRoute entity = sqlClient.saveCommand(mesRoute.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改工艺路线主表
     *
     * @param mesRoute 工艺路线主表
     * @return 结果
     */
    public Boolean updateMesRoute(MesRouteUpdateInput mesRoute) {
        return sqlClient.saveCommand(mesRoute.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除工艺路线主表
     *
     * @param ids 需要删除的工艺路线主表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesRouteByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesRoute. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除工艺路线主表信息
     *
     * @param id 工艺路线主表主键
     * @return 结果
     */
    public Boolean deleteMesRouteById(Long id) {
        return sqlClient.deleteById(MesRoute. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
