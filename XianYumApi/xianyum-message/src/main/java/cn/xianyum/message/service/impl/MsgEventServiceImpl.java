package cn.xianyum.message.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.IdGeneratorUtil;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgEventGroupMapper;
import cn.xianyum.message.dao.MsgEventMapper;
import cn.xianyum.message.dao.MsgNotifyGroupMapper;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgEventGroupEntity;
import cn.xianyum.message.entity.po.MsgNotifyGroupEntity;
import cn.xianyum.message.entity.request.MsgEventRequest;
import cn.xianyum.message.entity.response.MsgEventResponse;
import cn.xianyum.message.enums.MsgAllowBroadcastEnum;
import cn.xianyum.message.enums.MsgStatusEnum;
import cn.xianyum.message.infra.cache.MsgConfigCache;
import cn.xianyum.message.service.MsgEventService;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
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
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 消息事件定义服务实现
 *
 * <p>维护事件编码、模板、变量定义与启用状态，变更后清理事件配置缓存。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Service
@Slf4j
public class MsgEventServiceImpl implements MsgEventService {

    @Resource
    private MsgEventMapper msgEventMapper;

    @Resource
    private MsgEventGroupMapper msgEventGroupMapper;

    @Resource
    private MsgNotifyGroupMapper msgNotifyGroupMapper;

    @Resource
    private MsgConfigCache msgConfigCache;

    @Override
    public PageResponse<MsgEventResponse> getPage(MsgEventRequest request) {
        Page<MsgEventEntity> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<MsgEventEntity> queryWrapper = Wrappers.<MsgEventEntity>lambdaQuery()
                .like(StrUtil.isNotBlank(request.getEventCode()), MsgEventEntity::getEventCode, request.getEventCode())
                .like(StrUtil.isNotBlank(request.getEventName()), MsgEventEntity::getEventName, request.getEventName())
                .eq(StrUtil.isNotBlank(request.getBizType()), MsgEventEntity::getBizType, request.getBizType())
                .eq(request.getAllowBroadcast() != null, MsgEventEntity::getAllowBroadcast, request.getAllowBroadcast())
                .eq(request.getStatus() != null, MsgEventEntity::getStatus, request.getStatus())
                .orderByDesc(MsgEventEntity::getId);
        IPage<MsgEventEntity> pageResult = msgEventMapper.selectPage(page, queryWrapper);
        PageResponse<MsgEventResponse> response = PageResponse.of(pageResult, MsgEventResponse.class);
        fillEventGroups(response.getDataList());
        return response;
    }

    @Override
    public MsgEventResponse getById(String id) {
        if (StrUtil.isBlank(id)) {
            throw new SoException("id不能为空");
        }
        MsgEventEntity entity = msgEventMapper.selectById(id);
        if (entity == null) {
            throw new SoException("事件不存在");
        }
        MsgEventResponse response = BeanUtil.toBean(entity, MsgEventResponse.class);
        fillEventGroups(Collections.singletonList(response));
        return response;
    }

