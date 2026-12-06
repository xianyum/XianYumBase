package cn.xianyum.sheduler.handler;

import cn.xianyum.common.enums.ReturnT;
import cn.xianyum.common.utils.*;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.xianyum.message.entity.po.MessageSenderEntity;
import cn.xianyum.message.infra.sender.MessageSender;
import cn.xianyum.message.infra.utils.MessageUtils;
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
     * 发送异常日志
     * @param jobEntity
     * @param e
     */
    private void executeSendMessage(JobEntity jobEntity, Exception e) {
        if(jobEntity != null && StrUtil.isNotEmpty(jobEntity.getMessageCode())){
            MessageSender bean = SpringUtil.getBean(MessageSender.class);
            Map<String,Object> content = new LinkedHashMap<>();
            content.put("任务名称：",jobEntity.getJobName());
            content.put("JobHandler：",jobEntity.getJobHandler());
            content.put("异常原因：",e.getMessage());
            MessageSenderEntity messageSenderEntity = new MessageSenderEntity();
            messageSenderEntity.setMessageContents(MessageUtils.mapConvertMessageContentEntity(content));
            bean.sendAsyncMessage(jobEntity.getMessageCode(),messageSenderEntity);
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
