package cn.xianyum.message.entity.response;

import lombok.Data;

import java.util.List;

/**
 * 首页消息统计总览
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgStatsOverviewResponse {

    /** 累计消息发送量 */
    private Long totalCount;

    /** 消息事件分布，按发送量倒序 */
    private List<MsgEventStatItemResponse> eventStats;
}
