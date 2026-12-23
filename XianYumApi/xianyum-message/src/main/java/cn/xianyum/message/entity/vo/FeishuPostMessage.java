package cn.xianyum.message.entity.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 飞书群机器人 post 消息体
 *
 * <p>msg_type 固定为 post，正文按行拆成 content 二维数组，
 * 链接节点通过 {@link Node#link(String, String)} 构建。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Getter
@Setter
public class FeishuPostMessage {

    /** 消息类型，固定 post */
    @JSONField(name = "msg_type")
    private String msgType;

    /** 秒级时间戳，配置签名密钥时携带 */
    private Long timestamp;

    /** 签名，配置签名密钥时携带 */
    private String sign;

    /** 消息内容 */
    private Content content;

    /**
     * 构造飞书 post 消息，消息类型固定为 post
     */
    public FeishuPostMessage() {
        this.msgType = "post";
    }

    /**
     * 消息内容节点
     */
    @Getter
    @Setter
    public static class Content {

        /** post 布局 */
        private Post post;
    }

    /**
     * post 布局节点
     */
    @Getter
    @Setter
    public static class Post {

        /** 中文内容 */
        @JSONField(name = "zh_cn")
        private ZhCn zhCn;
    }

    /**
     * 中文内容节点
     */
    @Getter
    @Setter
    public static class ZhCn {

        /** 标题 */
        private String title;

        /** 正文行，二维数组表示多个段落 */
        private List<List<Node>> content;
    }

    /**
     * 正文内容节点（文本或链接）
     */
    @Getter
    @Setter
    public static class Node {

        /** 节点类型：text / a */
        private String tag;

        /** 展示文字 */
        private String text;

        /** 跳转地址，仅链接节点需要 */
        private String href;

        /**
         * 构建文本节点
         *
         * @param text 展示文字
         * @return 文本节点
         */
        public static Node text(String text) {
            Node node = new Node();
            node.setTag("text");
            node.setText(text);
            return node;
        }

        /**
         * 构建链接节点
         *
         * @param text 展示文字
         * @param href 跳转地址
         * @return 链接节点
         */
        public static Node link(String text, String href) {
            Node node = new Node();
            node.setTag("a");
            node.setText(text);
            node.setHref(href);
            return node;
        }
    }
}
