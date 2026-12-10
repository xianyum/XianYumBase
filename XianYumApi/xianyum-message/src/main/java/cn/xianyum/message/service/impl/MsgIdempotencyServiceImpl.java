package cn.xianyum.message.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.service.MsgIdempotencyService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 消息幂等服务实现
 */
@Service
public class MsgIdempotencyServiceImpl implements MsgIdempotencyService {

    @Autowired
    private MsgMessageMapper msgMessageMapper;

    @Override
    public String buildIdemKey(String eventCode, String bizType, String bizId, String receiverScope, String explicitIdemKey) {
        if (StrUtil.isNotBlank(explicitIdemKey)) {
            return explicitIdemKey.trim();
        }
        if (StrUtil.isBlank(bizId)) {
            return null;
        }
        return DigestUtil.sha1Hex(eventCode + "|" + StrUtil.blankToDefault(bizType, "") + "|" + bizId
                + "|" + StrUtil.blankToDefault(receiverScope, ""));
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
