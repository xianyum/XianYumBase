package cn.xianyum.message.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.enums.RedisKeyEnum;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgBroadcastCursorMapper;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.dao.MsgUnreadCounterMapper;
import cn.xianyum.message.entity.po.MsgBroadcastCursorEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.po.MsgUnreadCounterEntity;
import cn.xianyum.message.entity.request.MsgUnreadIncreaseRequest;
import cn.xianyum.message.entity.vo.MsgUnreadSummary;
import cn.xianyum.message.enums.MsgRecallFlagEnum;
import cn.xianyum.message.enums.MsgTypeEnum;
import cn.xianyum.message.service.MsgUnreadService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 未读服务实现
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Service
public class MsgUnreadServiceImpl implements MsgUnreadService {

    @Resource
    private MsgUnreadCounterMapper msgUnreadCounterMapper;

    @Resource
    private MsgBroadcastCursorMapper msgBroadcastCursorMapper;

    @Resource
    private MsgMessageMapper msgMessageMapper;

    @Resource
    private RedisUtils redisUtils;

    @Override
    public void increaseDirect(List<String> userIds, int delta) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        for (List<String> batch : CollUtil.split(userIds, MsgConstants.BATCH_WRITE_SIZE)) {
            MsgUnreadIncreaseRequest request = new MsgUnreadIncreaseRequest();
            request.setUserIds(batch);
            request.setDelta(delta);
            request.setCreateBy(MsgConstants.SYSTEM_OPERATOR_ID);
            request.setCreateByName(MsgConstants.SYSTEM_OPERATOR_NAME);
            msgUnreadCounterMapper.increaseDirect(request);
        }
        evictSummaries(userIds);
    }

    @Override
    public void decreaseDirect(String userId, int delta) {
        if (StrUtil.isBlank(userId)) {
            return;
        }
        msgUnreadCounterMapper.decreaseDirect(userId, delta);
        evictSummary(userId);
    }

    @Override
    public MsgUnreadSummary getSummary(String userId) {
        if (StrUtil.isBlank(userId)) {
            throw new SoException("userId不能为空");
        }
        String key = buildSummaryKey(userId);
        Object cached = redisUtils.hGetAll(key);
        if (cached instanceof Map<?, ?> map
                && map.containsKey(MsgConstants.UNREAD_CACHE_FIELD_DIRECT)
                && map.containsKey(MsgConstants.UNREAD_CACHE_FIELD_BROADCAST)) {
            int directUnread = toInt(map.get(MsgConstants.UNREAD_CACHE_FIELD_DIRECT));
            int broadcastUnread = toInt(map.get(MsgConstants.UNREAD_CACHE_FIELD_BROADCAST));
            return new MsgUnreadSummary(directUnread, broadcastUnread, directUnread + broadcastUnread);
        }
        MsgUnreadCounterEntity counter = msgUnreadCounterMapper.selectById(userId);
        int directUnread = counter == null || counter.getDirectUnread() == null ? 0 : counter.getDirectUnread();
        MsgBroadcastCursorEntity cursor = msgBroadcastCursorMapper.selectById(userId);
        long lastReadSeq = cursor == null || cursor.getLastReadSeq() == null ? 0L : cursor.getLastReadSeq();
        Long broadcastCount = msgMessageMapper.selectCount(Wrappers.<MsgMessageEntity>lambdaQuery()
                .eq(MsgMessageEntity::getMsgType, MsgTypeEnum.BROADCAST.getCode())
                .eq(MsgMessageEntity::getRecallFlag, MsgRecallFlagEnum.NO.getCode())
                .gt(MsgMessageEntity::getSeqNo, lastReadSeq));
        int broadcastUnread = broadcastCount == null ? 0 : broadcastCount.intValue();
        Map<String, Object> cacheMap = new HashMap<>(2);
        cacheMap.put(MsgConstants.UNREAD_CACHE_FIELD_DIRECT, directUnread);
        cacheMap.put(MsgConstants.UNREAD_CACHE_FIELD_BROADCAST, broadcastUnread);
        redisUtils.hMSet(key, cacheMap, MsgConstants.UNREAD_SUMMARY_TTL_SECONDS);
        return new MsgUnreadSummary(directUnread, broadcastUnread, directUnread + broadcastUnread);
    }

    @Override
    public void invalidateBroadcastUnread() {
        redisUtils.incr(RedisKeyEnum.MESSAGE_UNREAD_VERSION.getKey(), 1);
    }

    @Override
    public void evictSummary(String userId) {
        if (StrUtil.isBlank(userId)) {
            return;
        }
        redisUtils.del(buildSummaryKey(userId));
    }

    private String buildSummaryKey(String userId) {
        return buildSummaryKey(userId, currentVersion());
    }

    private String buildSummaryKey(String userId, String version) {
        return RedisKeyEnum.MESSAGE_UNREAD.formatKey(userId, version);
    }

    private String currentVersion() {
        Object versionValue = redisUtils.get(RedisKeyEnum.MESSAGE_UNREAD_VERSION.getKey());
        return versionValue == null ? MsgConstants.UNREAD_VERSION_DEFAULT : String.valueOf(versionValue);
    }

    private void evictSummaries(List<String> userIds) {
        String version = currentVersion();
        String[] keys = userIds.stream()
                .filter(StrUtil::isNotBlank)
                .distinct()
                .map(userId -> buildSummaryKey(userId, version))
                .toArray(String[]::new);
        if (keys.length > 0) {
            redisUtils.del(keys);
        }
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
