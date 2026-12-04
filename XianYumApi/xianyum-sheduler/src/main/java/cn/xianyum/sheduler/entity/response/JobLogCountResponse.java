package cn.xianyum.sheduler.entity.response;

import lombok.Data;

/**
 * 定时任务日志执行状态数量统计
 *
 */
@Data
public class JobLogCountResponse {

    /** 成功数量 */
    private Long successCount;

    /** 失败数量 */
    private Long failCount;
}
