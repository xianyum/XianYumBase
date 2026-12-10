package cn.xianyum.message.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.service.UserQueryService;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgEventGroupMapper;
import cn.xianyum.message.dao.MsgGroupMemberMapper;
import cn.xianyum.message.entity.po.MsgEventGroupEntity;
import cn.xianyum.message.entity.po.MsgGroupMemberEntity;
import cn.xianyum.message.entity.vo.MsgRecipientResult;
import cn.xianyum.message.enums.MsgMemberTypeEnum;
import cn.xianyum.message.enums.MsgStatusEnum;
import cn.xianyum.message.service.MsgRecipientResolver;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 收件人解析服务实现
 */
@Service
public class MsgRecipientResolverImpl implements MsgRecipientResolver {

    @Autowired
    private MsgEventGroupMapper msgEventGroupMapper;

    @Autowired
    private MsgGroupMemberMapper msgGroupMemberMapper;

    @Autowired
    private UserQueryService userQueryService;

    @Override
    public MsgRecipientResult resolve(String eventCode, List<String> explicitUserIds) {
        MsgRecipientResult result = new MsgRecipientResult();
        if (CollUtil.isNotEmpty(explicitUserIds)) {
            List<String> userIds = distinctUserIds(explicitUserIds);
            checkLimit(userIds);
            result.setUserIds(userIds);
            return result;
        }
        List<MsgEventGroupEntity> relations = msgEventGroupMapper.selectList(Wrappers.<MsgEventGroupEntity>lambdaQuery()
                .eq(MsgEventGroupEntity::getEventCode, eventCode)
                .eq(MsgEventGroupEntity::getStatus, MsgStatusEnum.ENABLED.getCode()));
        List<String> groupIds = relations.stream()
                .map(MsgEventGroupEntity::getGroupId)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        result.setGroupIds(groupIds);
        if (groupIds.isEmpty()) {
            return result;
        }
        result.setGroupExists(true);
        List<MsgGroupMemberEntity> members = msgGroupMemberMapper.selectList(Wrappers.<MsgGroupMemberEntity>lambdaQuery()
                .in(MsgGroupMemberEntity::getGroupId, groupIds)
                .eq(MsgGroupMemberEntity::getStatus, MsgStatusEnum.ENABLED.getCode())
                .orderByAsc(MsgGroupMemberEntity::getId));
        LinkedHashSet<String> userIds = new LinkedHashSet<>();
        List<MsgGroupMemberEntity> targetMembers = new ArrayList<>();
        for (MsgGroupMemberEntity member : members) {
            String memberType = member.getMemberType();
            if (MsgMemberTypeEnum.USER.getCode().equals(memberType)) {
                if (StrUtil.isNotBlank(member.getMemberValue())) {
                    userIds.add(member.getMemberValue());
                }
            } else if (MsgMemberTypeEnum.ROLE.getCode().equals(memberType)) {
                userIds.addAll(userQueryService.selectUserIdsByRoleId(parseRoleId(member.getMemberValue())));
            } else if (MsgMemberTypeEnum.ALL.getCode().equals(memberType)) {
                userIds.addAll(userQueryService.selectAllEnabledUserIds());
            } else if (MsgMemberTypeEnum.TARGET.getCode().equals(memberType)) {
                targetMembers.add(member);
            }
        }
        List<String> resolvedUserIds = distinctUserIds(new ArrayList<>(userIds));
        checkLimit(resolvedUserIds);
        result.setUserIds(resolvedUserIds);
        result.setTargetMembers(targetMembers);
        return result;
    }

    private List<String> distinctUserIds(List<String> userIds) {
        return userIds.stream()
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }

    private Long parseRoleId(String memberValue) {
        try {
            return Long.valueOf(memberValue);
        } catch (NumberFormatException e) {
            throw new SoException("角色ID不合法:" + memberValue);
        }
    }

    private void checkLimit(List<String> userIds) {
        if (userIds.size() > MsgConstants.MAX_RECIPIENTS) {
            throw new SoException("单次收件人超过1000，请改用广播");
        }
    }
}
