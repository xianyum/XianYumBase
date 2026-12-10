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
import cn.xianyum.message.entity.vo.MsgUnreadSummary;
import cn.xianyum.message.enums.MsgTypeEnum;
import cn.xianyum.message.service.MsgUnreadService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 未读服务实现
 */
@Service
public class MsgUnreadServiceImpl implements MsgUnreadService {

    private static final String FIELD_DIRECT = "direct";

    private static final String FIELD_BROADCAST = "broadcast";

    private static final long SUMMARY_TTL_SECONDS = 300L;

    private static final String DEFAULT_VERSION = "0";

    @Autowired
    private MsgUnreadCounterMapper msgUnreadCounterMapper;

    @Autowired
    private MsgBroadcastCursorMapper msgBroadcastCursorMapper;

    @Autowired
    private MsgMessageMapper msgMessageMapper;

    @Autowired
    private RedisUtils redisUtils;

    @Override
    public void increaseDirect(List<String> userIds, int delta) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        msgUnreadCounterMapper.increaseDirect(userIds, delta);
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
                && map.containsKey(FIELD_DIRECT) && map.containsKey(FIELD_BROADCAST)) {
            int directUnread = toInt(map.get(FIELD_DIRECT));
            int broadcastUnread = toInt(map.get(FIELD_BROADCAST));
            return new MsgUnreadSummary(directUnread, broadcastUnread, directUnread + broadcastUnread);
        }
        MsgUnreadCounterEntity counter = msgUnreadCounterMapper.selectById(userId);
        int directUnread = counter == null || counter.getDirectUnread() == null ? 0 : counter.getDirectUnread();
        MsgBroadcastCursorEntity cursor = msgBroadcastCursorMapper.selectById(userId);
        long lastReadSeq = cursor == null || cursor.getLastReadSeq() == null ? 0L : cursor.getLastReadSeq();
        Long broadcastCount = msgMessageMapper.selectCount(Wrappers.<MsgMessageEntity>lambdaQuery()
                .eq(MsgMessageEntity::getMsgType, MsgTypeEnum.BROADCAST.getCode())
                .eq(MsgMessageEntity::getRecallFlag, MsgConstants.RECALL_FLAG_NO)
                .gt(MsgMessageEntity::getSeqNo, lastReadSeq));
        int broadcastUnread = broadcastCount == null ? 0 : broadcastCount.intValue();
        Map<String, Object> cacheMap = new HashMap<>(2);
        cacheMap.put(FIELD_DIRECT, directUnread);
        cacheMap.put(FIELD_BROADCAST, broadcastUnread);
        redisUtils.hMSet(key, cacheMap, SUMMARY_TTL_SECONDS);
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
        return String.format(RedisKeyEnum.MESSAGE_UNREAD.getKey(), userId) + ":" + version;
    }

    private String currentVersion() {
        Object versionValue = redisUtils.get(RedisKeyEnum.MESSAGE_UNREAD_VERSION.getKey());
        return versionValue == null ? DEFAULT_VERSION : String.valueOf(versionValue);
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
