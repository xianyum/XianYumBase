package cn.xianyum.message.entity.vo;

import cn.xianyum.message.entity.po.MsgDeliveryEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import com.alibaba.fastjson2.JSONObject;
import lombok.Data;

/**
 * 渠道发送上下文
 *
 * <p>一次投递所需的全部入参：消息内容、投递记录（含解密后的目标地址）、渠道账号配置。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class ChannelSendContext {

    /** 消息实体，提供标题与正文 */
    private MsgMessageEntity message;

    /** 投递记录实体，提供脱敏目标等信息 */
    private MsgDeliveryEntity delivery;

    /** 解密后的目标地址（邮箱、手机号、渠道地址等） */
    private String targetValue;

    /** 解密后的渠道账号配置 JSON */
    private JSONObject accountConfig;
}
