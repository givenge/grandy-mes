package com.grandy.web.service;

import cn.hutool.core.util.StrUtil;
import com.grandy.web.domain.MesInspectTemplate;
import com.grandy.web.domain.MesInspectTemplateTable;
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
public class MesInspectTemplateService {

    private final JSqlClient sqlClient;

    public MesInspectTemplateDetailView selectById(Long id) {
        return sqlClient.findById(MesInspectTemplateDetailView.class, id);
    }

    public Page<MesInspectTemplatePageView> selectPage(MesInspectTemplateSpecification spec, PageQuery pageQuery) {
        MesInspectTemplateTable table = MesInspectTemplateTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesInspectTemplatePageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesInspectTemplatePageView> selectList(MesInspectTemplateSpecification spec) {
        MesInspectTemplateTable table = MesInspectTemplateTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.id().desc())
                .select(table.fetch(MesInspectTemplatePageView.class))
                .execute();
    }

    /**
     * 按物料 + 检验类型匹配最优启用检验方案（优先匹配具体物料，其次回退到通用模板）
     */
    public MesInspectTemplateDetailView matchTemplate(Long materialId, String inspectType) {
        MesInspectTemplateTable table = MesInspectTemplateTable.$;
        String type = StrUtil.isNotBlank(inspectType) ? inspectType.trim() : "IPQC";

        if (materialId != null) {
            List<MesInspectTemplateDetailView> exact = sqlClient.createQuery(table)
                    .where(table.materialId().eq(materialId))
                    .where(table.inspectType().eq(type))
                    .where(table.status().eq(1))
                    .orderBy(table.id().desc())
                    .select(table.fetch(MesInspectTemplateDetailView.class))
                    .limit(1)
                    .execute();
            if (!exact.isEmpty()) {
                return exact.get(0);
            }
        }

        List<MesInspectTemplateDetailView> fallback = sqlClient.createQuery(table)
                .where(table.inspectType().eq(type))
                .where(table.status().eq(1))
                .orderBy(table.id().desc())
                .select(table.fetch(MesInspectTemplateDetailView.class))
                .limit(1)
                .execute();
        return fallback.isEmpty() ? null : fallback.get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insert(MesInspectTemplateSaveInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.INSERT_ONLY)
                .execute()
                .getModifiedEntity()
                .id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean update(MesInspectTemplateUpdateInput input) {
        return sqlClient.saveCommand(input.toEntity())
                .setMode(SaveMode.UPDATE_ONLY)
                .execute()
                .getTotalAffectedRowCount() > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesInspectTemplate.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }
}
