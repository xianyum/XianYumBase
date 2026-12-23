package cn.xianyum.message.entity.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 钉钉群机器人 markdown 消息体
 *
 * <p>msgtype 固定为 markdown，文本内容由调用方按 markdown 语法拼装。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Getter
@Setter
public class DingTalkMarkdownMessage {

    /** 消息类型，固定 markdown */
    private String msgtype;

    /** markdown 内容 */
    private Markdown markdown;

    /**
     * 构造钉钉 markdown 消息，消息类型固定为 markdown
     */
    public DingTalkMarkdownMessage() {
        this.msgtype = "markdown";
    }

    /**
     * markdown 内容节点
     */
    @Getter
    @Setter
    public static class Markdown {

        /** 消息标题，用于会话列表展示 */
        private String title;

        /** markdown 文本 */
        private String text;
    }
}
