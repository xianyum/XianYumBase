package cn.xianyum.message.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.enums.SystemConstantKeyEnum;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.IdGeneratorUtil;
import cn.xianyum.common.utils.SystemConstantUtils;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgChannelAccountMapper;
import cn.xianyum.message.dao.MsgEventGroupMapper;
import cn.xianyum.message.dao.MsgEventMapper;
import cn.xianyum.message.dao.MsgGroupChannelMapper;
import cn.xianyum.message.dao.MsgGroupMemberMapper;
import cn.xianyum.message.dao.MsgNotifyGroupMapper;
import cn.xianyum.message.entity.po.MsgChannelAccountEntity;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgEventGroupEntity;
import cn.xianyum.message.entity.po.MsgGroupChannelEntity;
import cn.xianyum.message.entity.po.MsgGroupMemberEntity;
import cn.xianyum.message.entity.po.MsgNotifyGroupEntity;
import cn.xianyum.message.entity.request.MsgEventGroupRequest;
import cn.xianyum.message.entity.request.MsgGroupChannelRequest;
import cn.xianyum.message.entity.request.MsgGroupMemberRequest;
import cn.xianyum.message.entity.request.MsgNotifyGroupRequest;
import cn.xianyum.message.entity.response.MsgEventGroupResponse;
import cn.xianyum.message.entity.response.MsgGroupChannelResponse;
import cn.xianyum.message.entity.response.MsgGroupMemberResponse;
import cn.xianyum.message.entity.response.MsgNotifyGroupResponse;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgMemberTypeEnum;
import cn.xianyum.message.infra.cache.MsgConfigCache;
import cn.xianyum.message.service.MsgNotifyGroupService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通知组服务实现
 *
 * <p>维护通知组、成员、组渠道与事件绑定，写操作后清理通知组配置缓存。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Service
@Slf4j
public class MsgNotifyGroupServiceImpl implements MsgNotifyGroupService {

    @Resource
    private MsgNotifyGroupMapper msgNotifyGroupMapper;

    @Resource
    private MsgGroupMemberMapper msgGroupMemberMapper;

    @Resource
    private MsgGroupChannelMapper msgGroupChannelMapper;

    @Resource
    private MsgEventGroupMapper msgEventGroupMapper;

    @Resource
    private MsgEventMapper msgEventMapper;

    @Resource
    private MsgChannelAccountMapper msgChannelAccountMapper;

    @Resource
    private MsgConfigCache msgConfigCache;

    @Override
    public PageResponse<MsgNotifyGroupResponse> getPage(MsgNotifyGroupRequest request) {
        Page<MsgNotifyGroupEntity> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<MsgNotifyGroupEntity> queryWrapper = Wrappers.<MsgNotifyGroupEntity>lambdaQuery()
                .like(StrUtil.isNotBlank(request.getGroupCode()), MsgNotifyGroupEntity::getGroupCode, request.getGroupCode())
                .like(StrUtil.isNotBlank(request.getGroupName()), MsgNotifyGroupEntity::getGroupName, request.getGroupName())
                .eq(request.getStatus() != null, MsgNotifyGroupEntity::getStatus, request.getStatus())
                .orderByDesc(MsgNotifyGroupEntity::getId);
        IPage<MsgNotifyGroupEntity> pageResult = msgNotifyGroupMapper.selectPage(page, queryWrapper);
        PageResponse<MsgNotifyGroupResponse> response = PageResponse.of(pageResult, MsgNotifyGroupResponse.class);
        fillListStats(response.getDataList());
        return response;
    }

