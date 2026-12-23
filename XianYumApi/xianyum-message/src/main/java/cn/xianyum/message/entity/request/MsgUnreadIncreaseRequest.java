package cn.xianyum.message.entity.request;

import lombok.Data;

import java.util.List;

/**
 * 定向未读数批量增加请求
 *
 * @author xianyum
 * @date 2026-12-23
 */
@Data
public class MsgUnreadIncreaseRequest {

    /** 用户ID列表 */
    private List<String> userIds;

    /** 增量 */
    private int delta;

    /** 创建人ID */
    private String createBy;

    /** 创建人名称 */
    private String createByName;
}
