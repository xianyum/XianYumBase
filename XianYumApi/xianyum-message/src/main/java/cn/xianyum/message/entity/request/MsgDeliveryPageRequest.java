package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

/**
 * 管理端投递记录分页查询请求
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgDeliveryPageRequest extends BaseRequest {

    /** 投递状态：SUCCESS-成功 / FAILED-失败，精确匹配 */
    private String status;

    /** 失败原因码，精确匹配 */
    private String errorCode;

    /** 渠道类型，精确匹配 */
    private String channelType;

    /** 事件编码，精确匹配 */
    private String eventCode;

    /** 消息ID，精确匹配 */
    private String messageId;
}
