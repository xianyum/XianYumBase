package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

/**
 * 管理端消息分页查询请求
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgMessagePageRequest extends BaseRequest {

    /** 事件编码，精确匹配 */
    private String eventCode;

    /** 消息类型：DIRECT-定向 / BROADCAST-广播，精确匹配 */
    private String msgType;

    /** 消息来源：BIZ / ADMIN / SYSTEM，精确匹配 */
    private String source;

    /** 是否已撤回：0-否 1-是 */
    private Integer recallFlag;

    /** 创建时间起始，支持多种时间格式 */
    private String startTime;

    /** 创建时间截止，支持多种时间格式 */
    private String endTime;
}
