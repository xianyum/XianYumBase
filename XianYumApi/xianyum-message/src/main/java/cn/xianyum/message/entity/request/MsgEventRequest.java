package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

/**
 * 消息事件定义(msg_event)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgEventRequest extends BaseRequest {

    /** 主键 */
    private String id;

    /** 事件编码，全局唯一 */
    private String eventCode;

    /** 事件名称 */
    private String eventName;

    /** 业务域 */
    private String bizType;

    /** 默认标题模板 */
    private String defaultTitle;

    /** 默认正文模板 */
    private String defaultContent;

    /** 默认摘要模板 */
    private String defaultSummary;

    /** 通用跳转模板，绝对地址或以 {变量} 提供完整地址 */
    private String defaultJumpPath;

    /** uniapp 端跳转模板 */
    private String defaultJumpPathApp;

    /** PC 端跳转模板 */
    private String defaultJumpPathPc;

    /** 变量定义 JSON 数组字符串 */
    private String variableSchema;

    /** 是否允许广播：0-否 1-是 */
    private Integer allowBroadcast;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 备注 */
    private String remark;
}
