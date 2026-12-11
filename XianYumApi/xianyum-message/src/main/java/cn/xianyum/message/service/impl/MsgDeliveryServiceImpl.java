package cn.xianyum.message.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.enums.RedisKeyEnum;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.AesUtils;
import cn.xianyum.common.utils.IdGeneratorUtil;
import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.message.config.MsgCryptoProperties;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgDeliveryMapper;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.po.MsgChannelAccountEntity;
import cn.xianyum.message.entity.po.MsgDeliveryEntity;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.po.MsgNotifyGroupEntity;
import cn.xianyum.message.entity.request.MsgDeliveryPageRequest;
import cn.xianyum.message.entity.response.MsgDeliveryResponse;
import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.entity.vo.MsgDeliveryTarget;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgDeliveryStatusEnum;
import cn.xianyum.message.enums.MsgErrorCodeEnum;
import cn.xianyum.message.enums.MsgStatusEnum;
import cn.xianyum.message.enums.MsgTargetTypeEnum;
import cn.xianyum.message.infra.cache.MsgConfigCache;
import cn.xianyum.message.infra.delivery.ChannelSender;
import cn.xianyum.message.infra.delivery.ChannelSenderFactory;
import cn.xianyum.message.infra.utils.MsgMaskUtils;
import cn.xianyum.message.service.MsgDeliveryService;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 投递记录服务实现
 *
 * <p>事务内只落库，不调用任何渠道；投递在事务提交后交给 xianYumTaskExecutor 异步执行，
 * 渠道失败只回写投递记录，不影响站内信。</p>
 */
@Service
@Slf4j
public class MsgDeliveryServiceImpl implements MsgDeliveryService {

    @Autowired
    private MsgDeliveryMapper msgDeliveryMapper;

    @Autowired
    private MsgMessageMapper msgMessageMapper;

    @Autowired
    private MsgConfigCache msgConfigCache;

    @Autowired
    private ChannelSenderFactory channelSenderFactory;

    @Autowired
    private MsgCryptoProperties msgCryptoProperties;

    @Autowired
    private RedisUtils redisUtils;

    @Resource(name = "xianYumTaskExecutor")
    private ThreadPoolTaskExecutor taskExecutor;

    /**
     * 落库投递记录：每个渠道目标一行，事务提交后异步外发
     *
     * @param message 消息实体
     * @param event   事件定义
     * @param targets 投递目标列表；为空时不产生投递记录
     */
    @Override
    public void createDeliveries(MsgMessageEntity message, MsgEventEntity event, List<MsgDeliveryTarget> targets) {
        if (CollUtil.isEmpty(targets)) {
            return;
        }
        String eventCode = event == null ? message.getEventCode() : event.getEventCode();
        List<String> pendingIds = new ArrayList<>(targets.size());
        for (MsgDeliveryTarget target : targets) {
            MsgDeliveryEntity delivery = buildDelivery(message, eventCode, target);
            try {
                msgDeliveryMapper.insert(delivery);
                pendingIds.add(delivery.getId());
            } catch (DuplicateKeyException e) {
                log.warn("投递记录已存在，忽略本次落库，messageId={}, channelType={}",
                        delivery.getMessageId(), delivery.getChannelType());
            }
        }
        dispatchAfterCommit(pendingIds);
    }

    /**
     * 事务提交后异步投递单条记录；无事务时立即异步投递
     *
     * @param deliveryId 投递记录ID
     */
    @Override
    public void dispatchAsync(String deliveryId) {
        if (StrUtil.isBlank(deliveryId)) {
            return;
        }
        dispatchAfterCommit(List.of(deliveryId));
    }