    /**
     * 为事件响应填充关联的通知组ID与名称
     *
     * @param responses 事件响应列表
     */
    private void fillEventGroups(List<MsgEventResponse> responses) {
        if (CollUtil.isEmpty(responses)) {
            return;
        }
        List<String> eventCodes = responses.stream()
                .map(MsgEventResponse::getEventCode)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(eventCodes)) {
            responses.forEach(item -> {
                item.setGroupIds(Collections.emptyList());
                item.setGroupNames(Collections.emptyList());
            });
            return;
        }
        List<MsgEventGroupEntity> bindings = msgEventGroupMapper.selectList(
                Wrappers.<MsgEventGroupEntity>lambdaQuery()
                        .in(MsgEventGroupEntity::getEventCode, eventCodes)
                        .eq(MsgEventGroupEntity::getStatus, MsgStatusEnum.ENABLED.getCode()));
        Map<String, List<String>> eventGroupMap = bindings.stream()
                .filter(item -> StrUtil.isNotBlank(item.getGroupId()))
                .collect(Collectors.groupingBy(MsgEventGroupEntity::getEventCode,
                        Collectors.mapping(MsgEventGroupEntity::getGroupId, Collectors.toList())));
        Set<String> groupIds = bindings.stream()
                .map(MsgEventGroupEntity::getGroupId)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        Map<String, String> groupNameMap = Collections.emptyMap();
        if (CollUtil.isNotEmpty(groupIds)) {
            groupNameMap = msgNotifyGroupMapper.selectBatchIds(groupIds).stream()
                    .filter(item -> StrUtil.isNotBlank(item.getGroupName()))
                    .collect(Collectors.toMap(MsgNotifyGroupEntity::getId, MsgNotifyGroupEntity::getGroupName,
                            (existing, replacement) -> existing));
        }
        for (MsgEventResponse response : responses) {
            List<String> ids = eventGroupMap.getOrDefault(response.getEventCode(), Collections.emptyList());
            response.setGroupIds(ids);
            response.setGroupNames(ids.stream()
                    .map(groupNameMap::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList()));
        }
    }

    @Override
    public Integer save(MsgEventRequest request) {
        validate(request);
        MsgEventEntity bean = BeanUtil.toBean(request, MsgEventEntity.class);
        bean.setId(IdGeneratorUtil.nextIdStr());
        int count;
        try {
            count = msgEventMapper.insert(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("事件编码已存在");
        }
        msgConfigCache.evictEvent(bean.getEventCode());
        if (count <= 0) {
            throw new SoException("保存失败");
        }
        return count;
    }

    @Override
    public Integer update(MsgEventRequest request) {
        if (StrUtil.isBlank(request.getId())) {
            throw new SoException("id不能为空");
        }
        validate(request);
        MsgEventEntity old = msgEventMapper.selectById(request.getId());
        if (old == null) {
            throw new SoException("事件不存在");
        }
        MsgEventEntity bean = BeanUtil.toBean(request, MsgEventEntity.class);
        int count;
        try {
            count = msgEventMapper.updateById(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("事件编码已存在");
        }
        msgConfigCache.evictEvent(old.getEventCode());
        if (!old.getEventCode().equals(request.getEventCode())) {
            msgConfigCache.evictEvent(request.getEventCode());
        }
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
        List<MsgEventEntity> events = msgEventMapper.selectBatchIds(idList);
        if (CollUtil.isEmpty(events)) {
            return;
        }
        List<String> eventCodes = events.stream()
                .map(MsgEventEntity::getEventCode)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(eventCodes)) {
            Long groupCount = msgEventGroupMapper.selectCount(Wrappers.<MsgEventGroupEntity>lambdaQuery()
                    .in(MsgEventGroupEntity::getEventCode, eventCodes));
            if (groupCount != null && groupCount > 0) {
                throw new SoException("事件已被通知组绑定，禁止删除");
            }
        }
        msgEventMapper.deleteByIds(idList);
        eventCodes.forEach(msgConfigCache::evictEvent);
    }

    /**
     * 校验事件定义：编码格式、模板必填项、跳转地址、变量定义与枚举合法性
     *
     * @param request 事件请求
     */
    private void validate(MsgEventRequest request) {
        if (StrUtil.isBlank(request.getEventCode())) {
            throw new SoException("事件编码不能为空");
        }
        if (!MsgConstants.UPPER_CODE_PATTERN.matcher(request.getEventCode()).matches()) {
            throw new SoException("事件编码必须为2-64位大写字母、数字或下划线");
        }
        if (StrUtil.isBlank(request.getEventName())) {
            throw new SoException("事件名称不能为空");
        }
        if (StrUtil.isBlank(request.getDefaultTitle())) {
            throw new SoException("默认标题不能为空");
        }
        if (StrUtil.isBlank(request.getDefaultContent())) {
            throw new SoException("默认正文不能为空");
        }
        if (StrUtil.isNotBlank(request.getDefaultJumpPath()) && !isAbsoluteUrl(request.getDefaultJumpPath())
                && !MsgConstants.JUMP_VARIABLE_PREFIX_PATTERN.matcher(request.getDefaultJumpPath()).find()) {
            throw new SoException("通用跳转只允许绝对地址，或以 {变量} 提供完整地址；相对路由请填 uniapp/PC 端");
        }
        if (StrUtil.isNotBlank(request.getVariableSchema())) {
            JSONArray array;
            try {
                array = JSON.parseArray(request.getVariableSchema());
            } catch (Exception e) {
                throw new SoException("变量定义必须是合法的JSON数组");
            }
            if (array == null) {
                throw new SoException("变量定义必须是合法的JSON数组");
            }
            for (int i = 0; i < array.size(); i++) {
                JSONObject item = array.getJSONObject(i);
                if (item == null || StrUtil.isBlank(item.getString(MsgConstants.VARIABLE_SCHEMA_NAME_KEY))) {
                    throw new SoException("变量定义第" + (i + 1) + "项缺少 name");
                }
            }
        }
        if (request.getAllowBroadcast() != null) {
            MsgAllowBroadcastEnum.require(request.getAllowBroadcast());
        }
        if (request.getStatus() != null) {
            MsgStatusEnum.require(request.getStatus());
        }
    }

    /**
     * 判断地址是否为 http/https 绝对地址
     *
     * @param url 待判断地址
     * @return true 表示绝对地址
     */
    private boolean isAbsoluteUrl(String url) {
        return url.startsWith(MsgConstants.HTTP_PREFIX) || url.startsWith(MsgConstants.HTTPS_PREFIX);
    }
}
