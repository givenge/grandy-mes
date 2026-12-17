package com.grandy.web.service;

import com.grandy.web.domain.PageQuery;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.JSqlClient;
import org.springframework.stereotype.Service;
import org.babyfish.jimmer.Page;
import com.grandy.framework.domain.OperLogTable;
import com.grandy.framework.domain.dto.OperLogPageView;
import com.grandy.framework.domain.dto.OperLogDetailView;
import com.grandy.framework.domain.dto.OperLogSpecification;

/**
 * 操作日志记录Service业务层处理
 *
 * @author grandy
 * @since 2025-11-24 14:55:29
 */
@Service
@RequiredArgsConstructor
public class OperLogService {

    private final JSqlClient sqlClient;

    /**
     * 查询操作日志记录
     *
     * @param operId 操作日志记录主键
     * @return 操作日志记录
     */
    public OperLogDetailView selectOperLogByOperId(Long operId) {
        return sqlClient.findById(OperLogDetailView.class,operId);
    }

    /**
     * 查询操作日志记录列表
     *
     * @param operLog 操作日志记录
     * @return 操作日志记录
     */
    public Page<OperLogPageView> selectOperLogPage(OperLogSpecification operLog, PageQuery pageQuery) {
        OperLogTable table = OperLogTable.$;
        return sqlClient.createQuery(table)
                .where(operLog)
                .orderBy(table.id().desc())
                .select(table.fetch(OperLogPageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }
}
