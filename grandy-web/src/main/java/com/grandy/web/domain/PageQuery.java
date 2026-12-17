package com.grandy.web.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 分页查询实体类
 *
 * @author grandy
 */
@Data
public class PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 最大分页大小
     */
    public static final int MAX_PAGE_SIZE = 100;

    /**
     * 分页大小
     */
    @Min(value = 1, message = "分页大小最小为1")
    @Max(value = MAX_PAGE_SIZE, message = "分页大小最大为100")
    private Integer pageSize = 10;

    /**
     * 当前页数（从1开始）
     */
    @Min(value = 1, message = "页码最小为1")
    private Integer pageNum = 1;

    /**
     * 获取分页偏移量（从0开始）
     */
    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }

    /**
     * 获取实际的页码
     */
    public int getPageNum() {
        return pageNum;
    }
}