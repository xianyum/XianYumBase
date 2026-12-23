package cn.xianyum.message.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgEventGroupMapper;
import cn.xianyum.message.dao.MsgGroupChannelMapper;
import cn.xianyum.message.dao.MsgGroupMemberMapper;
import cn.xianyum.message.entity.po.MsgEventGroupEntity;
import cn.xianyum.message.entity.po.MsgGroupChannelEntity;
import cn.xianyum.message.entity.po.MsgGroupMemberEntity;
import cn.xianyum.message.entity.vo.MsgDeliveryTarget;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgMemberTypeEnum;
import cn.xianyum.message.enums.MsgStatusEnum;
import cn.xianyum.message.enums.MsgTargetTypeEnum;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 投递目标构建器
 *
 * <p>外发目标来自两处：通知组里的渠道目标（TARGET），以及组渠道中的 Webhook 机器人。
 * 人员成员（USER/ROLE/ALL）只产生站内信，不按用户档案地址外发，避免绑定渠道后被误群发。
 * Webhook 机器人地址保存在渠道账号配置中，配置组渠道后无需再添加成员。定向与广播的外发目标来源一致。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Component
public class MsgDeliveryTargetBuilder {

    @Resource
    private MsgEventGroupMapper msgEventGroupMapper;

    @Resource
    private MsgGroupMemberMapper msgGroupMemberMapper;

    @Resource
    private MsgGroupChannelMapper msgGroupChannelMapper;

    /**
     * 构建事件关联通知组中的渠道目标与 Webhook 组渠道
     *
     * @param eventCode 事件编码
     * @return 去重后的投递目标列表，无外发目标时返回空列表
     */
    public List<MsgDeliveryTarget> build(String eventCode) {
        List<String> groupIds = queryEnabledGroupIds(eventCode);
        List<MsgDeliveryTarget> targets = new ArrayList<>();
        targets.addAll(buildTargetMemberTargets(queryEnabledTargetMembers(groupIds)));
        targets.addAll(buildGroupChannelTargets(groupIds));
        return distinctTargets(targets);
    }

    /**
     * 构建显式联系方式的外发目标：目前仅支持邮箱，发送账号取事件关联通知组的邮件渠道账号
     *
     * @param eventCode 事件编码
     * @param contacts  显式联系方式
     * @return 去重后的渠道目标列表，非邮箱格式的联系方式直接忽略
     */
    public List<MsgDeliveryTarget> buildContacts(String eventCode, List<String> contacts) {
        if (CollUtil.isEmpty(contacts)) {
            return Collections.emptyList();
        }
        MsgGroupChannelEntity emailChannel = queryPrimaryEmailChannel(eventCode);
        List<MsgDeliveryTarget> targets = new ArrayList<>(contacts.size());
        for (String contact : contacts) {
            if (StrUtil.isBlank(contact) || !contact.contains(MsgConstants.EMAIL_AT_SYMBOL)) {
                continue;
            }
            MsgDeliveryTarget target = new MsgDeliveryTarget();
            target.setChannelType(MsgChannelTypeEnum.EMAIL);
            target.setTargetType(MsgTargetTypeEnum.CONTACT);
            target.setTargetValue(contact.trim());
            if (emailChannel != null) {
                target.setAccountId(emailChannel.getAccountId());
                target.setGroupId(emailChannel.getGroupId());
            }
            targets.add(target);
        }
        return distinctTargets(targets);
    }

    /**
     * 查询事件关联通知组中的邮件渠道账号，按优先级取第一个
     *
     * @param eventCode 事件编码
     * @return 邮件组渠道，未配置时返回 null
     */
    private MsgGroupChannelEntity queryPrimaryEmailChannel(String eventCode) {
        List<String> groupIds = queryEnabledGroupIds(eventCode);
        if (CollUtil.isEmpty(groupIds)) {
            return null;
        }
        List<MsgGroupChannelEntity> channels = msgGroupChannelMapper.selectList(
                Wrappers.<MsgGroupChannelEntity>lambdaQuery()
                        .in(MsgGroupChannelEntity::getGroupId, groupIds)
                        .eq(MsgGroupChannelEntity::getChannelType, MsgChannelTypeEnum.EMAIL.getCode())
                        .eq(MsgGroupChannelEntity::getStatus, MsgStatusEnum.ENABLED.getCode())
                        .orderByAsc(MsgGroupChannelEntity::getPriority));
        return CollUtil.isEmpty(channels) ? null : channels.get(0);
    }

