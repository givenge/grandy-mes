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
import com.grandy.web.domain.MesEquipment;
import com.grandy.web.domain.MesEquipmentTable;
import com.grandy.web.domain.dto.MesEquipmentPageView;
import com.grandy.web.domain.dto.MesEquipmentDetailView;
import com.grandy.web.domain.dto.MesEquipmentSpecification;
import com.grandy.web.domain.dto.MesEquipmentSaveInput;
import com.grandy.web.domain.dto.MesEquipmentUpdateInput;

/**
 * 设备台账表Service业务层处理
 *
 * @author grandy
 * @since 2026-12-17 11:53:50
 */
@Service
@RequiredArgsConstructor
public class MesEquipmentService {

    private final JSqlClient sqlClient;

    /**
     * 查询设备台账表
     *
     * @param id 设备台账表主键
     * @return 设备台账表
     */
    public MesEquipmentDetailView selectMesEquipmentById(Long id) {
        return sqlClient.findById(MesEquipmentDetailView.class,id);
    }

    /**
     * 查询设备台账表列表
     *
     * @param mesEquipment 设备台账表
     * @return 设备台账表
     */
    public Page<MesEquipmentPageView> selectMesEquipmentPage(MesEquipmentSpecification mesEquipment, PageQuery pageQuery) {
        MesEquipmentTable table = MesEquipmentTable.$;
        return sqlClient.createQuery(table)
                .where(mesEquipment)
                .orderBy(table.id().desc())
                .select(table.fetch(MesEquipmentPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    /**
     * 查询设备台账表列表
     *
     * @param mesEquipment 设备台账表
     * @return 设备台账表
     */
    public List<MesEquipmentPageView> selectMesEquipmentList(MesEquipmentSpecification mesEquipment) {
        MesEquipmentTable table = MesEquipmentTable.$;
        return sqlClient.createQuery(table)
                .where(mesEquipment)
                .orderBy(table.id().desc())
                .select(table.fetch(MesEquipmentPageView.class))
                .execute();
    }


    /**
     * 新增设备台账表
     *
     * @param mesEquipment 设备台账表
     * @return 结果
     */
    public Long insertMesEquipment(MesEquipmentSaveInput mesEquipment) {
        MesEquipment entity = sqlClient.saveCommand(mesEquipment.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity();
        return entity.id();
    }

    /**
     * 修改设备台账表
     *
     * @param mesEquipment 设备台账表
     * @return 结果
     */
    public Boolean updateMesEquipment(MesEquipmentUpdateInput mesEquipment) {
        return sqlClient.saveCommand(mesEquipment.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    /**
     * 批量删除设备台账表
     *
     * @param ids 需要删除的设备台账表主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesEquipmentByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesEquipment. class,Arrays.asList(ids))
                    .getTotalAffectedRowCount() > 0;
    }

    /**
     * 删除设备台账表信息
     *
     * @param id 设备台账表主键
     * @return 结果
     */
    public Boolean deleteMesEquipmentById(Long id) {
        return sqlClient.deleteById(MesEquipment. class, id)
                    .getTotalAffectedRowCount() > 0;
    }

}
