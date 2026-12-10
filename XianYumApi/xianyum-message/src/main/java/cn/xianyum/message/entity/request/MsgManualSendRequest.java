package cn.xianyum.message.entity.request;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 管理端人工发送消息请求
 *
 * <p>支持自由编辑（标题+正文）与按事件模板（事件编码+变量）两种方式。</p>
 */
@Data
public class MsgManualSendRequest {

    /** 事件编码，为空时使用人工自由编辑事件 */
    private String eventCode;

    /** 消息标题，自由编辑时必填 */
    private String title;

    /** 消息正文，自由编辑时必填 */
    private String content;

    /** 渲染变量，按事件模板发送时使用 */
    private Map<String, Object> variables;

    /** 显式收件人用户ID */
    private List<String> userIds;

    /** 是否广播：true-广播 false-定向 */
    private Boolean broadcast;

    /** 业务类型，C 端跳转参数 */
    private String bizType;

    /** 业务主键，C 端跳转参数 */
    private String bizId;

    /** 幂等键，为空表示不做幂等 */
    private String idemKey;
}