    /**
     * 分页查询投递记录，按ID倒序
     *
     * @param request 分页查询请求
     * @return 投递记录分页数据
     */
    @Override
    public PageResponse<MsgDeliveryResponse> getPage(MsgDeliveryPageRequest request) {
        Page<MsgDeliveryEntity> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<MsgDeliveryEntity> queryWrapper = Wrappers.<MsgDeliveryEntity>lambdaQuery()
                .eq(StrUtil.isNotBlank(request.getStatus()), MsgDeliveryEntity::getStatus, request.getStatus())
                .eq(StrUtil.isNotBlank(request.getErrorCode()), MsgDeliveryEntity::getErrorCode, request.getErrorCode())
                .eq(StrUtil.isNotBlank(request.getChannelType()), MsgDeliveryEntity::getChannelType, request.getChannelType())
                .eq(StrUtil.isNotBlank(request.getEventCode()), MsgDeliveryEntity::getEventCode, request.getEventCode())
                .eq(StrUtil.isNotBlank(request.getMessageId()), MsgDeliveryEntity::getMessageId, request.getMessageId())
                .orderByDesc(MsgDeliveryEntity::getId);
        IPage<MsgDeliveryEntity> pageResult = msgDeliveryMapper.selectPage(page, queryWrapper);
        return PageResponse.of(pageResult, MsgDeliveryResponse.class);
    }

    /**
     * 人工重试：复制原记录并递增 attempt_no，保留失败现场后异步投递
     *
     * @param id 原投递记录ID
     * @return 新增的投递记录ID
     */
    @Override
    public String retry(String id) {
        if (StrUtil.isBlank(id)) {
            throw new SoException("id不能为空");
        }
        MsgDeliveryEntity original = msgDeliveryMapper.selectById(id);
        if (original == null) {
            throw new SoException("投递记录不存在");
        }
        MsgDeliveryEntity retry = BeanUtil.toBean(original, MsgDeliveryEntity.class);
        retry.setId(IdGeneratorUtil.nextIdStr());
        retry.setAttemptNo((original.getAttemptNo() == null ? 1 : original.getAttemptNo()) + 1);
        retry.setStatus(MsgDeliveryStatusEnum.FAILED.getCode());
        retry.setErrorCode(MsgErrorCodeEnum.NOT_SENT.getCode());
        retry.setErrorMsg(null);
        retry.setProviderMsgId(null);
        retry.setSendTime(null);
        MsgMessageEntity message = msgMessageMapper.selectById(original.getMessageId());
        boolean recalled = message != null
                && Integer.valueOf(MsgConstants.RECALL_FLAG_YES).equals(message.getRecallFlag());
        if (recalled) {
            retry.setErrorCode(MsgErrorCodeEnum.RECALL_SKIPPED.getCode());
            retry.setErrorMsg(MsgErrorCodeEnum.RECALL_SKIPPED.getDescription());
        }
        try {
            msgDeliveryMapper.insert(retry);
        } catch (DuplicateKeyException e) {
            throw new SoException("请勿重复重试");
        }
        if (!recalled) {
            dispatchAfterCommit(List.of(retry.getId()));
        }
        return retry.getId();
    }

