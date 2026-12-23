package cn.xianyum.message.entity.vo;

import cn.xianyum.message.enums.MsgErrorCodeEnum;
import lombok.Data;

/**
 * 渠道发送结果
 *
 * <p>发送器内部吞掉异常并转成本结果，调用方据此回写投递记录。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class ChannelSendResult {

    /** 是否发送成功 */
    private boolean success;

    /** 渠道返回的消息ID，用于对账，可为空 */
    private String providerMsgId;

    /** 失败原因码，成功时为空 */
    private String errorCode;

    /** 失败摘要，成功时为空 */
    private String errorMsg;

    /**
     * 构造成功结果
     *
     * @param providerMsgId 渠道返回的消息ID，可为空
     * @return 成功结果
     */
    public static ChannelSendResult success(String providerMsgId) {
        ChannelSendResult result = new ChannelSendResult();
        result.setSuccess(true);
        result.setProviderMsgId(providerMsgId);
        return result;
    }

    /**
     * 构造失败结果
     *
     * @param errorCode 失败原因码
     * @param errorMsg  失败摘要
     * @return 失败结果
     */
    public static ChannelSendResult fail(MsgErrorCodeEnum errorCode, String errorMsg) {
        ChannelSendResult result = new ChannelSendResult();
        result.setSuccess(false);
        result.setErrorCode(errorCode == null ? null : errorCode.getCode());
        result.setErrorMsg(errorMsg);
        return result;
    }
}