    /**
     * 为分页列表批量填充成员数、渠道列表与事件引用数，避免前端逐组调用明细接口
     *
     * @param responses 当前页通知组列表
     */
    private void fillListStats(List<MsgNotifyGroupResponse> responses) {
        if (CollUtil.isEmpty(responses)) {
            return;
        }
        List<String> groupIds = responses.stream()
                .map(MsgNotifyGroupResponse::getId)
                .collect(Collectors.toList());
        List<MsgGroupMemberEntity> members = msgGroupMemberMapper.selectList(Wrappers.<MsgGroupMemberEntity>lambdaQuery()
                .select(MsgGroupMemberEntity::getGroupId)
                .in(MsgGroupMemberEntity::getGroupId, groupIds));
        Map<String, Long> memberCountMap = members.stream()
                .collect(Collectors.groupingBy(MsgGroupMemberEntity::getGroupId, Collectors.counting()));
        List<MsgGroupChannelEntity> channels = msgGroupChannelMapper.selectList(Wrappers.<MsgGroupChannelEntity>lambdaQuery()
                .in(MsgGroupChannelEntity::getGroupId, groupIds));
        Map<String, List<MsgGroupChannelResponse>> channelMap = channels.stream()
                .collect(Collectors.groupingBy(MsgGroupChannelEntity::getGroupId,
                        Collectors.mapping(item -> BeanUtil.toBean(item, MsgGroupChannelResponse.class), Collectors.toList())));
        List<MsgEventGroupEntity> bindings = msgEventGroupMapper.selectList(Wrappers.<MsgEventGroupEntity>lambdaQuery()
                .select(MsgEventGroupEntity::getGroupId)
                .in(MsgEventGroupEntity::getGroupId, groupIds));
        Map<String, Long> eventCountMap = bindings.stream()
                .collect(Collectors.groupingBy(MsgEventGroupEntity::getGroupId, Collectors.counting()));
        responses.forEach(item -> {
            item.setMemberCount(memberCountMap.getOrDefault(item.getId(), 0L).intValue());
            item.setChannels(channelMap.getOrDefault(item.getId(), Collections.emptyList()));
            item.setEventCount(eventCountMap.getOrDefault(item.getId(), 0L).intValue());
        });
    }

    @Override
    public MsgNotifyGroupResponse getById(String id) {
        if (StrUtil.isBlank(id)) {
            throw new SoException("id不能为空");
        }
        MsgNotifyGroupEntity entity = msgNotifyGroupMapper.selectById(id);
        return BeanUtil.toBean(entity, MsgNotifyGroupResponse.class);
    }

