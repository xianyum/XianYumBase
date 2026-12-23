package cn.xianyum.system.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.enums.RedisKeyEnum;
import cn.xianyum.common.utils.DateUtils;
import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.common.utils.UserContextHolder;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.enums.MessageCodeEnums;
import cn.xianyum.message.enums.MsgSourceEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.system.dao.OperLogMapper;
import cn.xianyum.system.entity.po.OperLogEntity;
import cn.xianyum.system.entity.request.OperLogRequest;
import cn.xianyum.system.entity.response.OperLogResponse;
import cn.xianyum.system.service.OperLogService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 操作日志 Service 实现
 */
@Slf4j
@Service
public class OperLogServiceImpl implements OperLogService {

    @Resource
    private OperLogMapper operLogMapper;

    @Resource
    private ThreadPoolTaskExecutor xianYumTaskExecutor;

    @Resource
    private RedisUtils redisUtils;

    @Resource
    private MessageFacade messageFacade;

    @Override
    public void saveOperLog(OperLogEntity operLogEntity) {
        xianYumTaskExecutor.execute(() -> operLogMapper.insert(operLogEntity));
    }

    @Override
    public PageResponse<OperLogResponse> getPage(OperLogRequest request) {
        LambdaQueryWrapper<OperLogEntity> wrapper = Wrappers.<OperLogEntity>lambdaQuery()
                .in(CollUtil.isNotEmpty(request.getOperTypeList()), OperLogEntity::getOperType, request.getOperTypeList())
                .like(StrUtil.isNotBlank(request.getUserName()), OperLogEntity::getUserName, request.getUserName())
                .like(StrUtil.isNotBlank(request.getModule()), OperLogEntity::getModule, request.getModule())
                .eq(StrUtil.isNotBlank(request.getOperType()), OperLogEntity::getOperType, request.getOperType())
                .eq(request.getStatus() != null, OperLogEntity::getStatus, request.getStatus())
                .like(StrUtil.isNotBlank(request.getRequestUrl()), OperLogEntity::getRequestUrl, request.getRequestUrl())
                .in(UserContextHolder.isSupperAdminAuth() && CollUtil.isEmpty(request.getOperTypeList()), OperLogEntity::getOperType, OperTypeEnum.getCodeListExceptQuery())
                .orderByDesc(OperLogEntity::getId);

        appendTimeRange(wrapper, request.getStartTime(), request.getEndTime());

        Page<OperLogEntity> page = new Page<>(request.getPageNum(), request.getPageSize());
        Page<OperLogEntity> result = operLogMapper.selectPage(page, wrapper);
        return PageResponse.of(result, OperLogResponse.class);
    }

    @Override
    public List<OperLogResponse> getVisitCountCharts() {
        LocalDateTime date = LocalDateTime.now();
        List<String> dateStrings = DateUtils.minusDate(date, DatePattern.NORM_DATE_PATTERN, 15);
        List<OperLogResponse> responses = new ArrayList<>();
        dateStrings.forEach(p -> {
            OperLogResponse logResponse = new OperLogResponse();
            logResponse.setTime(p);
            logResponse.setVisitCount(this.getLogCountWithCache(p));
            responses.add(logResponse);
        });
        Collections.reverse(responses);
        return responses;
    }

    @Override
    public void deleteByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            return;
        }
        LambdaQueryWrapper<OperLogEntity> wrapper = Wrappers.<OperLogEntity>lambdaQuery()
                .in(OperLogEntity::getId, Arrays.asList(ids));
        operLogMapper.delete(wrapper);
    }

    @Override
    public Long getOperLogCount() {
        LambdaQueryWrapper<OperLogEntity> queryWrapper = Wrappers.<OperLogEntity>lambdaQuery()
                .orderByDesc(OperLogEntity::getId).last("limit 1");
        Optional<OperLogEntity> first = operLogMapper.selectList(queryWrapper).stream().findFirst();
        return first.isPresent()?first.get().getId():0L;
    }

    @Override
    public Long getLogCountWithCache(String time) {
        String redisKey = RedisKeyEnum.LOG_COUNT.getKey() + time;
        Long count;
        if(redisUtils.hasKey(redisKey)){
            String o = String.valueOf(redisUtils.get(redisKey));
            count = Long.valueOf(o);
        }else{
            OperLogRequest logRequest = new OperLogRequest();
            logRequest.setQueryTime(time);
            count = operLogMapper.getCount(logRequest);
            redisUtils.setDay(redisKey,count,16);
        }
        return count;
    }

    @Override
    public void truncateLog() {
        operLogMapper.truncateLog();
    }

    @Override
    public void push() {
        LocalDateTime now = LocalDateTime.now();
        String nowDay = LocalDateTimeUtil.format(now, DatePattern.NORM_DATE_PATTERN);
        String oneDay = LocalDateTimeUtil.format(now.minusDays(1), DatePattern.NORM_DATE_PATTERN);
        String twoDay = LocalDateTimeUtil.format(now.minusDays(2), DatePattern.NORM_DATE_PATTERN);

        OperLogRequest logRequest = new OperLogRequest();
        logRequest.setQueryTime(nowDay);
        Long nowCount = operLogMapper.getCount(logRequest);

        Long oneCount = this.getLogCountWithCache(oneDay);

        Long twoCount = this.getLogCountWithCache(twoDay);

        Long hoopCount = oneCount - twoCount;
        String hoopCountStr = hoopCount.toString();
        if(hoopCount > 0){
            hoopCountStr = "+"+hoopCount;
        }

        Map<String,Object> variables = new LinkedHashMap<>();
        variables.put("todayCount",nowCount);
        variables.put("yesterdayCount",oneCount);
        variables.put("ringRatio",hoopCountStr);
        variables.put("statTime",DateUtils.format(now, DatePattern.NORM_DATETIME_PATTERN));

        try {
            NotifyCommand command = new NotifyCommand();
            command.setEventCode(MessageCodeEnums.SYSTEM_VISITS_NOTIFY.getMessageCode());
            command.setVariables(variables);
            command.setSource(MsgSourceEnum.SYSTEM.getCode());
            messageFacade.notify(command);
        } catch (Exception e) {
            log.warn("发送Base-Api接口统计报表通知失败", e);
        }
    }

    private void appendTimeRange(LambdaQueryWrapper<OperLogEntity> wrapper, String startTime, String endTime) {
        if (StrUtil.isNotBlank(startTime)) {
            wrapper.ge(OperLogEntity::getCreateTime, DateUtils.parseFlexible(startTime));
        }
        if (StrUtil.isNotBlank(endTime)) {
            wrapper.le(OperLogEntity::getCreateTime, DateUtils.parseFlexible(endTime));
        }
    }
}
