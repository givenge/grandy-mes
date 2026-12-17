package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.util.Map;

/**
 * 消息通知 sys_message
 *
 * @author grandy
 */
@Entity
@Table(name = "sys_message")
public interface Message extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    /**
     * 消息类型: ALARM, SYSTEM, NOTICE
     */
    String type();

    /**
     * 标题
     */
    String title();

    /**
     * 内容
     */
    String content();

    /**
     * 接收者
     */
    @ManyToOne
    @JoinColumn(name = "receiver_id")
    User receiver();

    /**
     * 是否已读
     */
    @Column(name = "is_read")
    @Default("false")
    boolean isRead();

    /**
     * 扩展信息
     */
    @Serialized
    @Nullable
    Map<String,Object> extras();
}
