package cn.xianyum.message.infra.cache;

import cn.xianyum.common.enums.RedisKeyEnum;
import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.message.dao.MsgChannelAccountMapper;
import cn.xianyum.message.dao.MsgEventMapper;
import cn.xianyum.message.dao.MsgNotifyGroupMapper;
import cn.xianyum.message.entity.po.MsgChannelAccountEntity;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgNotifyGroupEntity;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 消息中心配置缓存（事件/通知组/渠道账号）
 */
@Component
public class MsgConfigCache {

    private static final long TTL_SECONDS = 600L;

    private static final String EVENT_PREFIX = "event:";

    private static final String GROUP_PREFIX = "group:";

    private static final String ACCOUNT_PREFIX = "account:";

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private MsgEventMapper msgEventMapper;

    @Autowired
    private MsgNotifyGroupMapper msgNotifyGroupMapper;

    @Autowired
    private MsgChannelAccountMapper msgChannelAccountMapper;

    public MsgEventEntity getEvent(String eventCode) {
        String key = buildKey(EVENT_PREFIX, eventCode);
        if (redisUtils.hasKey(key)) {
            String cached = redisUtils.getString(key);
            if (cached != null) {
                return JSON.parseObject(cached, MsgEventEntity.class);
            }
        }
        MsgEventEntity entity = msgEventMapper.selectOne(Wrappers.<MsgEventEntity>lambdaQuery()
                .eq(MsgEventEntity::getEventCode, eventCode));
        if (entity != null) {
            redisUtils.set(key, JSON.toJSONString(entity), TTL_SECONDS);
        }
        return entity;
    }

    public void evictEvent(String eventCode) {
        if (eventCode != null) {
            redisUtils.del(buildKey(EVENT_PREFIX, eventCode));
        }
    }

    public MsgNotifyGroupEntity getGroup(String groupId) {
        String key = buildKey(GROUP_PREFIX, groupId);
        if (redisUtils.hasKey(key)) {
            String cached = redisUtils.getString(key);
            if (cached != null) {
                return JSON.parseObject(cached, MsgNotifyGroupEntity.class);
            }
        }
        MsgNotifyGroupEntity entity = msgNotifyGroupMapper.selectById(groupId);
        if (entity != null) {
            redisUtils.set(key, JSON.toJSONString(entity), TTL_SECONDS);
        }
        return entity;
    }

    public void evictGroup(String groupId) {
        if (groupId != null) {
            redisUtils.del(buildKey(GROUP_PREFIX, groupId));
        }
    }

    public MsgChannelAccountEntity getAccount(String accountId) {
        String key = buildKey(ACCOUNT_PREFIX, accountId);
        if (redisUtils.hasKey(key)) {
            String cached = redisUtils.getString(key);
            if (cached != null) {
                return JSON.parseObject(cached, MsgChannelAccountEntity.class);
            }
        }
        MsgChannelAccountEntity entity = msgChannelAccountMapper.selectById(accountId);
        if (entity != null) {
            redisUtils.set(key, JSON.toJSONString(entity), TTL_SECONDS);
        }
        return entity;
    }

    public void evictAccount(String accountId) {
        if (accountId != null) {
            redisUtils.del(buildKey(ACCOUNT_PREFIX, accountId));
        }
    }

    private String buildKey(String typePrefix, String value) {
        return RedisKeyEnum.MESSAGE_CONFIG_PREFIX.getKey() + typePrefix + value;
    }
}
