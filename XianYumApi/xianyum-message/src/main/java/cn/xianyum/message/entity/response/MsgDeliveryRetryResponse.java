package cn.xianyum.message.entity.response;

import lombok.Data;

/**
 * 管理端投递记录重试结果
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgDeliveryRetryResponse {

    /** 新增的投递记录ID */
    private String id;
}
