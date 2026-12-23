package cn.xianyum.system.infra.task;

import cn.xianyum.common.annotation.JobHandler;
import cn.xianyum.common.enums.ReturnT;
import cn.xianyum.common.handler.IJobHandler;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.xianyum.common.utils.DateUtils;
import cn.xianyum.common.utils.SchedulerTool;
import cn.xianyum.system.service.OperLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 访问次数推送
 * @author zhangwei
 * @date 2020/8/21 10:40
 */
@Slf4j
@JobHandler("logCountTask")
public class LogCountTask implements IJobHandler {

    @Autowired
    private OperLogService operLogService;

    @Override
    public ReturnT execute(Map<String, String> jobMapParams, SchedulerTool tool) throws Exception {
        LocalDateTime dateTime = LocalDateTime.now().minusDays(1);
        String s = LocalDateTimeUtil.format(dateTime, DatePattern.NORM_DATE_PATTERN);
        this.operLogService.getLogCountWithCache(s);
        return ReturnT.SUCCESS;
    }
}
