package cn.xianyum.message.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.AesUtils;
import cn.xianyum.common.utils.IdGeneratorUtil;
import cn.xianyum.message.config.MsgCryptoProperties;
import cn.xianyum.message.dao.MsgChannelAccountMapper;
import cn.xianyum.message.dao.MsgGroupChannelMapper;
import cn.xianyum.message.dao.MsgGroupMemberMapper;
import cn.xianyum.message.entity.po.MsgChannelAccountEntity;
import cn.xianyum.message.entity.po.MsgGroupChannelEntity;
import cn.xianyum.message.entity.po.MsgGroupMemberEntity;
import cn.xianyum.message.entity.request.MsgChannelAccountRequest;
import cn.xianyum.message.entity.response.MsgChannelAccountResponse;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.infra.cache.MsgConfigCache;
import cn.xianyum.message.infra.utils.MsgMaskUtils;
import cn.xianyum.message.service.MsgChannelAccountService;
import com.alibaba.fastjson2.JSON;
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

import java.util.Arrays;

@Service
@Slf4j
public class MsgChannelAccountServiceImpl implements MsgChannelAccountService {

    @Autowired
    private MsgChannelAccountMapper msgChannelAccountMapper;

    @Autowired
    private MsgGroupChannelMapper msgGroupChannelMapper;

    @Autowired
    private MsgGroupMemberMapper msgGroupMemberMapper;

    @Autowired
    private MsgCryptoProperties msgCryptoProperties;

    @Autowired
    private MsgConfigCache msgConfigCache;

    @Override
    public PageResponse<MsgChannelAccountResponse> getPage(MsgChannelAccountRequest request) {
        Page<MsgChannelAccountEntity> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<MsgChannelAccountEntity> queryWrapper = Wrappers.<MsgChannelAccountEntity>lambdaQuery()
                .like(StrUtil.isNotBlank(request.getAccountName()), MsgChannelAccountEntity::getAccountName, request.getAccountName())
                .eq(StrUtil.isNotBlank(request.getChannelType()), MsgChannelAccountEntity::getChannelType, request.getChannelType())
                .eq(request.getStatus() != null, MsgChannelAccountEntity::getStatus, request.getStatus())
                .orderByDesc(MsgChannelAccountEntity::getId);
        IPage<MsgChannelAccountEntity> pageResult = msgChannelAccountMapper.selectPage(page, queryWrapper);
        return PageResponse.of(pageResult, MsgChannelAccountResponse.class,
                (response, entity) -> response.setHasConfig(StrUtil.isNotBlank(entity.getConfigCipher())));
    }

    @Override
    public MsgChannelAccountResponse getById(String id) {
        if (StrUtil.isBlank(id)) {
            throw new SoException("id不能为空");
        }
        MsgChannelAccountEntity entity = msgChannelAccountMapper.selectById(id);
        if (entity == null) {
            return null;
        }
        MsgChannelAccountResponse response = BeanUtil.toBean(entity, MsgChannelAccountResponse.class);
        response.setHasConfig(StrUtil.isNotBlank(entity.getConfigCipher()));
        return response;
    }

    @Override
    public JSONObject getConfig(String id) {
        if (StrUtil.isBlank(id)) {
            throw new SoException("id不能为空");
        }
        MsgChannelAccountEntity entity = msgChannelAccountMapper.selectById(id);
        if (entity == null) {
            throw new SoException("渠道账号不存在");
        }
        if (StrUtil.isBlank(entity.getConfigCipher())) {
            throw new SoException("渠道账号未配置");
        }
        String key = msgCryptoProperties.getKey();
        if (StrUtil.isBlank(key)) {
            throw new SoException("消息中心加密密钥未配置");
        }
        log.warn("渠道账号配置被解密查看，id={}", id);
        return JSON.parseObject(AesUtils.decrypt(entity.getConfigCipher(), key));
    }

    @Override
    public Integer save(MsgChannelAccountRequest request) {
        validateBase(request);
        if (StrUtil.isBlank(request.getConfig())) {
            throw new SoException("账号配置不能为空");
        }
        MsgChannelAccountEntity bean = BeanUtil.toBean(request, MsgChannelAccountEntity.class);
        applyConfig(bean, request.getConfig());
        bean.setId(IdGeneratorUtil.nextIdStr());
        int count;
        try {
            count = msgChannelAccountMapper.insert(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("同渠道下账号名称已存在");
        }
        msgConfigCache.evictAccount(bean.getId());
        return count;
    }

    @Override
    public Integer update(MsgChannelAccountRequest request) {
        if (StrUtil.isBlank(request.getId())) {
            throw new SoException("id不能为空");
        }
        validateBase(request);
        if (msgChannelAccountMapper.selectById(request.getId()) == null) {
            throw new SoException("渠道账号不存在");
        }
        MsgChannelAccountEntity bean = BeanUtil.toBean(request, MsgChannelAccountEntity.class);
        if (StrUtil.isNotBlank(request.getConfig())) {
            applyConfig(bean, request.getConfig());
        }
        int count;
        try {
            count = msgChannelAccountMapper.updateById(bean);
        } catch (DuplicateKeyException e) {
            throw new SoException("同渠道下账号名称已存在");
        }
        msgConfigCache.evictAccount(request.getId());
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(String[] ids) {
        if (ids == null || ids.length == 0) {
            throw new SoException("id不能为空");
        }
        for (String id : ids) {
            Long channelCount = msgGroupChannelMapper.selectCount(Wrappers.<MsgGroupChannelEntity>lambdaQuery()
                    .eq(MsgGroupChannelEntity::getAccountId, id));
            Long memberCount = msgGroupMemberMapper.selectCount(Wrappers.<MsgGroupMemberEntity>lambdaQuery()
                    .eq(MsgGroupMemberEntity::getAccountId, id));
            if ((channelCount != null && channelCount > 0) || (memberCount != null && memberCount > 0)) {
                throw new SoException("渠道账号已被通知组引用，禁止删除");
            }
        }
        msgChannelAccountMapper.deleteByIds(Arrays.asList(ids));
        Arrays.stream(ids).forEach(msgConfigCache::evictAccount);
    }

    private void validateBase(MsgChannelAccountRequest request) {
        MsgChannelTypeEnum.require(request.getChannelType());
        if (StrUtil.isBlank(request.getAccountName())) {
            throw new SoException("账号名称不能为空");
        }
    }

    private void applyConfig(MsgChannelAccountEntity bean, String config) {
        try {
            if (JSON.parseObject(config) == null) {
                throw new SoException("账号配置必须是合法的JSON对象");
            }
        } catch (SoException e) {
            throw e;
        } catch (Exception e) {
            throw new SoException("账号配置必须是合法的JSON对象");
        }
        String key = msgCryptoProperties.getKey();
        if (StrUtil.isBlank(key)) {
            throw new SoException("消息中心加密密钥未配置");
        }
        bean.setConfigCipher(AesUtils.encrypt(config, key));
        bean.setConfigMask(MsgMaskUtils.maskConfig(config));
    }
}
