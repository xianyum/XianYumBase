package cn.xianyum.message.entity.response;

import cn.xianyum.common.entity.base.BaseResponse;
import lombok.Data;

/**
 * 外部渠道账号(msg_channel_account)
 *
 * <p>仅返回脱敏摘要，绝不返回配置密文。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgChannelAccountResponse extends BaseResponse {

    /** 主键 */
    private String id;

    /** 渠道类型 */
    private String channelType;

    /** 账号名称 */
    private String accountName;

    /** 配置脱敏摘要 */
    private String configMask;

    /** 是否已配置 */
    private Boolean hasConfig;

    /** 同渠道多账号默认优先级 */
    private Integer priority;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 备注 */
    private String remark;
}
