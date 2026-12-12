package cn.xianyum.message.infra.delivery;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.enums.MsgErrorCodeEnum;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;

/**
 * 渠道发送器抽象模板
 *
 * <p>统一做上下文与账号配置校验、异常兜底与结果封装，子类只实现真正的发送逻辑。</p>
 */
@Slf4j
public abstract class AbstractChannelSender implements ChannelSender {

    /**
     * 发送模板：校验入参 → 调用子类发送 → 异常兜底
     *
     * @param context 发送上下文
     * @return 发送结果，任何异常都转为失败结果
     */
    @Override
    public ChannelSendResult send(ChannelSendContext context) {
        if (context == null || context.getMessage() == null) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.CHANNEL_ERROR, "消息内容不能为空");
        }
        JSONObject accountConfig = context.getAccountConfig();
        if (isAccountRequired() && (accountConfig == null || accountConfig.isEmpty())) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.ACCOUNT_NOT_FOUND, "渠道账号未配置");
        }
        if (isTargetRequired() && StrUtil.isBlank(context.getTargetValue())) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.CONTACT_MISSING,
                    MsgErrorCodeEnum.CONTACT_MISSING.getDescription());
        }
        try {
            return doSend(context, accountConfig, context.getTargetValue());
        } catch (Exception e) {
            String targetMask = context.getDelivery() == null ? null : context.getDelivery().getTargetMask();
            log.error("渠道投递异常，channelType={}, targetMask={}, errorCode={}, error={}",
                    getChannelType().getCode(), targetMask, MsgErrorCodeEnum.CHANNEL_ERROR.getCode(),
                    e.getClass().getSimpleName());
            return ChannelSendResult.fail(MsgErrorCodeEnum.CHANNEL_ERROR, e.getMessage());
        }
    }

    /**
     * 当前渠道是否必须绑定账号配置
     *
     * <p>默认必须绑定；Webhook 等直接使用渠道目标地址发送的渠道可覆盖为 false。</p>
     *
     * @return true 表示缺少账号配置时直接判定失败
     */
    protected boolean isAccountRequired() {
        return true;
    }

    /**
     * 当前渠道是否必须有目标地址
     *
     * <p>默认必须有；Webhook 渠道的地址也可由账号配置提供，目标地址允许为空。</p>
     *
     * @return true 表示缺少目标地址时直接判定失败
     */
    @Override
    public boolean isTargetRequired() {
        return true;
    }

    /**
     * 子类实现的具体发送逻辑
     *
     * @param context       发送上下文
     * @param accountConfig 解密后的渠道账号配置
     * @param target        解密后的目标地址
     * @return 发送结果
     * @throws Exception 发送过程中的任何异常，由模板统一兜底
     */
    protected abstract ChannelSendResult doSend(ChannelSendContext context, JSONObject accountConfig, String target)
            throws Exception;
}