    /**
     * 构建组渠道中的 Webhook 机器人目标，地址取自渠道账号配置
     *
     * @param groupIds 通知组ID列表
     * @return Webhook 投递目标列表
     */
    private List<MsgDeliveryTarget> buildGroupChannelTargets(List<String> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            return Collections.emptyList();
        }
        List<MsgGroupChannelEntity> channels = msgGroupChannelMapper.selectList(
                Wrappers.<MsgGroupChannelEntity>lambdaQuery()
                        .in(MsgGroupChannelEntity::getGroupId, groupIds)
                        .eq(MsgGroupChannelEntity::getStatus, MsgStatusEnum.ENABLED.getCode())
                        .orderByAsc(MsgGroupChannelEntity::getPriority));
        // 同组同渠道只取优先级最高的一个账号，投递失败不自动切换
        Map<String, MsgGroupChannelEntity> primaryChannels = new LinkedHashMap<>();
        for (MsgGroupChannelEntity channel : channels) {
            String uniqueKey = channel.getGroupId() + MsgConstants.TARGET_HASH_SEPARATOR + channel.getChannelType();
            primaryChannels.putIfAbsent(uniqueKey, channel);
        }
        List<MsgDeliveryTarget> targets = new ArrayList<>(primaryChannels.size());
        for (MsgGroupChannelEntity channel : primaryChannels.values()) {
            MsgChannelTypeEnum channelType = MsgChannelTypeEnum.getByCode(channel.getChannelType());
            // 仅 Webhook 机器人可只凭组渠道外发；其它渠道没有收件地址，仍走渠道目标成员
            if (channelType == null || !channelType.isWebhook() || StrUtil.isBlank(channel.getAccountId())) {
                continue;
            }
            MsgDeliveryTarget target = new MsgDeliveryTarget();
            target.setChannelType(channelType);
            target.setAccountId(channel.getAccountId());
            target.setTargetType(MsgTargetTypeEnum.WEBHOOK);
            target.setGroupId(channel.getGroupId());
            targets.add(target);
        }
        return targets;
    }

    /**
     * 查询事件关联的启用通知组
     *
     * @param eventCode 事件编码
     * @return 通知组ID列表
     */
    private List<String> queryEnabledGroupIds(String eventCode) {
        if (StrUtil.isBlank(eventCode)) {
            return Collections.emptyList();
        }
        return msgEventGroupMapper.selectList(Wrappers.<MsgEventGroupEntity>lambdaQuery()
                        .eq(MsgEventGroupEntity::getEventCode, eventCode)
                        .eq(MsgEventGroupEntity::getStatus, MsgStatusEnum.ENABLED.getCode()))
                .stream()
                .map(MsgEventGroupEntity::getGroupId)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 查询组内启用的渠道目标成员
     *
     * @param groupIds 通知组ID列表
     * @return 渠道目标成员列表
     */
    private List<MsgGroupMemberEntity> queryEnabledTargetMembers(List<String> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            return Collections.emptyList();
        }
        return msgGroupMemberMapper.selectList(Wrappers.<MsgGroupMemberEntity>lambdaQuery()
                .in(MsgGroupMemberEntity::getGroupId, groupIds)
                .eq(MsgGroupMemberEntity::getMemberType, MsgMemberTypeEnum.TARGET.getCode())
                .eq(MsgGroupMemberEntity::getStatus, MsgStatusEnum.ENABLED.getCode()));
    }

    /**
     * 构建渠道目标的投递目标，自带渠道、账号与地址
     *
     * @param members 渠道目标成员列表
     * @return 投递目标列表
     */
    private List<MsgDeliveryTarget> buildTargetMemberTargets(List<MsgGroupMemberEntity> members) {
        if (CollUtil.isEmpty(members)) {
            return Collections.emptyList();
        }
        List<MsgDeliveryTarget> targets = new ArrayList<>(members.size());
        for (MsgGroupMemberEntity member : members) {
            MsgChannelTypeEnum channelType = MsgChannelTypeEnum.getByCode(member.getChannelType());
            if (channelType == null) {
                continue;
            }
            MsgDeliveryTarget target = new MsgDeliveryTarget();
            target.setChannelType(channelType);
            target.setAccountId(member.getAccountId());
            target.setTargetType(resolveTargetType(channelType));
            target.setTargetValue(member.getMemberValue());
            target.setGroupId(member.getGroupId());
            targets.add(target);
        }
        return targets;
    }

    /**
     * 按渠道类型判定渠道目标的目标类型
     *
     * @param channelType 渠道类型
     * @return 目标类型
     */
    private MsgTargetTypeEnum resolveTargetType(MsgChannelTypeEnum channelType) {
        if (MsgChannelTypeEnum.WECHAT == channelType || channelType.isWebhook()) {
            return MsgTargetTypeEnum.WEBHOOK;
        }
        return MsgTargetTypeEnum.CONTACT;
    }

    /**
     * 目标去重：同渠道 + 同账号 + 同目标地址只保留一条
     *
     * @param targets 原始目标列表
     * @return 去重后的目标列表
     */
    private List<MsgDeliveryTarget> distinctTargets(List<MsgDeliveryTarget> targets) {
        Map<String, MsgDeliveryTarget> distinct = new LinkedHashMap<>();
        for (MsgDeliveryTarget target : targets) {
            distinct.putIfAbsent(buildUniqueKey(target), target);
        }
        return new ArrayList<>(distinct.values());
    }

    /**
     * 构建去重键，地址为空时用账号ID兜底，同一机器人账号跨组只投递一次
     *
     * @param target 投递目标
     * @return 去重键
     */
    private String buildUniqueKey(MsgDeliveryTarget target) {
        String targetValue = StrUtil.isBlank(target.getTargetValue())
                ? MsgConstants.MISSING_TARGET_HASH_PREFIX + StrUtil.blankToDefault(target.getAccountId(),
                        StrUtil.blankToDefault(target.getGroupId(), StrUtil.EMPTY))
                : target.getTargetValue();
        return target.getChannelType().getCode()
                + MsgConstants.TARGET_HASH_SEPARATOR + StrUtil.blankToDefault(target.getAccountId(), StrUtil.EMPTY)
                + MsgConstants.TARGET_HASH_SEPARATOR + targetValue;
    }
}
