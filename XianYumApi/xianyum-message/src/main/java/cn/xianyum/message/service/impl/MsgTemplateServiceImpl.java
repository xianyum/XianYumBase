package cn.xianyum.message.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.IdGeneratorUtil;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgEventMapper;
import cn.xianyum.message.dao.MsgTemplateMapper;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgTemplateEntity;
import cn.xianyum.message.entity.request.MsgTemplateRequest;
import cn.xianyum.message.entity.response.MsgTemplateResponse;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgContentFormatEnum;
import cn.xianyum.message.service.MsgTemplateService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
@Slf4j
public class MsgTemplateServiceImpl implements MsgTemplateService {

    @Autowired
    private MsgTemplateMapper msgTemplateMapper;

    @Autowired
    private MsgEventMapper msgEventMapper;

    @Override
    public PageResponse<MsgTemplateResponse> getPage(MsgTemplateRequest request) {
        Page<MsgTemplateEntity> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<MsgTemplateEntity> queryWrapper = Wrappers.<MsgTemplateEntity>lambdaQuery()
                .like(StrUtil.isNotBlank(request.getEventCode()), MsgTemplateEntity::getEventCode, request.getEventCode())
                .eq(StrUtil.isNotBlank(request.getChannelType()), MsgTemplateEntity::getChannelType, request.getChannelType())
                .eq(StrUtil.isNotBlank(request.getContentFormat()), MsgTemplateEntity::getContentFormat, request.getContentFormat())
                .eq(request.getStatus() != null, MsgTemplateEntity::getStatus, request.getStatus())
                .orderByDesc(MsgTemplateEntity::getId);
        IPage<MsgTemplateEntity> pageResult = msgTemplateMapper.selectPage(page, queryWrapper);
        return PageResponse.of(pageResult, MsgTemplateResponse.class);
    }

    @Override
    public MsgTemplateResponse getById(String id) {
        if (StrUtil.isBlank(id)) {
            throw new SoException("id不能为空");
        }
        MsgTemplateEntity entity = msgTemplateMapper.selectById(id);
        return BeanUtil.toBean(entity, MsgTemplateResponse.class);
    }

    @Override
    public Integer save(MsgTemplateRequest request) {
        validate(request);
        MsgTemplateEntity bean = BeanUtil.toBean(request, MsgTemplateEntity.class);
        bean.setId(IdGeneratorUtil.nextIdStr());
        try {
            return msgTemplateMapper.insert(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("该事件在该渠道下的模板已存在");
        }
    }

    @Override
    public Integer update(MsgTemplateRequest request) {
        if (StrUtil.isBlank(request.getId())) {
            throw new SoException("id不能为空");
        }
        validate(request);
        MsgTemplateEntity bean = BeanUtil.toBean(request, MsgTemplateEntity.class);
        try {
            return msgTemplateMapper.updateById(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("该事件在该渠道下的模板已存在");
        }
    }

    @Override
    public void deleteById(String[] ids) {
        if (ids == null || ids.length == 0) {
            throw new SoException("id不能为空");
        }
        msgTemplateMapper.deleteByIds(Arrays.asList(ids));
    }

    private void validate(MsgTemplateRequest request) {
        if (StrUtil.isBlank(request.getEventCode())) {
            throw new SoException("事件编码不能为空");
        }
        Long eventCount = msgEventMapper.selectCount(Wrappers.<MsgEventEntity>lambdaQuery()
                .eq(MsgEventEntity::getEventCode, request.getEventCode()));
        if (eventCount == null || eventCount == 0) {
            throw new SoException("事件不存在");
        }
        if (StrUtil.isBlank(request.getChannelType())) {
            throw new SoException("渠道类型不能为空");
        }
        MsgChannelTypeEnum channelType = findChannelType(request.getChannelType());
        if (channelType == null || channelType == MsgChannelTypeEnum.NONE) {
            throw new SoException("渠道类型不合法");
        }
        if (StrUtil.isNotBlank(request.getContentFormat()) && MsgContentFormatEnum.getByCode(request.getContentFormat()) == null) {
            throw new SoException("内容格式只允许 TEXT/HTML/MARKDOWN/JSON");
        }
        if (StrUtil.isNotBlank(request.getJumpPathTemplate())
                && !request.getJumpPathTemplate().startsWith(MsgConstants.HTTP_PREFIX)
                && !request.getJumpPathTemplate().startsWith(MsgConstants.HTTPS_PREFIX)) {
            throw new SoException("外发链接只允许绝对地址");
        }
    }

    private MsgChannelTypeEnum findChannelType(String code) {
        for (MsgChannelTypeEnum channelType : MsgChannelTypeEnum.values()) {
            if (channelType.getCode().equals(code)) {
                return channelType;
            }
        }
        return null;
    }
}
