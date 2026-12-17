package com.grandy.framework.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.babyfish.jimmer.Formula;
import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;

/**
 * 操作日志记录表 oper_log
 *
 * @author ruoyi
 */
@Entity
@Table(name = "sys_oper_log")
public interface OperLog {

    /**
     * 日志主键
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id();

    /**
     * 操作模块
     */
    String title();

    /**
     * 业务类型（0其它 1新增 2修改 3删除）
     */
    Integer businessType();

    /**
     * 请求方法
     */
    String method();

    /**
     * 请求方式
     */
    String requestMethod();

    /**
     * 操作类别（0其它 1后台用户 2手机端用户）
     */
    @Nullable
    Integer operatorType();

    /**
     * 操作人员
     */
    String operName();

    /**
     * 请求url
     */
    String operUrl();

    /**
     * 请求参数
     */
    @Nullable
    String operParam();

    /**
     * 返回参数
     */
    @Nullable
    String jsonResult();

    /**
     * 操作状态（0正常 1异常）
     */
    @Nullable
    Integer status();

    /**
     * 错误消息
     */
    @Nullable
    String errorMsg();

    /**
     * 主机地址
     */
    @Nullable
    String operIp();


    /**
     * 操作时间
     */
    @Nullable
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime operTime();

    /**
     * 消耗时间
     */
    Long costTime();

    @Formula(dependencies = {"costTime"})
    default String costTimeStr(){
        return costTime() + "毫秒";
    }
}
