package com.grandy.web.controller;

import com.grandy.framework.domain.Result;
import com.grandy.web.domain.Message;
import com.grandy.web.domain.PageQuery;
import com.grandy.web.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.springframework.web.bind.annotation.*;


/**
 * 消息Controller
 *
 * @author grandy
 * @since 2025-12-05 17:55:44
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/message")
public class MessageController {

    private final MessageService messageService;


    /**
     * 分页查询
     */
    @GetMapping("/page")
    public Result<Page<Message>> page(PageQuery pageQuery) {
        return Result.ok(messageService.selectMessagePage(pageQuery));
    }

    /**
     * 获取未读消息数量
     */
    @GetMapping("/unreadCount")
    public Result<Long> unreadCount() {
        return Result.ok(messageService.getUnreadCount());
    }

    /**
     * 标记为已读
     */
    @PostMapping("/readMessage")
    public Result<Void> read(@RequestBody Message message) {
        messageService.readMessage(message.id());
        return Result.ok();
    }

    /**
     * 全部已读
     */
    @PostMapping("/readAll")
    public Result<Void> readAll() {
        messageService.readAll();
        return Result.ok();
    }

    @DeleteMapping("/{ids}")
    public Result<Void> remove(@PathVariable Long[] ids) {
        return messageService.deleteMessageByIds(ids) ? Result.ok() : Result.fail();
    }
}
