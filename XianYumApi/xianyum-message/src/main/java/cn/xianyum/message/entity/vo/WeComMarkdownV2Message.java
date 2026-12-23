package cn.xianyum.message.entity.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Getter;
import lombok.Setter;

/**
 * 企业微信群机器人 markdown_v2 消息体
 *
 * <p>msgtype 固定为 markdown_v2（企微官方推荐的 markdown 类型），
 * 报文字段名带下划线，序列化时通过 {@link JSONField} 指定。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Getter
@Setter
public class WeComMarkdownV2Message {

    /** 消息类型，固定 markdown_v2 */
    private String msgtype;

    /** markdown_v2 内容 */
    @JSONField(name = "markdown_v2")
    private Markdown markdown;

    /**
     * 构造企微 markdown_v2 消息，消息类型固定为 markdown_v2
     */
    public WeComMarkdownV2Message() {
        this.msgtype = "markdown_v2";
    }

    /**
     * markdown_v2 内容节点
     */
    @Getter
    @Setter
    public static class Markdown {

        /** markdown 文本 */
        private String content;
    }
}
