package cn.xianyum.sheduler.handler;

import cn.xianyum.common.enums.ReturnT;
import cn.xianyum.common.utils.*;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.enums.MsgSourceEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.sheduler.common.constant.ScheduleConstants;
import cn.xianyum.sheduler.dao.JobLogMapper;
import cn.xianyum.sheduler.entity.po.JobEntity;
import cn.xianyum.sheduler.entity.po.JobLogEntity;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * @author zhangwei
 * @date 2022/5/12 21:42
 */
@Slf4j
public abstract class AbstractQuartzJob implements Job {

    private static ThreadLocal<LocalDateTime> threadLocal = new ThreadLocal<>();

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {

        JobEntity jobEntity = BeanUtil.toBean(context.getMergedJobDataMap().get(ScheduleConstants.TASK_PROPERTIES),JobEntity.class);
        SchedulerTool tool = new SchedulerTool(jobEntity.getJobId(), JSONObject.toJSONString(jobEntity));
        ReturnT returnT = null;
        String exceptionInfo = null;
        doBeforeJob(jobEntity,tool);
        try {
            Map<String,String> mapParam = JSONObject.parseObject(jobEntity.getJobParams(), Map.class);
            if(Objects.isNull(mapParam)){
                mapParam = new HashMap<>();
            }
            returnT = doExecute(jobEntity.getJobHandler(), mapParam, tool);
        }catch (Exception e){
            returnT = ReturnT.FAILURE;
            exceptionInfo = e.toString();
            executeSendMessage(jobEntity,e);
            log.error("",e);
        }finally {
            this.doFinishJob(jobEntity,returnT,tool,exceptionInfo);
        }

    }

    /**
     * 发送任务调度异常日志（按任务配置的事件编码填充任务变量）
     * @param jobEntity 任务实体
     * @param e 异常对象
     */
    private void executeSendMessage(JobEntity jobEntity, Exception e) {
        if(jobEntity != null && StrUtil.isNotEmpty(jobEntity.getMessageCode())){
            try {
                MessageFacade messageFacade = SpringUtil.getBean(MessageFacade.class);
                Map<String,Object> variables = new LinkedHashMap<>();
                variables.put("jobName", jobEntity.getJobName());
                variables.put("jobHandler", jobEntity.getJobHandler());
                variables.put("errorMessage", StrUtil.blankToDefault(e.getMessage(), "无异常信息"));
                NotifyCommand command = new NotifyCommand();
                command.setEventCode(jobEntity.getMessageCode());
                command.setVariables(variables);
                command.setSource(MsgSourceEnum.SYSTEM.getCode());
                messageFacade.notify(command);
            } catch (Exception ex) {
                // 通知失败不影响任务执行结果落库
                log.warn("发送任务调度异常通知失败, jobId={}", jobEntity.getJobId(), ex);
            }
        }
    }

    /**
     * 执行前置事件
     * @param jobEntity
     * @param tool
     */
    private void doBeforeJob(JobEntity jobEntity, SchedulerTool tool) {
        threadLocal.set(LocalDateTime.now());
    }

    private void doFinishJob(JobEntity jobEntity,ReturnT returnT, SchedulerTool tool,String exceptionInfo) {
        tool.closeLogger();
        JobLogEntity jobLogEntity = new JobLogEntity();
        if (returnT == null) {
            returnT = ReturnT.FAILURE;
        }
        if (tool.getByteArrayOutputStream().size() > 0) {
            byte[] logBytes = tool.getByteArrayOutputStream().toByteArray();
            jobLogEntity.setLogMessage(new String(logBytes, StandardCharsets.UTF_8));
        }

        LocalDateTime startTime = threadLocal.get();
        LocalDateTime endTime = LocalDateTime.now();
        jobLogEntity.setStartTime(startTime);
        jobLogEntity.setStopTime(endTime);
        threadLocal.remove();
        long runMs = Duration.between(startTime, endTime).toMillis();
        jobLogEntity.setJobRunTime(runMs);
        jobLogEntity.setExceptionInfo(exceptionInfo);
        Long status = null;
        switch (returnT) {
            case SUCCESS:
                // 成功
                status = ScheduleConstants.SUCCESS;
                break;// 失败
            default:
                // 失败其他原因
                status = ScheduleConstants.FAIL;
        }
        jobLogEntity.setStatus(status);
        jobLogEntity.setJobHandler(jobEntity.getJobHandler());
        jobLogEntity.setJobId(jobEntity.getJobId());
        jobLogEntity.setJobName(jobEntity.getJobName());
        jobLogEntity.setExecuteIp(IPUtils.getHostIp());
        SpringUtil.getBean(JobLogMapper.class).insert(jobLogEntity);
    }

    protected abstract ReturnT doExecute(String jobHandler, Map<String,String> mapParam, SchedulerTool tool) throws Exception;
}
