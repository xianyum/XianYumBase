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
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 消息中心配置缓存（事件/通知组/渠道账号）
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Component
public class MsgConfigCache {

    @Resource
    private RedisUtils redisUtils;

    @Resource
    private MsgEventMapper msgEventMapper;

    @Resource
    private MsgNotifyGroupMapper msgNotifyGroupMapper;

    @Resource
    private MsgChannelAccountMapper msgChannelAccountMapper;

    /**
     * 获取事件定义，优先读缓存，未命中时回源并回填缓存
     *
     * @param eventCode 事件编码
     * @return 事件实体，不存在时返回 null
     */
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

    /**
     * 清除事件定义缓存
     *
     * @param eventCode 事件编码
     */
    public void evictEvent(String eventCode) {
        if (eventCode != null) {
            redisUtils.del(buildKey(MsgConstants.CACHE_TYPE_EVENT, eventCode));
        }
    }

    /**
     * 获取通知组，优先读缓存，未命中时回源并回填缓存
     *
     * @param groupId 通知组ID
     * @return 通知组实体，不存在时返回 null
     */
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

    /**
     * 清除通知组缓存
     *
     * @param groupId 通知组ID
     */
    public void evictGroup(String groupId) {
        if (groupId != null) {
            redisUtils.del(buildKey(MsgConstants.CACHE_TYPE_GROUP, groupId));
        }
    }

    /**
     * 获取渠道账号，优先读缓存，未命中时回源并回填缓存
     *
     * @param accountId 渠道账号ID
     * @return 渠道账号实体，不存在时返回 null
     */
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

    /**
     * 清除渠道账号缓存
     *
     * @param accountId 渠道账号ID
     */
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
        return RedisKeyEnum.MESSAGE_CONFIG.formatKey(type, value);
    }
}
