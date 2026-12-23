package cn.xianyum.message.entity.request;

import lombok.Data;

/**
 * 管理端投递记录重试请求
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgDeliveryRetryRequest {

    /** 原投递记录ID */
    private String id;
}
