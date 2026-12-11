package cn.xianyum.message.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgEventGroupMapper;
import cn.xianyum.message.dao.MsgGroupMemberMapper;
import cn.xianyum.message.entity.po.MsgEventGroupEntity;
import cn.xianyum.message.entity.po.MsgGroupMemberEntity;
import cn.xianyum.message.entity.vo.MsgDeliveryTarget;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgMemberTypeEnum;
import cn.xianyum.message.enums.MsgStatusEnum;
import cn.xianyum.message.enums.MsgTargetTypeEnum;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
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
 * <p>外发目标只来自通知组里的渠道目标（TARGET）：人员成员（USER/ROLE/ALL）只产生站内信，
 * 不按用户档案地址外发，避免绑定渠道后被误群发。定向与广播的外发目标来源一致。</p>
 */
@Component
public class MsgDeliveryTargetBuilder {

    @Autowired
    private MsgEventGroupMapper msgEventGroupMapper;

    @Autowired
    private MsgGroupMemberMapper msgGroupMemberMapper;

    /**
     * 构建事件关联通知组中的渠道目标
     *
     * @param eventCode 事件编码
     * @return 去重后的投递目标列表，无渠道目标时返回空列表
     */
    public List<MsgDeliveryTarget> build(String eventCode) {
        List<String> groupIds = queryEnabledGroupIds(eventCode);
        return distinctTargets(buildTargetMemberTargets(queryEnabledTargetMembers(groupIds)));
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
        if (MsgChannelTypeEnum.WECHAT == channelType
                || MsgChannelTypeEnum.DD_WEBHOOK == channelType
                || MsgChannelTypeEnum.FS_WEBHOOK == channelType
                || MsgChannelTypeEnum.WECHAT_WEBHOOK == channelType
                || MsgChannelTypeEnum.CUSTOM_WEBHOOK == channelType) {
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
     * 构建去重键，地址为空时用组ID兜底，避免把不同组的缺失目标合并
     *
     * @param target 投递目标
     * @return 去重键
     */
    private String buildUniqueKey(MsgDeliveryTarget target) {
        String targetValue = StrUtil.isBlank(target.getTargetValue())
                ? MsgConstants.MISSING_TARGET_HASH_PREFIX + StrUtil.blankToDefault(target.getGroupId(), StrUtil.EMPTY)
                : target.getTargetValue();
        return target.getChannelType().getCode()
                + MsgConstants.TARGET_HASH_SEPARATOR + StrUtil.blankToDefault(target.getAccountId(), StrUtil.EMPTY)
                + MsgConstants.TARGET_HASH_SEPARATOR + targetValue;
    }
}
