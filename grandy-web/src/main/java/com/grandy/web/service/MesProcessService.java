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
import com.grandy.web.domain.MesProcess;
import com.grandy.web.domain.MesProcessTable;
import com.grandy.web.domain.dto.MesProcessPageView;
import com.grandy.web.domain.dto.MesProcessDetailView;
import com.grandy.web.domain.dto.MesProcessSpecification;
import com.grandy.web.domain.dto.MesProcessSaveInput;
import com.grandy.web.domain.dto.MesProcessUpdateInput;

/**
 * 标准工序表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:53:48
 */
@Service
@RequiredArgsConstructor
public class MesProcessService {

    private final JSqlClient sqlClient;

    /**
     * 查询标准工序表
     *
     * @param id 标准工序表主键
     * @return 标准工序表
     */
    public MesProcessDetailView selectMesProcessById(Long id) {
        return sqlClient.findById(MesProcessDetailView.class,id);
    }

    /**
     * 查询标准工序表列表
     *
     * @param mesProcess 标准工序表
     * @return 标准工序表
     */
    public Page<MesProcessPageView> selectMesProcessPage(MesProcessSpecification mesProcess, PageQuery pageQuery) {
        MesProcessTable table = MesProcessTable.$;
        return sqlClient.createQuery(table)
                .where(mesProcess)
                .orderBy(table.id().desc())
                .select(table.fetch(MesProcessPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 查询标准工序表列表
     *
     * @param mesProcess 标准工序表
     * @return 标准工序表
     */
    public List<MesProcessPageView> selectMesProcessList(MesProcessSpecification mesProcess) {
        MesProcessTable table = MesProcessTable.$;
        return sqlClient.createQuery(table)
                .where(mesProcess)
                .orderBy(table.id().desc())
                .select(table.fetch(MesProcessPageView.class))
                .execute();
    }


    /**
     * 新增标准工序表
     *
     * @param mesProcess 标准工序表
     * @return 结果
     */
    public Long insertMesProcess(MesProcessSaveInput mesProcess) {
        MesProcess entity = sqlClient.saveCommand(mesProcess.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改标准工序表
     *
     * @param mesProcess 标准工序表
     * @return 结果
     */
    public Boolean updateMesProcess(MesProcessUpdateInput mesProcess) {
        return sqlClient.saveCommand(mesProcess.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除标准工序表
     *
     * @param ids 需要删除的标准工序表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesProcessByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesProcess. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除标准工序表信息
     *
     * @param id 标准工序表主键
     * @return 结果
     */
    public Boolean deleteMesProcessById(Long id) {
        return sqlClient.deleteById(MesProcess. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
