package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

/**
 * 外部渠道账号(msg_channel_account)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgChannelAccountRequest extends BaseRequest {

    /** 主键 */
    private String id;

    /** 渠道类型 */
    private String channelType;

    /** 账号名称，同渠道下唯一 */
    private String accountName;

    /** 账号配置明文 JSON，仅 save 或修改配置时传 */
    private String config;

    /** 同渠道多账号默认优先级 */
    private Integer priority;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 备注 */
    private String remark;
}