    /**
     * 注册事务提交后回调；无事务时立即异步提交
     *
     * @param deliveryIds 待投递的记录ID
     */
    private void dispatchAfterCommit(List<String> deliveryIds) {
        if (CollUtil.isEmpty(deliveryIds)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deliveryIds.forEach(MsgDeliveryServiceImpl.this::submit);
                }
            });
        } else {
            deliveryIds.forEach(this::submit);
        }
    }

    /**
     * 提交异步投递任务，任务内部异常只记录日志
     *
     * @param deliveryId 投递记录ID
     */
    private void submit(String deliveryId) {
        taskExecutor.execute(() -> {
            try {
                dispatch(deliveryId);
            } catch (Exception e) {
                log.error("异步投递异常，deliveryId={}, error={}", deliveryId, e.getClass().getSimpleName());
            }
        });
    }

    /**
     * 单条投递：校验状态、撤回、组策略、账号与目标后调用渠道发送器
     *
     * @param deliveryId 投递记录ID
     */
    private void dispatch(String deliveryId) {
        MsgDeliveryEntity delivery = msgDeliveryMapper.selectById(deliveryId);
        if (delivery == null || !MsgErrorCodeEnum.NOT_SENT.getCode().equals(delivery.getErrorCode())) {
            return;
        }
        MsgMessageEntity message = msgMessageMapper.selectById(delivery.getMessageId());
        if (message == null) {
            markFailed(deliveryId, MsgErrorCodeEnum.CHANNEL_ERROR.getCode(), "消息不存在");
            return;
        }
        if (Integer.valueOf(MsgConstants.RECALL_FLAG_YES).equals(message.getRecallFlag())) {
            markFailed(deliveryId, MsgErrorCodeEnum.RECALL_SKIPPED.getCode(),
                    MsgErrorCodeEnum.RECALL_SKIPPED.getDescription());
            return;
        }
        if (!checkGroupPolicy(delivery)) {
            return;
        }
        JSONObject accountConfig = null;
        if (StrUtil.isNotBlank(delivery.getAccountId())) {
            MsgChannelAccountEntity account = msgConfigCache.getAccount(delivery.getAccountId());
            if (account == null) {
                markFailed(deliveryId, MsgErrorCodeEnum.ACCOUNT_NOT_FOUND.getCode(),
                        MsgErrorCodeEnum.ACCOUNT_NOT_FOUND.getDescription());
                return;
            }
            if (!MsgStatusEnum.ENABLED.getCode().equals(account.getStatus())
                    || !StrUtil.equals(delivery.getChannelType(), account.getChannelType())) {
                markFailed(deliveryId, MsgErrorCodeEnum.CHANNEL_DISABLED.getCode(),
                        MsgErrorCodeEnum.CHANNEL_DISABLED.getDescription());
                return;
            }
            accountConfig = decryptAccountConfig(account, deliveryId);
            if (accountConfig == null) {
                return;
            }
        }
        if (StrUtil.isBlank(msgCryptoProperties.getKey())) {
            markFailed(deliveryId, MsgErrorCodeEnum.CHANNEL_ERROR.getCode(), "消息中心加密密钥未配置");
            return;
        }
        String targetValue = decryptTarget(delivery);
        if (StrUtil.isBlank(targetValue)) {
            markFailed(deliveryId, MsgErrorCodeEnum.CONTACT_MISSING.getCode(),
                    MsgErrorCodeEnum.CONTACT_MISSING.getDescription());
            return;
        }
        ChannelSender sender = channelSenderFactory.get(MsgChannelTypeEnum.getByCode(delivery.getChannelType()));
        if (sender == null) {
            markFailed(deliveryId, MsgErrorCodeEnum.CHANNEL_ERROR.getCode(), "渠道暂未接入");
            return;
        }
        ChannelSendContext context = new ChannelSendContext();
        context.setMessage(message);
        context.setDelivery(delivery);
        context.setTargetValue(targetValue);
        context.setAccountConfig(accountConfig);
        ChannelSendResult sendResult = sender.send(context);
        if (sendResult.isSuccess()) {
            markSuccess(deliveryId, sendResult.getProviderMsgId());
            log.info("投递成功，channelType={}, targetMask={}", delivery.getChannelType(), delivery.getTargetMask());
        } else {
            markFailed(deliveryId, sendResult.getErrorCode(), sendResult.getErrorMsg());
            log.warn("投递失败，channelType={}, targetMask={}, errorCode={}",
                    delivery.getChannelType(), delivery.getTargetMask(), sendResult.getErrorCode());
        }
    }

    /**
     * 组策略校验：静默时段与限流，命中时回写对应错误码
     *
     * @param delivery 投递记录
     * @return true-通过校验，false-已按策略终止
     */
    private boolean checkGroupPolicy(MsgDeliveryEntity delivery) {
        if (StrUtil.isBlank(delivery.getGroupId())) {
            return true;
        }
        MsgNotifyGroupEntity group = msgConfigCache.getGroup(delivery.getGroupId());
        if (group == null) {
            return true;
        }
        if (inSilentPeriod(group.getSilentStartTime(), group.getSilentEndTime())) {
            markFailed(delivery.getId(), MsgErrorCodeEnum.SILENT_PERIOD.getCode(),
                    MsgErrorCodeEnum.SILENT_PERIOD.getDescription());
            return false;
        }
        if (rateLimited(group, delivery.getEventCode())) {
            markFailed(delivery.getId(), MsgErrorCodeEnum.RATE_LIMITED.getCode(),
                    MsgErrorCodeEnum.RATE_LIMITED.getDescription());
            return false;
        }
        return true;
    }

    /**
     * 判断当前时间是否落在每日静默时段内，支持 start > end 的跨天配置
     *
     * @param startTime 静默开始时间，为空表示不静默
     * @param endTime   静默结束时间
     * @return true-命中静默时段
     */
    private boolean inSilentPeriod(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null || startTime.equals(endTime)) {
            return false;
        }
        LocalTime now = LocalTime.now();
        if (startTime.isBefore(endTime)) {
            return !now.isBefore(startTime) && now.isBefore(endTime);
        }
        return !now.isBefore(startTime) || now.isBefore(endTime);
    }

    /**
     * 固定窗口限流：按「组 × 事件 × 窗口起点」自增计数，首次自增设置窗口过期
     *
     * @param group     通知组
     * @param eventCode 事件编码
     * @return true-命中限流
     */
    private boolean rateLimited(MsgNotifyGroupEntity group, String eventCode) {
        Integer limitCount = group.getRateLimitCount();
        Integer limitWindow = group.getRateLimitWindow();
        if (limitCount == null || limitWindow == null || limitCount <= 0 || limitWindow <= 0) {
            return false;
        }
        long windowStart = System.currentTimeMillis() / 1000 / limitWindow * limitWindow;
        String key = String.format(RedisKeyEnum.MESSAGE_RATE_LIMIT.getKey(), group.getId(), eventCode, windowStart);
        long current = redisUtils.incr(key, 1);
        if (current == 1) {
            redisUtils.expire(key, limitWindow);
        }
        return current > limitCount;
    }

    /**
     * 解密渠道账号配置，失败时回写投递记录
     *
     * @param account    渠道账号
     * @param deliveryId 投递记录ID
     * @return 配置 JSON，失败返回 null
     */
    private JSONObject decryptAccountConfig(MsgChannelAccountEntity account, String deliveryId) {
        if (StrUtil.isBlank(account.getConfigCipher())) {
            markFailed(deliveryId, MsgErrorCodeEnum.ACCOUNT_NOT_FOUND.getCode(), "渠道账号未配置");
            return null;
        }
        String key = msgCryptoProperties.getKey();
        if (StrUtil.isBlank(key)) {
            markFailed(deliveryId, MsgErrorCodeEnum.CHANNEL_ERROR.getCode(), "消息中心加密密钥未配置");
            return null;
        }
        try {
            JSONObject accountConfig = JSON.parseObject(AesUtils.decrypt(account.getConfigCipher(), key));
            if (accountConfig == null) {
                markFailed(deliveryId, MsgErrorCodeEnum.CHANNEL_ERROR.getCode(), "渠道账号配置为空");
            }
            return accountConfig;
        } catch (Exception e) {
            log.error("渠道账号配置解密失败，accountId={}, errorCode={}",
                    account.getId(), MsgErrorCodeEnum.CHANNEL_ERROR.getCode());
            markFailed(deliveryId, MsgErrorCodeEnum.CHANNEL_ERROR.getCode(), "渠道账号配置解密失败");
            return null;
        }
    }

    /**
     * 解密投递目标地址
     *
     * @param delivery 投递记录
     * @return 目标明文，密文为空或解密失败返回 null
     */
    private String decryptTarget(MsgDeliveryEntity delivery) {
        if (StrUtil.isBlank(delivery.getTargetCipher())) {
            return null;
        }
        String key = msgCryptoProperties.getKey();
        if (StrUtil.isBlank(key)) {
            return null;
        }
        try {
            return AesUtils.decrypt(delivery.getTargetCipher(), key);
        } catch (Exception e) {
            log.error("投递目标解密失败，targetMask={}, errorCode={}",
                    delivery.getTargetMask(), MsgErrorCodeEnum.CHANNEL_ERROR.getCode());
            return null;
        }
    }

    /**
     * 构建单个投递目标的投递记录
     *
     * @param message   消息实体
     * @param eventCode 事件编码
     * @param target    投递目标
     * @return 投递记录
     */
    private MsgDeliveryEntity buildDelivery(MsgMessageEntity message, String eventCode, MsgDeliveryTarget target) {
        String targetValue = target.getTargetValue();
        MsgDeliveryEntity delivery = newDelivery(message, eventCode);
        delivery.setGroupId(target.getGroupId());
        delivery.setChannelType(target.getChannelType().getCode());
        delivery.setAccountId(StrUtil.blankToDefault(target.getAccountId(), null));
        delivery.setTargetType(target.getTargetType().getCode());
        delivery.setTargetHash(buildTargetHash(target));
        delivery.setTargetCipher(encryptTarget(targetValue));
        delivery.setTargetMask(MsgMaskUtils.maskTarget(targetValue));
        delivery.setUserId(target.getUserId());
        return delivery;
    }

    /**
     * 构建投递记录公共字段：待投递状态、首次尝试
     *
     * @param message   消息实体
     * @param eventCode 事件编码
     * @return 投递记录
     */
    private MsgDeliveryEntity newDelivery(MsgMessageEntity message, String eventCode) {
        MsgDeliveryEntity delivery = new MsgDeliveryEntity();
        delivery.setId(IdGeneratorUtil.nextIdStr());
        delivery.setMessageId(message.getId());
        delivery.setEventCode(eventCode);
        delivery.setAttemptNo(1);
        delivery.setStatus(MsgDeliveryStatusEnum.FAILED.getCode());
        delivery.setErrorCode(MsgErrorCodeEnum.NOT_SENT.getCode());
        return delivery;
    }

    /**
     * 构建目标哈希：地址缺失时用用户ID保证稳定且非空
     *
     * @param target 投递目标
     * @return sha256 哈希
     */
    private String buildTargetHash(MsgDeliveryTarget target) {
        String seed;
        if (StrUtil.isBlank(target.getTargetValue())) {
            seed = MsgConstants.MISSING_TARGET_HASH_PREFIX
                    + StrUtil.blankToDefault(target.getUserId(), target.getChannelType().getCode());
        } else {
            seed = target.getChannelType().getCode()
                    + MsgConstants.TARGET_HASH_SEPARATOR + target.getTargetValue();
        }
        return DigestUtil.sha256Hex(seed);
    }

    /**
     * 加密目标地址；地址为空或密钥未配置时返回 null
     *
     * @param targetValue 目标明文
     * @return 密文
     */
    private String encryptTarget(String targetValue) {
        if (StrUtil.isBlank(targetValue)) {
            return null;
        }
        String key = msgCryptoProperties.getKey();
        if (StrUtil.isBlank(key)) {
            log.warn("消息中心加密密钥未配置，投递目标未加密");
            return null;
        }
        return AesUtils.encrypt(targetValue, key);
    }

    /**
     * 回写投递成功：SUCCESS + 渠道消息ID + 投递时间，清空错误信息
     *
     * @param deliveryId    投递记录ID
     * @param providerMsgId 渠道返回的消息ID
     */
    private void markSuccess(String deliveryId, String providerMsgId) {
        msgDeliveryMapper.update(null, Wrappers.<MsgDeliveryEntity>lambdaUpdate()
                .eq(MsgDeliveryEntity::getId, deliveryId)
                .set(MsgDeliveryEntity::getStatus, MsgDeliveryStatusEnum.SUCCESS.getCode())
                .set(MsgDeliveryEntity::getErrorCode, null)
                .set(MsgDeliveryEntity::getErrorMsg, null)
                .set(MsgDeliveryEntity::getProviderMsgId, providerMsgId)
                .set(MsgDeliveryEntity::getSendTime, LocalDateTime.now()));
    }

    /**
     * 回写投递失败：FAILED + 错误码 + 截断后的错误摘要
     *
     * @param deliveryId 投递记录ID
     * @param errorCode  错误码
     * @param errorMsg   错误摘要
     */
    private void markFailed(String deliveryId, String errorCode, String errorMsg) {
        msgDeliveryMapper.update(null, Wrappers.<MsgDeliveryEntity>lambdaUpdate()
                .eq(MsgDeliveryEntity::getId, deliveryId)
                .set(MsgDeliveryEntity::getStatus, MsgDeliveryStatusEnum.FAILED.getCode())
                .set(MsgDeliveryEntity::getErrorCode, errorCode)
                .set(MsgDeliveryEntity::getErrorMsg, truncate(errorMsg)));
    }

    /**
     * 截断错误摘要，避免落完整渠道响应体
     *
     * @param errorMsg 原始摘要
     * @return 截断后的摘要
     */
    private String truncate(String errorMsg) {
        if (errorMsg == null) {
            return null;
        }
        return errorMsg.length() > MsgConstants.MAX_ERROR_MSG_LENGTH
                ? errorMsg.substring(0, MsgConstants.MAX_ERROR_MSG_LENGTH) : errorMsg;
    }
}
