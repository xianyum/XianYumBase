package cn.xianyum.message.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 未读汇总
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MsgUnreadSummary {

    /** 定向未读数 */
    private int directUnread;

    /** 广播未读数 */
    private int broadcastUnread;

    /** 总未读数 */
    private int total;
}
