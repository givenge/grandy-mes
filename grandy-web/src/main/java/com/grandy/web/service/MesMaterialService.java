package com.grandy.web.service;

import cn.hutool.core.util.StrUtil;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.MesMaterial;
import com.grandy.web.domain.MesMaterialTable;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.domain.dto.*;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MesMaterialService {

    private final JSqlClient sqlClient;

    public MesMaterialDetailView selectMesMaterialById(Long id) {
        return sqlClient.findById(MesMaterialDetailView.class, id);
    }

    public Page<MesMaterialPageView> selectMesMaterialPage(MesMaterialSpecification spec, PageQuery pageQuery) {
        MesMaterialTable table = MesMaterialTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesMaterialPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesMaterialPageView> selectMesMaterialList(MesMaterialSpecification spec) {
        MesMaterialTable table = MesMaterialTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesMaterialPageView.class))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesMaterial(MesMaterialSaveInput input) {
        MesMaterialTable table = MesMaterialTable.$;
        if (StrUtil.isNotBlank(input.getMaterialCode()) &&
                sqlClient.createQuery(table).where(table.materialCode().eq(input.getMaterialCode())).exists()) {
            throw new BusinessException(ResultCode.DATA_EXISTS, "物料编码已存在");
        }
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesMaterial(MesMaterialUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesMaterialByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesMaterial.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
