package cn.xianyum.message.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.dao.MsgEventMapper;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.response.MsgEventStatItemResponse;
import cn.xianyum.message.entity.response.MsgStatsOverviewResponse;
import cn.xianyum.message.entity.vo.MsgEventMessageCountVo;
import cn.xianyum.message.service.MsgStatsService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息中心首页统计服务实现
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Service
public class MsgStatsServiceImpl implements MsgStatsService {

    @Resource
    private MsgMessageMapper msgMessageMapper;

    @Resource
    private MsgEventMapper msgEventMapper;

    /**
     * 查询首页消息统计总览：累计消息发送量与事件分布
     *
     * @return 统计总览
     */
    @Override
    public MsgStatsOverviewResponse getOverview() {
        MsgStatsOverviewResponse response = new MsgStatsOverviewResponse();
        response.setTotalCount(msgMessageMapper.selectCount(null));
        List<MsgEventMessageCountVo> eventCounts = msgMessageMapper.selectEventMessageCount();
        if (CollUtil.isEmpty(eventCounts)) {
            response.setEventStats(Collections.emptyList());
            return response;
        }
        // 事件名称从事件定义查询，未配置或名称为空时回退事件编码
        List<String> eventCodes = eventCounts.stream()
                .map(MsgEventMessageCountVo::getEventCode)
                .toList();
        List<MsgEventEntity> events = msgEventMapper.selectList(Wrappers.<MsgEventEntity>lambdaQuery()
                .in(MsgEventEntity::getEventCode, eventCodes));
        Map<String, String> eventNameMap = new HashMap<>(events.size());
        for (MsgEventEntity event : events) {
            if (StrUtil.isNotBlank(event.getEventName())) {
                eventNameMap.put(event.getEventCode(), event.getEventName());
            }
        }
        List<MsgEventStatItemResponse> eventStats = new ArrayList<>(eventCounts.size());
        for (MsgEventMessageCountVo eventCount : eventCounts) {
            MsgEventStatItemResponse item = new MsgEventStatItemResponse();
            item.setEventCode(eventCount.getEventCode());
            item.setEventName(StrUtil.blankToDefault(eventNameMap.get(eventCount.getEventCode()), eventCount.getEventCode()));
            item.setCount(eventCount.getMessageCount());
            eventStats.add(item);
        }
        response.setEventStats(eventStats);
        return response;
    }
}
