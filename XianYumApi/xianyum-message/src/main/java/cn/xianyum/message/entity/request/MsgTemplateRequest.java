package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

/**
 * 渠道模板(msg_template)
 */
@Data
public class MsgTemplateRequest extends BaseRequest {

    /** 主键 */
    private String id;

    /** 事件编码 */
    private String eventCode;

    /** 渠道类型 */
    private String channelType;

    /** 渠道标题模板 */
    private String titleTemplate;

    /** 渠道正文模板 */
    private String contentTemplate;

    /** 渠道摘要模板 */
    private String summaryTemplate;

    /** 渠道外发链接模板，仅允许绝对地址 */
    private String jumpPathTemplate;

    /** 内容格式：TEXT/HTML/MARKDOWN/JSON */
    private String contentFormat;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 备注 */
    private String remark;
}
