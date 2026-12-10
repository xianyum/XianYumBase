package cn.xianyum.message.infra.cache;

import cn.xianyum.common.enums.RedisKeyEnum;
import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.message.constant.MsgConstants;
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

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private MsgEventMapper msgEventMapper;

    @Autowired
    private MsgNotifyGroupMapper msgNotifyGroupMapper;

    @Autowired
    private MsgChannelAccountMapper msgChannelAccountMapper;

    public MsgEventEntity getEvent(String eventCode) {
        String key = buildKey(MsgConstants.CACHE_TYPE_EVENT, eventCode);
        if (redisUtils.hasKey(key)) {
            String cached = redisUtils.getString(key);
            if (cached != null) {
                return JSON.parseObject(cached, MsgEventEntity.class);
            }
        }
        MsgEventEntity entity = msgEventMapper.selectOne(Wrappers.<MsgEventEntity>lambdaQuery()
                .eq(MsgEventEntity::getEventCode, eventCode));
        if (entity != null) {
            redisUtils.set(key, JSON.toJSONString(entity), MsgConstants.CONFIG_CACHE_TTL_SECONDS);
        }
        return entity;
    }

    public void evictEvent(String eventCode) {
        if (eventCode != null) {
            redisUtils.del(buildKey(MsgConstants.CACHE_TYPE_EVENT, eventCode));
        }
    }

    public MsgNotifyGroupEntity getGroup(String groupId) {
        String key = buildKey(MsgConstants.CACHE_TYPE_GROUP, groupId);
        if (redisUtils.hasKey(key)) {
            String cached = redisUtils.getString(key);
            if (cached != null) {
                return JSON.parseObject(cached, MsgNotifyGroupEntity.class);
            }
        }
        MsgNotifyGroupEntity entity = msgNotifyGroupMapper.selectById(groupId);
        if (entity != null) {
            redisUtils.set(key, JSON.toJSONString(entity), MsgConstants.CONFIG_CACHE_TTL_SECONDS);
        }
        return entity;
    }

    public void evictGroup(String groupId) {
        if (groupId != null) {
            redisUtils.del(buildKey(MsgConstants.CACHE_TYPE_GROUP, groupId));
        }
    }

    public MsgChannelAccountEntity getAccount(String accountId) {
        String key = buildKey(MsgConstants.CACHE_TYPE_ACCOUNT, accountId);
        if (redisUtils.hasKey(key)) {
            String cached = redisUtils.getString(key);
            if (cached != null) {
                return JSON.parseObject(cached, MsgChannelAccountEntity.class);
            }
        }
        MsgChannelAccountEntity entity = msgChannelAccountMapper.selectById(accountId);
        if (entity != null) {
            redisUtils.set(key, JSON.toJSONString(entity), MsgConstants.CONFIG_CACHE_TTL_SECONDS);
        }
        return entity;
    }

    public void evictAccount(String accountId) {
        if (accountId != null) {
            redisUtils.del(buildKey(MsgConstants.CACHE_TYPE_ACCOUNT, accountId));
        }
    }

    /**
     * 拼接配置缓存 key，统一走枚举模板，保证 get 与 evict 完全一致
     *
     * @param type  配置类型：event/group/account
     * @param value 业务主键
     * @return 缓存 key
     */
    private String buildKey(String type, String value) {
        return String.format(RedisKeyEnum.MESSAGE_CONFIG.getKey(), type, value);
    }
}
