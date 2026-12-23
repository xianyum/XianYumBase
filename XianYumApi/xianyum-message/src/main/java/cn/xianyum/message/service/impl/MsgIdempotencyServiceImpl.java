package cn.xianyum.message.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.service.MsgIdempotencyService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 消息幂等服务实现
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Service
public class MsgIdempotencyServiceImpl implements MsgIdempotencyService {

    @Resource
    private MsgMessageMapper msgMessageMapper;

    @Override
    public String buildIdemKey(String eventCode, String bizType, String bizId, String receiverScope, String explicitIdemKey) {
        if (StrUtil.isNotBlank(explicitIdemKey)) {
            return explicitIdemKey.trim();
        }
        if (StrUtil.isBlank(bizId)) {
            return null;
        }
        return DigestUtil.sha1Hex(eventCode + MsgConstants.TARGET_HASH_SEPARATOR
                + StrUtil.blankToDefault(bizType, StrUtil.EMPTY) + MsgConstants.TARGET_HASH_SEPARATOR + bizId
                + MsgConstants.TARGET_HASH_SEPARATOR + StrUtil.blankToDefault(receiverScope, StrUtil.EMPTY));
    }

    @Override
    public String findMessageIdByIdemKey(String idemKey) {
        if (StrUtil.isBlank(idemKey)) {
            return null;
        }
        MsgMessageEntity entity = msgMessageMapper.selectOne(Wrappers.<MsgMessageEntity>lambdaQuery()
                .select(MsgMessageEntity::getId)
                .eq(MsgMessageEntity::getIdemKey, idemKey));
        return entity == null ? null : entity.getId();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public String findCommittedMessageIdByIdemKey(String idemKey) {
        return findMessageIdByIdemKey(idemKey);
    }
}
