package cn.xianyum.message.facade.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.LoginUser;
import cn.xianyum.common.enums.RedisKeyEnum;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.IdGeneratorUtil;
import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.common.utils.UserContextHolder;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgInboxMapper;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.command.BroadcastCommand;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.entity.command.NotifyUsersCommand;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgInboxEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.vo.MsgDeliveryTarget;
import cn.xianyum.message.entity.vo.MsgRenderResult;
import cn.xianyum.message.enums.MsgAllowBroadcastEnum;
import cn.xianyum.message.enums.MsgContentFormatEnum;
import cn.xianyum.message.enums.MsgSourceEnum;
import cn.xianyum.message.enums.MsgStatusEnum;
import cn.xianyum.message.enums.MsgTypeEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.message.infra.cache.MsgConfigCache;
import cn.xianyum.message.service.MsgDeliveryService;
import cn.xianyum.message.service.MsgDeliveryTargetBuilder;
import cn.xianyum.message.service.MsgIdempotencyService;
import cn.xianyum.message.service.MsgRecipientResolver;
import cn.xianyum.message.service.MsgRenderService;
import cn.xianyum.message.service.MsgUnreadService;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 消息中心门面实现
 *
 * <p>只做编排，具体能力由渲染、幂等、收件人解析、未读等服务提供。</p>
 */
@Service
public class MessageFacadeImpl implements MessageFacade {

    private static final String SCOPE_GROUP = "GROUP";

    private static final String SCOPE_BROADCAST = "BROADCAST";

    private static final String SCOPE_DIRECT_PREFIX = "DIRECT:";

    private static final String SCOPE_CONTACT_PREFIX = "CONTACT:";

    @Autowired
    private MsgConfigCache msgConfigCache;

    @Autowired
    private MsgRecipientResolver msgRecipientResolver;

    @Autowired
    private MsgIdempotencyService msgIdempotencyService;

    @Autowired
    private MsgRenderService msgRenderService;

    @Autowired
    private MsgUnreadService msgUnreadService;

    @Autowired
    private MsgDeliveryTargetBuilder msgDeliveryTargetBuilder;

    @Autowired
    private MsgDeliveryService msgDeliveryService;

    @Autowired
    private MsgMessageMapper msgMessageMapper;

    @Autowired
    private MsgInboxMapper msgInboxMapper;

