package cn.xianyum.message.infra.utils;

import cn.xianyum.common.config.XianYumConfig;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.entity.po.MessageContent;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import java.util.*;

/**
 * 消息工具类
 * @author wei.zhang
 * @description
 * @date 2021/11/26 15:40
 */
public class MessageUtils {

    /**
     * map转为消息体内容
     * @param content
     * @return
     */
    public static List<MessageContent> mapConvertMessageContentEntity(Map<String,Object> content){
        List<MessageContent> messageContents = new ArrayList<>();
        if(content != null && content.size() > 0){
            for (Map.Entry<String, Object> entry : content.entrySet()) {
                MessageContent messageContent = new MessageContent();
                // 防止map中value为空，导致空指针异常
                if(StrUtil.isNotEmpty(entry.getKey()) && null != entry.getValue()){
                    messageContent.setLabel(entry.getKey());
                    messageContent.setValue(entry.getValue().toString());
                    messageContents.add(messageContent);
                }
            }
        }
        return messageContents;
    }


    /**
     * 获取跳转详情页面地址
     * @param id
     * @return
     */
    public static String getFormUrl(String id){
        String webUrl = XianYumConfig.getXianYumConfig().getWebUrl();
        return webUrl+"/messageDetail?messageId="+id;
    }

    /**
     * 解析消息的跳转地址：优先 PC 端绝对地址，其次通用绝对地址，最后回退站内消息详情页
     *
     * @param message 消息实体，可为空
     * @return 跳转地址，消息为空时返回 null
     */
    public static String getJumpUrl(MsgMessageEntity message) {
        if (message == null) {
            return null;
        }
        if (isAbsoluteUrl(message.getJumpPathPc())) {
            return message.getJumpPathPc();
        }
        if (isAbsoluteUrl(message.getJumpPath())) {
            return message.getJumpPath();
        }
        return getFormUrl(message.getId());
    }

    /**
     * 判断是否为 http/https 绝对地址
     *
     * @param value 待判断地址
     * @return 是否绝对地址
     */
    public static boolean isAbsoluteUrl(String value) {
        return StrUtil.startWithAnyIgnoreCase(value, "http://", "https://");
    }

    /**
     * 归一化换行：把各类换行标签、转义换行与特殊换行符统一成真实换行，并折叠连续空行
     *
     * @param raw 原始消息正文，可为空
     * @return 归一化后的正文
     */
    public static String normalizeLineBreaks(String raw) {
        String value = StrUtil.blankToDefault(raw, StrUtil.EMPTY)
                .replace("\r\n", MsgConstants.LINE_BREAK)
                .replace('\r', '\n')
                .replace('\u2028', '\n')
                .replace('\u2029', '\n')
                .replace('\u0085', '\n')
                .replace(MsgConstants.ESCAPED_CARRIAGE_RETURN_LINE_BREAK, MsgConstants.LINE_BREAK)
                .replace(MsgConstants.ESCAPED_LINE_BREAK, MsgConstants.LINE_BREAK)
                .replace(MsgConstants.ESCAPED_CARRIAGE_RETURN, MsgConstants.LINE_BREAK);
        value = MsgConstants.BR_TAG_PATTERN.matcher(value).replaceAll(MsgConstants.LINE_BREAK);
        value = MsgConstants.HR_TAG_PATTERN.matcher(value).replaceAll(MsgConstants.LINE_BREAK);
        value = MsgConstants.BLOCK_END_TAG_PATTERN.matcher(value).replaceAll(MsgConstants.LINE_BREAK);
        return MsgConstants.MULTI_LINE_BREAK_PATTERN.matcher(value)
                .replaceAll(MsgConstants.LINE_BREAK + MsgConstants.LINE_BREAK);
    }
}
