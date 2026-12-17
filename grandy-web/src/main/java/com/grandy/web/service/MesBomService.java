package com.grandy.web.service;

import com.grandy.web.domain.MesBom;
import com.grandy.web.domain.MesBomTable;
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
public class MesBomService {

    private final JSqlClient sqlClient;

    public MesBomDetailView selectMesBomById(Long id) {
        return sqlClient.findById(MesBomDetailView.class, id);
    }

    public Page<MesBomPageView> selectMesBomPage(MesBomSpecification spec, PageQuery pageQuery) {
        MesBomTable table = MesBomTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesBomPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesBomDetailView> selectMesBomByMaterialId(Long materialId) {
        MesBomTable table = MesBomTable.$;
        return sqlClient.createQuery(table)
                .where(table.material().id().eq(materialId))
                .orderBy(table.defaultFlag().desc(), table.id().desc())
                .select(table.fetch(MesBomDetailView.class))
                .execute();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insertMesBom(MesBomSaveInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateMesBom(MesBomUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteMesBomByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesBom.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