    @Autowired
    private RedisUtils redisUtils;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String notify(NotifyCommand command) {
        validateCommand(command, command == null ? null : command.getEventCode(),
                command == null ? null : command.getVariables());
        MsgEventEntity event = requireEnabledEvent(command.getEventCode());
        String contentFormat = resolveContentFormat(command.getContentFormat());
        List<String> contacts = normalizeContacts(command.getContacts());
        // 显式联系方式仅外发、不写站内信，同时忽略通知组成员
        List<String> userIds = CollUtil.isNotEmpty(contacts)
                ? new ArrayList<>()
                : msgRecipientResolver.resolve(event.getEventCode(), command.getUserIds()).getUserIds();
        String idemKey = msgIdempotencyService.buildIdemKey(event.getEventCode(), command.getBizType(),
                command.getBizId(), buildReceiverScope(command.getUserIds(), contacts), command.getIdemKey());
        String existingId = findExistingMessageId(idemKey);
        if (existingId != null) {
            return existingId;
        }
        msgRenderService.validateRequired(event.getEventCode(), event.getVariableSchema(), command.getVariables());
        MsgRenderResult rendered = msgRenderService.render(event, command.getVariables());
        MsgMessageEntity message = buildMessage(event, MsgTypeEnum.DIRECT.getCode(), null, command.getBizType(),
                command.getBizId(), rendered, command.getVariables(), idemKey, userIds.size(),
                resolveSource(command.getSource()));
        message.setContentFormat(contentFormat);
        existingId = insertMessage(message, idemKey);
        if (existingId != null) {
            return existingId;
        }
        writeInbox(message.getId(), userIds);
        msgUnreadService.increaseDirect(userIds, userIds.size());
        createDeliveries(message, event, contacts);
        return message.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<String> notifyUsers(NotifyUsersCommand command) {
        validateCommand(command, command == null ? null : command.getEventCode(),
                command == null ? null : command.getVariables());
        MsgEventEntity event = requireEnabledEvent(command.getEventCode());
        List<String> userIds = command.getUserIds() == null ? new ArrayList<>() : command.getUserIds().stream()
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (userIds.size() > MsgConstants.MAX_RECIPIENTS) {
            throw new SoException("单次收件人超过1000，请改用广播");
        }
        String idemKey = msgIdempotencyService.buildIdemKey(event.getEventCode(), command.getBizType(),
                command.getBizId(), buildReceiverScope(command.getUserIds()), command.getIdemKey());
        String existingId = findExistingMessageId(idemKey);
        if (existingId != null) {
            return List.of(existingId);
        }
        msgRenderService.validateRequired(event.getEventCode(), event.getVariableSchema(), command.getVariables());
        MsgRenderResult rendered = msgRenderService.render(event, command.getVariables());
        MsgMessageEntity message = buildMessage(event, MsgTypeEnum.DIRECT.getCode(), null, command.getBizType(),
                command.getBizId(), rendered, command.getVariables(), idemKey, userIds.size(),
                resolveSource(command.getSource()));
        existingId = insertMessage(message, idemKey);
        if (existingId != null) {
            return List.of(existingId);
        }
        writeInbox(message.getId(), userIds);
        msgUnreadService.increaseDirect(userIds, userIds.size());
        createDeliveries(message, event);
        return List.of(message.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String publishBroadcast(BroadcastCommand command) {
        validateCommand(command, command == null ? null : command.getEventCode(),
                command == null ? null : command.getVariables());
        MsgEventEntity event = requireEnabledEvent(command.getEventCode());
        if (!MsgAllowBroadcastEnum.YES.getCode().equals(event.getAllowBroadcast())) {
            throw new SoException("该事件不允许广播");
        }
        String idemKey = msgIdempotencyService.buildIdemKey(event.getEventCode(), command.getBizType(),
                command.getBizId(), SCOPE_BROADCAST, command.getIdemKey());
        String existingId = findExistingMessageId(idemKey);
        if (existingId != null) {
            return existingId;
        }
        msgRenderService.validateRequired(event.getEventCode(), event.getVariableSchema(), command.getVariables());
        MsgRenderResult rendered = msgRenderService.render(event, command.getVariables());
        long seqNo = allocateBroadcastSeq();
        MsgMessageEntity message = buildMessage(event, MsgTypeEnum.BROADCAST.getCode(), seqNo, command.getBizType(),
                command.getBizId(), rendered, command.getVariables(), idemKey, 0,
                resolveSource(command.getSource()));
        existingId = insertMessage(message, idemKey);
        if (existingId != null) {
            return existingId;
        }
        createDeliveries(message, event);
        return message.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recall(String messageId) {
        if (StrUtil.isBlank(messageId)) {
            throw new SoException("messageId不能为空");
        }
        MsgMessageEntity message = msgMessageMapper.selectById(messageId);
        if (message == null) {
            return false;
        }
        if (Integer.valueOf(MsgConstants.RECALL_FLAG_YES).equals(message.getRecallFlag())) {
            return true;
        }
        // 定向消息无站内信收件人时，撤回只改标记没有任何实际效果，直接拒绝
        if (MsgTypeEnum.DIRECT.getCode().equals(message.getMsgType())
                && (message.getReceiverCount() == null || message.getReceiverCount() <= 0)) {
            throw new SoException("该消息没有站内信收件人，无需撤回");
        }
        if (MsgTypeEnum.DIRECT.getCode().equals(message.getMsgType())) {
            List<MsgInboxEntity> unreadList = msgInboxMapper.selectList(Wrappers.<MsgInboxEntity>lambdaQuery()
                    .eq(MsgInboxEntity::getMessageId, messageId)
                    .eq(MsgInboxEntity::getReadFlag, MsgConstants.READ_FLAG_UNREAD));
            unreadList.stream()
                    .map(MsgInboxEntity::getUserId)
                    .filter(StrUtil::isNotBlank)
                    .distinct()
                    .forEach(userId -> msgUnreadService.decreaseDirect(userId, 1));
        } else if (MsgTypeEnum.BROADCAST.getCode().equals(message.getMsgType())) {
            msgUnreadService.invalidateBroadcastUnread();
        }
        MsgMessageEntity update = new MsgMessageEntity();
        update.setId(messageId);
        update.setRecallFlag(MsgConstants.RECALL_FLAG_YES);
        update.setRecallTime(LocalDateTime.now());
        LoginUser loginUser = UserContextHolder.getLoginUser();
        if (loginUser != null) {
            update.setRecallBy(loginUser.getId());
        }
        msgMessageMapper.updateById(update);
        return true;
    }

    private void validateCommand(Object command, String eventCode, Map<String, Object> variables) {
        if (command == null) {
            throw new SoException("command不能为空");
        }
        if (StrUtil.isBlank(eventCode)) {
            throw new SoException("eventCode不能为空");
        }
        if (variables == null) {
            throw new SoException("variables不能为空");
        }
    }

    private MsgEventEntity requireEnabledEvent(String eventCode) {
        MsgEventEntity event = msgConfigCache.getEvent(eventCode);
        if (event == null) {
            throw new SoException("事件不存在");
        }
        if (!MsgStatusEnum.ENABLED.getCode().equals(event.getStatus())) {
            throw new SoException("事件已禁用");
        }
        return event;
    }

    /**
     * 解析消息来源，空值默认业务来源；非法值直接拒绝
     */
    private String resolveSource(String source) {
        String target = StrUtil.blankToDefault(source, MsgSourceEnum.BIZ.getCode());
        for (MsgSourceEnum item : MsgSourceEnum.values()) {
            if (item.getCode().equals(target)) {
                return target;
            }
        }
        throw new SoException("消息来源不合法");
    }

    /**
     * 获取当前登录用户ID，未登录返回 null
     */
    private String currentUserId() {
        LoginUser loginUser = UserContextHolder.getLoginUser();
        return loginUser == null ? null : loginUser.getId();
    }

    /**
     * 解析正文格式，空值默认纯文本；非法值直接拒绝
     *
     * @param contentFormat 正文格式
     * @return 正文格式编码
     */
    private String resolveContentFormat(String contentFormat) {
        if (StrUtil.isBlank(contentFormat)) {
            return MsgContentFormatEnum.TEXT.getCode();
        }
        MsgContentFormatEnum format = MsgContentFormatEnum.getByCode(contentFormat);
        if (format == null) {
            throw new SoException("正文格式不合法");
        }
        return format.getCode();
    }

    /**
     * 归一化显式联系方式：去空白、去重
     *
     * @param contacts 显式联系方式
     * @return 归一化后的联系方式列表
     */
    private List<String> normalizeContacts(List<String> contacts) {
        if (CollUtil.isEmpty(contacts)) {
            return new ArrayList<>();
        }
        return contacts.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
    }

    private String buildReceiverScope(List<String> explicitUserIds) {
        return buildReceiverScope(explicitUserIds, new ArrayList<>());
    }

    private String buildReceiverScope(List<String> explicitUserIds, List<String> contacts) {
        if (CollUtil.isNotEmpty(contacts)) {
            return SCOPE_CONTACT_PREFIX + contacts.stream().sorted().collect(Collectors.joining(","));
        }
        if (CollUtil.isEmpty(explicitUserIds)) {
            return SCOPE_GROUP;
        }
        String ids = explicitUserIds.stream()
                .filter(StrUtil::isNotBlank)
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
        return SCOPE_DIRECT_PREFIX + ids;
    }

    private String findExistingMessageId(String idemKey) {
        if (StrUtil.isBlank(idemKey)) {
            return null;
        }
        return msgIdempotencyService.findMessageIdByIdemKey(idemKey);
    }

    private MsgMessageEntity buildMessage(MsgEventEntity event, String msgType, Long seqNo, String bizType,
                                          String bizId, MsgRenderResult rendered, Map<String, Object> variables,
                                          String idemKey, int receiverCount, String source) {
        MsgMessageEntity message = new MsgMessageEntity();
        message.setId(IdGeneratorUtil.nextIdStr());
        message.setEventCode(event.getEventCode());
        message.setMsgType(msgType);
        message.setSeqNo(seqNo);
        message.setBizType(bizType);
        message.setBizId(bizId);
        message.setTitle(rendered.getTitle());
        message.setSummary(rendered.getSummary());
        message.setContent(rendered.getContent());
        message.setJumpPath(rendered.getJumpPath());
        message.setJumpPathApp(rendered.getJumpPathApp());
        message.setJumpPathPc(rendered.getJumpPathPc());
        message.setVariables(JSON.toJSONString(variables));
        message.setIdemKey(idemKey);
        message.setSource(source);
        message.setSenderId(MsgSourceEnum.ADMIN.getCode().equals(source) ? currentUserId() : null);
        message.setReceiverCount(receiverCount);
        message.setRecallFlag(MsgConstants.RECALL_FLAG_NO);
        return message;
    }

    /**
     * 插入消息；命中幂等唯一索引时返回已有消息ID，插入成功返回 null
     */
    private String insertMessage(MsgMessageEntity message, String idemKey) {
        try {
            msgMessageMapper.insert(message);
            return null;
        } catch (DuplicateKeyException e) {
            String existingId = msgIdempotencyService.findCommittedMessageIdByIdemKey(idemKey);
            if (existingId != null) {
                return existingId;
            }
            throw e;
        }
    }

    private void writeInbox(String messageId, List<String> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        List<MsgInboxEntity> inboxList = new ArrayList<>(userIds.size());
        for (String userId : userIds) {
            MsgInboxEntity inbox = new MsgInboxEntity();
            inbox.setId(IdGeneratorUtil.nextIdStr());
            inbox.setMessageId(messageId);
            inbox.setUserId(userId);
            inbox.setReadFlag(MsgConstants.READ_FLAG_UNREAD);
            inboxList.add(inbox);
        }
        msgInboxMapper.insertBatch(inboxList);
    }

    private long allocateBroadcastSeq() {
        String key = RedisKeyEnum.MESSAGE_BROADCAST_SEQ.getKey();
        if (!redisUtils.hasKey(key)) {
            Long maxSeqNo = msgMessageMapper.selectMaxSeqNo();
            redisUtils.set(key, maxSeqNo == null ? 0L : maxSeqNo);
        }
        return redisUtils.incr(key, 1);
    }

    /**
     * 为通知组中的渠道目标落库投递记录，事务提交后异步外发；无渠道目标时不产生投递记录
     *
     * @param message 消息实体
     * @param event   事件定义
     */
    private void createDeliveries(MsgMessageEntity message, MsgEventEntity event) {
        createDeliveries(message, event, new ArrayList<>());
    }

    /**
     * 落库投递记录：显式联系方式仅按 contacts 生成外发目标，不再叠加通知组成员
     *
     * @param message  消息实体
     * @param event    事件定义
     * @param contacts 显式联系方式，为空时走通知组渠道目标
     */
    private void createDeliveries(MsgMessageEntity message, MsgEventEntity event, List<String> contacts) {
        List<MsgDeliveryTarget> targets = CollUtil.isNotEmpty(contacts)
                ? msgDeliveryTargetBuilder.buildContacts(event.getEventCode(), contacts)
                : msgDeliveryTargetBuilder.build(event.getEventCode());
        msgDeliveryService.createDeliveries(message, event, targets);
    }
}
