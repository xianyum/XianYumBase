package cn.xianyum.sheduler.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 定时任务调度日志表(job_log)
 *
 */
@Data
public class JobLogRequest extends BaseRequest {


    private Long id;

    private Long jobId;

    private String jobName;

    private String jobHandler;

    private Long status;

    private String exceptionInfo;

    /** 执行日志 */
    private String logMessage;

    private LocalDateTime startTime;

    private LocalDateTime stopTime;

    private Integer jobRunTime;

    /** 执行ip */
    private String executeIp;
}