    @Override
    public Integer save(MsgNotifyGroupRequest request) {
        validateGroup(request);
        MsgNotifyGroupEntity bean = BeanUtil.toBean(request, MsgNotifyGroupEntity.class);
        bean.setId(IdGeneratorUtil.nextIdStr());
        int count;
        try {
            count = msgNotifyGroupMapper.insert(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("通知组编码已存在");
        }
        msgConfigCache.evictGroup(bean.getId());
        if (count <= 0) {
            throw new SoException("保存失败");
        }
        return count;
    }

    @Override
    public Integer update(MsgNotifyGroupRequest request) {
        if (StrUtil.isBlank(request.getId())) {
            throw new SoException("id不能为空");
        }
        validateGroup(request);
        if (msgNotifyGroupMapper.selectById(request.getId()) == null) {
            throw new SoException("通知组不存在");
        }
        MsgNotifyGroupEntity bean = BeanUtil.toBean(request, MsgNotifyGroupEntity.class);
        int count;
        try {
            count = msgNotifyGroupMapper.updateById(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("通知组编码已存在");
        }
        msgConfigCache.evictGroup(request.getId());
        if (count <= 0) {
            throw new SoException("修改失败");
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(String[] ids) {
        if (ids == null || ids.length == 0) {
            throw new SoException("id不能为空");
        }
        List<String> idList = Arrays.asList(ids);
        Long eventCount = msgEventGroupMapper.selectCount(Wrappers.<MsgEventGroupEntity>lambdaQuery()
                .in(MsgEventGroupEntity::getGroupId, idList));
        if (eventCount != null && eventCount > 0) {
            throw new SoException("通知组已被事件绑定，禁止删除");
        }
        msgGroupMemberMapper.delete(Wrappers.<MsgGroupMemberEntity>lambdaQuery()
                .in(MsgGroupMemberEntity::getGroupId, idList));
        msgGroupChannelMapper.delete(Wrappers.<MsgGroupChannelEntity>lambdaQuery()
                .in(MsgGroupChannelEntity::getGroupId, idList));
        msgNotifyGroupMapper.deleteByIds(idList);
        idList.forEach(msgConfigCache::evictGroup);
    }

    @Override
    public List<MsgGroupMemberResponse> getMemberList(String groupId) {
        if (StrUtil.isBlank(groupId)) {
            throw new SoException("groupId不能为空");
        }
        List<MsgGroupMemberEntity> list = msgGroupMemberMapper.selectList(Wrappers.<MsgGroupMemberEntity>lambdaQuery()
                .eq(MsgGroupMemberEntity::getGroupId, groupId)
                .orderByDesc(MsgGroupMemberEntity::getId));
        return BeanUtil.copyToList(list, MsgGroupMemberResponse.class);
    }

    @Override
    public Integer saveMember(MsgGroupMemberRequest request) {
        validateMember(request);
        MsgGroupMemberEntity bean = BeanUtil.toBean(request, MsgGroupMemberEntity.class);
        bean.setId(IdGeneratorUtil.nextIdStr());
        int count;
        try {
            count = msgGroupMemberMapper.insert(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("通知组成员已存在");
        }
        msgConfigCache.evictGroup(request.getGroupId());
        if (count <= 0) {
            throw new SoException("保存失败");
        }
        return count;
    }

    @Override
    public Integer updateMember(MsgGroupMemberRequest request) {
        if (StrUtil.isBlank(request.getId())) {
            throw new SoException("id不能为空");
        }
        validateMember(request);
        MsgGroupMemberEntity old = msgGroupMemberMapper.selectById(request.getId());
        MsgGroupMemberEntity bean = BeanUtil.toBean(request, MsgGroupMemberEntity.class);
        int count = msgGroupMemberMapper.updateById(bean);
        if (old != null) {
            msgConfigCache.evictGroup(old.getGroupId());
        }
        if (!request.getGroupId().equals(old == null ? null : old.getGroupId())) {
            msgConfigCache.evictGroup(request.getGroupId());
        }
        if (count <= 0) {
            throw new SoException("修改失败");
        }
        return count;
    }

    @Override
    public void deleteMember(String[] ids) {
        if (ids == null || ids.length == 0) {
            throw new SoException("id不能为空");
        }
        List<MsgGroupMemberEntity> list = msgGroupMemberMapper.selectBatchIds(Arrays.asList(ids));
        msgGroupMemberMapper.deleteByIds(Arrays.asList(ids));
        list.stream().map(MsgGroupMemberEntity::getGroupId).distinct().forEach(msgConfigCache::evictGroup);
    }

    @Override
    public List<MsgGroupChannelResponse> getChannelList(String groupId) {
        if (StrUtil.isBlank(groupId)) {
            throw new SoException("groupId不能为空");
        }
        List<MsgGroupChannelEntity> list = msgGroupChannelMapper.selectList(Wrappers.<MsgGroupChannelEntity>lambdaQuery()
                .eq(MsgGroupChannelEntity::getGroupId, groupId)
                .orderByDesc(MsgGroupChannelEntity::getId));
        return BeanUtil.copyToList(list, MsgGroupChannelResponse.class);
    }

    @Override
    public Integer saveChannel(MsgGroupChannelRequest request) {
        validateGroupChannel(request);
        if (request.getPriority() == null) {
            request.setPriority(MsgConstants.DEFAULT_PRIORITY);
        }
        MsgGroupChannelEntity bean = BeanUtil.toBean(request, MsgGroupChannelEntity.class);
        bean.setId(IdGeneratorUtil.nextIdStr());
        int count;
        try {
            count = msgGroupChannelMapper.insert(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("该通知组已配置该渠道账号");
        }
        msgConfigCache.evictGroup(request.getGroupId());
        if (count <= 0) {
            throw new SoException("保存失败");
        }
        return count;
    }

    @Override
    public Integer updateChannel(MsgGroupChannelRequest request) {
        if (StrUtil.isBlank(request.getId())) {
            throw new SoException("id不能为空");
        }
        validateGroupChannel(request);
        if (request.getPriority() == null) {
            request.setPriority(MsgConstants.DEFAULT_PRIORITY);
        }
        MsgGroupChannelEntity old = msgGroupChannelMapper.selectById(request.getId());
        MsgGroupChannelEntity bean = BeanUtil.toBean(request, MsgGroupChannelEntity.class);
        int count;
        try {
            count = msgGroupChannelMapper.updateById(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("该通知组已配置该渠道账号");
        }
        if (old != null) {
            msgConfigCache.evictGroup(old.getGroupId());
        }
        if (!request.getGroupId().equals(old == null ? null : old.getGroupId())) {
            msgConfigCache.evictGroup(request.getGroupId());
        }
        if (count <= 0) {
            throw new SoException("修改失败");
        }
        return count;
    }

    @Override
    public void deleteChannel(String[] ids) {
        if (ids == null || ids.length == 0) {
            throw new SoException("id不能为空");
        }
        List<MsgGroupChannelEntity> list = msgGroupChannelMapper.selectBatchIds(Arrays.asList(ids));
        msgGroupChannelMapper.deleteByIds(Arrays.asList(ids));
        list.stream().map(MsgGroupChannelEntity::getGroupId).distinct().forEach(msgConfigCache::evictGroup);
    }

    @Override
    public List<MsgEventGroupResponse> getEventList(String groupId) {
        if (StrUtil.isBlank(groupId)) {
            throw new SoException("groupId不能为空");
        }
        List<MsgEventGroupEntity> list = msgEventGroupMapper.selectList(Wrappers.<MsgEventGroupEntity>lambdaQuery()
                .eq(MsgEventGroupEntity::getGroupId, groupId)
                .orderByDesc(MsgEventGroupEntity::getId));
        return BeanUtil.copyToList(list, MsgEventGroupResponse.class);
    }

    @Override
    public Integer saveEvent(MsgEventGroupRequest request) {
        validateEventGroup(request);
        MsgEventGroupEntity bean = BeanUtil.toBean(request, MsgEventGroupEntity.class);
        bean.setId(IdGeneratorUtil.nextIdStr());
        int count;
        try {
            count = msgEventGroupMapper.insert(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("该事件已绑定该通知组");
        }
        msgConfigCache.evictGroup(request.getGroupId());
        if (count <= 0) {
            throw new SoException("保存失败");
        }
        return count;
    }

    @Override
    public void deleteEvent(String[] ids) {
        if (ids == null || ids.length == 0) {
            throw new SoException("id不能为空");
        }
        List<MsgEventGroupEntity> list = msgEventGroupMapper.selectBatchIds(Arrays.asList(ids));
        msgEventGroupMapper.deleteByIds(Arrays.asList(ids));
        list.stream().map(MsgEventGroupEntity::getGroupId).distinct().forEach(msgConfigCache::evictGroup);
    }

    /**
     * 校验通知组必填项、编码格式、静默时段与限流配置
     *
     * @param request 通知组请求
     */
    private void validateGroup(MsgNotifyGroupRequest request) {
        if (StrUtil.isBlank(request.getGroupCode())) {
            throw new SoException("通知组编码不能为空");
        }
        if (!MsgConstants.UPPER_CODE_PATTERN.matcher(request.getGroupCode()).matches()) {
            throw new SoException("通知组编码必须为2-64位大写字母、数字或下划线");
        }
        if (StrUtil.isBlank(request.getGroupName())) {
            throw new SoException("通知组名称不能为空");
        }
        boolean hasSilentStart = request.getSilentStartTime() != null;
        boolean hasSilentEnd = request.getSilentEndTime() != null;
        if (hasSilentStart != hasSilentEnd) {
            throw new SoException("静默开始时间与结束时间必须同时填写或同时为空");
        }
        if (hasSilentStart && request.getSilentStartTime().equals(request.getSilentEndTime())) {
            throw new SoException("静默开始时间与结束时间不能相等");
        }
        boolean hasLimitCount = request.getRateLimitCount() != null;
        boolean hasLimitWindow = request.getRateLimitWindow() != null;
        if (hasLimitCount != hasLimitWindow) {
            throw new SoException("限流条数与限流窗口必须同时填写或同时为空");
        }
        if (hasLimitCount && (request.getRateLimitCount() <= 0 || request.getRateLimitWindow() <= 0)) {
            throw new SoException("限流条数与限流窗口必须大于0");
        }
    }

    /**
     * 校验通知组成员：按成员类型校验取值、渠道与账号配置
     *
     * @param request 通知组成员请求
     */
    private void validateMember(MsgGroupMemberRequest request) {
        requireGroup(request.getGroupId());
        MsgMemberTypeEnum memberType = MsgMemberTypeEnum.require(request.getMemberType());
        if (memberType == MsgMemberTypeEnum.USER || memberType == MsgMemberTypeEnum.ROLE) {
            if (StrUtil.isBlank(request.getMemberValue())) {
                throw new SoException("成员值不能为空");
            }
            if (StrUtil.isNotBlank(request.getChannelType()) || StrUtil.isNotBlank(request.getAccountId())) {
                throw new SoException("用户/角色成员无需配置渠道与账号");
            }
        } else if (memberType == MsgMemberTypeEnum.ALL) {
            if (StrUtil.isNotBlank(request.getChannelType()) || StrUtil.isNotBlank(request.getAccountId())) {
                throw new SoException("全员成员无需配置渠道与账号");
            }
            request.setMemberValue(MsgMemberTypeEnum.ALL.getCode());
        } else if (memberType == MsgMemberTypeEnum.DEPT) {
            throw new SoException("部门成员暂未支持");
        } else if (memberType == MsgMemberTypeEnum.TARGET) {
            MsgChannelTypeEnum channelType = MsgChannelTypeEnum.require(request.getChannelType());
            // Webhook 渠道的地址可由账号配置提供，绑定账号时目标地址允许为空
            boolean webhookWithAccount = channelType.isWebhook() && StrUtil.isNotBlank(request.getAccountId());
            if (StrUtil.isBlank(request.getMemberValue()) && !webhookWithAccount) {
                throw new SoException(channelType.isWebhook() ? "Webhook目标地址不能为空" : "目标地址不能为空");
            }
            // 是否必须绑定账号统一由系统常量 message_account_required_channels 管控
            if (isAccountRequired(channelType)) {
                if (StrUtil.isBlank(request.getAccountId())) {
                    throw new SoException("目标渠道账号不能为空");
                }
                validateChannelAccount(request.getAccountId(), channelType);
            } else if (StrUtil.isNotBlank(request.getAccountId())) {
                validateChannelAccount(request.getAccountId(), channelType);
            }
        }
    }

    /**
     * 校验渠道账号存在且与渠道类型一致
     *
     * @param accountId   渠道账号ID
     * @param channelType 渠道类型
     */
    private void validateChannelAccount(String accountId, MsgChannelTypeEnum channelType) {
        MsgChannelAccountEntity account = msgChannelAccountMapper.selectById(accountId);
        if (account == null) {
            throw new SoException("渠道账号不存在");
        }
        if (!channelType.getCode().equals(account.getChannelType())) {
            throw new SoException("渠道类型与账号不一致");
        }
    }

    /**
     * 校验组渠道配置：通知组、渠道类型与渠道账号必须匹配
     *
     * @param request 组渠道请求
     */
    private void validateGroupChannel(MsgGroupChannelRequest request) {
        requireGroup(request.getGroupId());
        MsgChannelTypeEnum channelType = MsgChannelTypeEnum.require(request.getChannelType());
        if (StrUtil.isBlank(request.getAccountId())) {
            throw new SoException("渠道账号不能为空");
        }
        MsgChannelAccountEntity account = msgChannelAccountMapper.selectById(request.getAccountId());
        if (account == null) {
            throw new SoException("渠道账号不存在");
        }
        if (!channelType.getCode().equals(account.getChannelType())) {
            throw new SoException("渠道类型与账号不一致");
        }
    }

    /**
     * 校验事件绑定：事件必须存在，通知组必须存在
     *
     * @param request 事件绑定请求
     */
    private void validateEventGroup(MsgEventGroupRequest request) {
        if (StrUtil.isBlank(request.getEventCode())) {
            throw new SoException("事件编码不能为空");
        }
        Long eventCount = msgEventMapper.selectCount(Wrappers.<MsgEventEntity>lambdaQuery()
                .eq(MsgEventEntity::getEventCode, request.getEventCode()));
        if (eventCount == null || eventCount == 0) {
            throw new SoException("事件不存在");
        }
        requireGroup(request.getGroupId());
    }

    /**
     * 获取通知组，不存在时抛出异常
     *
     * @param groupId 通知组ID
     * @return 通知组实体
     */
    private MsgNotifyGroupEntity requireGroup(String groupId) {
        if (StrUtil.isBlank(groupId)) {
            throw new SoException("groupId不能为空");
        }
        MsgNotifyGroupEntity group = msgNotifyGroupMapper.selectById(groupId);
        if (group == null) {
            throw new SoException("通知组不存在");
        }
        return group;
    }

    /**
     * 判断渠道类型是否必须绑定渠道账号
     *
     * <p>渠道清单只来自系统常量 message_account_required_channels（逗号分隔），
     * 常量未配置时不强制任何渠道绑定账号，代码内不再保留默认清单。</p>
     *
     * @param channelType 渠道类型
     * @return true 表示必须绑定渠道账号
     */
    private boolean isAccountRequired(MsgChannelTypeEnum channelType) {
        String configured = SystemConstantUtils.getValueByKey(SystemConstantKeyEnum.MESSAGE_ACCOUNT_REQUIRED_CHANNELS);
        if (StrUtil.isBlank(configured)) {
            return false;
        }
        List<String> channels = StrUtil.splitTrim(configured, MsgConstants.CONSTANT_VALUE_SEPARATOR);
        return channels.contains(channelType.getCode());
    }
}
