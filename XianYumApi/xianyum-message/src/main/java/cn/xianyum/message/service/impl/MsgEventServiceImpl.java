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
import cn.xianyum.message.dao.MsgTemplateMapper;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgEventGroupEntity;
import cn.xianyum.message.entity.po.MsgNotifyGroupEntity;
import cn.xianyum.message.entity.po.MsgTemplateEntity;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MsgEventServiceImpl implements MsgEventService {

    @Autowired
    private MsgEventMapper msgEventMapper;

    @Autowired
    private MsgTemplateMapper msgTemplateMapper;

    @Autowired
    private MsgEventGroupMapper msgEventGroupMapper;

    @Autowired
    private MsgNotifyGroupMapper msgNotifyGroupMapper;

    @Autowired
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
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(String[] ids) {
        if (ids == null || ids.length == 0) {
            throw new SoException("id不能为空");
        }
        List<String> eventCodes = new ArrayList<>(ids.length);
        for (String id : ids) {
            MsgEventEntity old = msgEventMapper.selectById(id);
            if (old == null) {
                continue;
            }
            Long templateCount = msgTemplateMapper.selectCount(Wrappers.<MsgTemplateEntity>lambdaQuery()
                    .eq(MsgTemplateEntity::getEventCode, old.getEventCode()));
            if (templateCount != null && templateCount > 0) {
                throw new SoException("事件已被模板引用，禁止删除");
            }
            Long groupCount = msgEventGroupMapper.selectCount(Wrappers.<MsgEventGroupEntity>lambdaQuery()
                    .eq(MsgEventGroupEntity::getEventCode, old.getEventCode()));
            if (groupCount != null && groupCount > 0) {
                throw new SoException("事件已被通知组绑定，禁止删除");
            }
            eventCodes.add(old.getEventCode());
        }
        msgEventMapper.deleteByIds(Arrays.asList(ids));
        eventCodes.forEach(msgConfigCache::evictEvent);
    }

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
        if (StrUtil.isNotBlank(request.getDefaultJumpPath()) && !isAbsoluteUrl(request.getDefaultJumpPath())) {
            throw new SoException("通用跳转只允许绝对地址，相对路由请填 uniapp/PC 端");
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
                if (item == null || StrUtil.isBlank(item.getString("name"))) {
                    throw new SoException("变量定义第" + (i + 1) + "项缺少 name");
                }
            }
        }
        if (request.getAllowBroadcast() != null && MsgAllowBroadcastEnum.getByCode(request.getAllowBroadcast()) == null) {
            throw new SoException("是否允许广播只能为0或1");
        }
        if (request.getStatus() != null && MsgStatusEnum.getByCode(request.getStatus()) == null) {
            throw new SoException("状态只能为0或1");
        }
    }

    private boolean isAbsoluteUrl(String url) {
        return url.startsWith(MsgConstants.HTTP_PREFIX) || url.startsWith(MsgConstants.HTTPS_PREFIX);
    }
}
