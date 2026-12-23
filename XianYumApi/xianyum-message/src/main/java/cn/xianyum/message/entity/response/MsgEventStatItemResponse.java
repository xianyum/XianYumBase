package cn.xianyum.message.entity.response;

import lombok.Data;

/**
 * 首页消息事件分布项
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgEventStatItemResponse {

    /** 事件编码 */
    private String eventCode;

    /** 事件名称，事件未配置时回退为事件编码 */
    private String eventName;

    /** 消息数量 */
    private Long count;
}
