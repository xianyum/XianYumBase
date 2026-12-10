package cn.xianyum.message.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgBroadcastCursorMapper;
import cn.xianyum.message.dao.MsgInboxMapper;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.po.MsgBroadcastCursorEntity;
import cn.xianyum.message.entity.po.MsgInboxEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.request.MsgReadRequest;
import cn.xianyum.message.entity.response.MsgBroadcastItemResponse;
import cn.xianyum.message.entity.response.MsgDetailResponse;
import cn.xianyum.message.entity.response.MsgInboxItemResponse;
import cn.xianyum.message.entity.vo.MsgCursorPage;
import cn.xianyum.message.entity.vo.MsgUnreadSummary;
import cn.xianyum.message.enums.MsgReadTypeEnum;
import cn.xianyum.message.enums.MsgTypeEnum;
import cn.xianyum.message.service.MsgAppMessageService;
import cn.xianyum.message.service.MsgInboxQueryService;
import cn.xianyum.message.service.MsgUnreadService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 消息中心 C 端站内信服务实现
 */
@Service
public class MsgAppMessageServiceImpl implements MsgAppMessageService {

    @Autowired
    private MsgInboxQueryService msgInboxQueryService;

    @Autowired
    private MsgUnreadService msgUnreadService;

    @Autowired
    private MsgInboxMapper msgInboxMapper;

    @Autowired
    private MsgMessageMapper msgMessageMapper;

    @Autowired
    private MsgBroadcastCursorMapper msgBroadcastCursorMapper;

    @Override
    public MsgUnreadSummary getSummary(String userId) {
        return msgUnreadService.getSummary(userId);
    }

    @Override
    public MsgCursorPage<MsgInboxItemResponse> pageInbox(String userId, String cursor, int size,
                                                         Integer readFlag, boolean pcClient) {
        MsgCursorPage<MsgInboxEntity> page = msgInboxQueryService.pageDirect(userId, cursor, size, readFlag);
        MsgCursorPage<MsgInboxItemResponse> result = new MsgCursorPage<>();
        result.setNextCursor(page.getNextCursor());
        result.setHasMore(page.isHasMore());
        List<MsgInboxEntity> inboxList = page.getList();
        if (CollUtil.isEmpty(inboxList)) {
            result.setList(Collections.emptyList());
            return result;
        }
        Set<String> messageIds = inboxList.stream()
                .map(MsgInboxEntity::getMessageId)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        Map<String, MsgMessageEntity> messageMap = Collections.emptyMap();
        if (CollUtil.isNotEmpty(messageIds)) {
            messageMap = msgMessageMapper.selectBatchIds(messageIds).stream()
                    .collect(Collectors.toMap(MsgMessageEntity::getId, Function.identity()));
        }
        List<MsgInboxItemResponse> items = new ArrayList<>(inboxList.size());
        for (MsgInboxEntity inbox : inboxList) {
            MsgMessageEntity message = messageMap.get(inbox.getMessageId());
            if (message == null) {
                continue;
            }
            MsgInboxItemResponse item = new MsgInboxItemResponse();
            item.setId(inbox.getId());
            item.setMessageId(message.getId());
            item.setTitle(message.getTitle());
            item.setSummary(message.getSummary());
            item.setReadFlag(normalizeReadFlag(inbox.getReadFlag()));
            item.setReadTime(inbox.getReadTime());
            item.setJumpPath(resolveJumpPath(message, pcClient));
            item.setRecalled(isRecalled(message));
            item.setCreateTime(inbox.getCreateTime());
            items.add(item);
        }
        result.setList(items);
        return result;
    }

    @Override
    public MsgCursorPage<MsgBroadcastItemResponse> pageBroadcast(String userId, Long cursor, int size,
                                                                 boolean pcClient) {
        MsgCursorPage<MsgMessageEntity> page = msgInboxQueryService.pageBroadcast(cursor, size);
        long lastReadSeq = getLastReadSeq(userId);
        MsgCursorPage<MsgBroadcastItemResponse> result = new MsgCursorPage<>();
        result.setNextCursor(page.getNextCursor());
        result.setHasMore(page.isHasMore());
        List<MsgMessageEntity> messageList = page.getList();
        if (CollUtil.isEmpty(messageList)) {
            result.setList(Collections.emptyList());
            return result;
        }
        List<MsgBroadcastItemResponse> items = new ArrayList<>(messageList.size());
        for (MsgMessageEntity message : messageList) {
            MsgBroadcastItemResponse item = new MsgBroadcastItemResponse();
            item.setId(message.getId());
            item.setTitle(message.getTitle());
            item.setSummary(message.getSummary());
            item.setReadFlag(isBroadcastRead(message.getSeqNo(), lastReadSeq)
                    ? MsgConstants.READ_FLAG_READ : MsgConstants.READ_FLAG_UNREAD);
            item.setJumpPath(resolveJumpPath(message, pcClient));
            item.setRecalled(isRecalled(message));
            item.setCreateTime(message.getCreateTime());
            items.add(item);
        }
        result.setList(items);
        return result;
    }

    @Override
    public MsgDetailResponse getDetail(String userId, String messageId, boolean pcClient) {
        MsgMessageEntity message = msgMessageMapper.selectById(messageId);
        if (message == null) {
            throw new SoException("消息不存在");
        }
        MsgDetailResponse response = new MsgDetailResponse();
        response.setId(message.getId());
        response.setMsgType(message.getMsgType());
        response.setTitle(message.getTitle());
        response.setSummary(message.getSummary());
        response.setContent(message.getContent());
        response.setJumpPath(resolveJumpPath(message, pcClient));
        response.setBizType(message.getBizType());
        response.setBizId(message.getBizId());
        response.setRecalled(isRecalled(message));
        response.setRecallTime(message.getRecallTime());
        response.setCreateTime(message.getCreateTime());
        if (MsgTypeEnum.DIRECT.getCode().equals(message.getMsgType())) {
            MsgInboxEntity inbox = msgInboxMapper.selectOne(Wrappers.<MsgInboxEntity>lambdaQuery()
                    .eq(MsgInboxEntity::getMessageId, messageId)
                    .eq(MsgInboxEntity::getUserId, userId));
            if (inbox == null) {
                throw new SoException("无权查看该消息");
            }
            response.setReadFlag(normalizeReadFlag(inbox.getReadFlag()));
        } else if (MsgTypeEnum.BROADCAST.getCode().equals(message.getMsgType())) {
            response.setReadFlag(isBroadcastRead(message.getSeqNo(), getLastReadSeq(userId))
                    ? MsgConstants.READ_FLAG_READ : MsgConstants.READ_FLAG_UNREAD);
        } else {
            throw new SoException("无权查看该消息");
        }
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(String userId, MsgReadRequest request) {
        MsgReadTypeEnum readType = request == null ? null : MsgReadTypeEnum.getByCode(request.getType());
        if (readType == null) {
            throw new SoException("type不合法");
        }
        LocalDateTime now = LocalDateTime.now();
        List<String> messageIds = request.getMessageIds();
        if (readType == MsgReadTypeEnum.DIRECT || readType == MsgReadTypeEnum.ALL) {
            int updated = msgInboxMapper.update(null, Wrappers.<MsgInboxEntity>lambdaUpdate()
                    .eq(MsgInboxEntity::getUserId, userId)
                    .eq(MsgInboxEntity::getReadFlag, MsgConstants.READ_FLAG_UNREAD)
                    .in(CollUtil.isNotEmpty(messageIds), MsgInboxEntity::getMessageId, messageIds)
                    .set(MsgInboxEntity::getReadFlag, MsgConstants.READ_FLAG_READ)
                    .set(MsgInboxEntity::getReadTime, now)
                    .set(MsgInboxEntity::getUpdateTime, now));
            msgUnreadService.decreaseDirect(userId, updated);
        }
        if (readType == MsgReadTypeEnum.BROADCAST || readType == MsgReadTypeEnum.ALL) {
            long targetSeq = resolveTargetSeq(messageIds);
            MsgBroadcastCursorEntity cursor = msgBroadcastCursorMapper.selectById(userId);
            if (cursor == null) {
                MsgBroadcastCursorEntity entity = new MsgBroadcastCursorEntity();
                entity.setUserId(userId);
                entity.setLastReadSeq(targetSeq);
                entity.setLastReadTime(now);
                try {
                    msgBroadcastCursorMapper.insert(entity);
                } catch (DuplicateKeyException e) {
                    updateCursorIfAdvanced(userId, targetSeq, now);
                }
            } else {
                updateCursorIfAdvanced(userId, targetSeq, now);
            }
            msgUnreadService.evictSummary(userId);
        }
    }

    private void updateCursorIfAdvanced(String userId, long targetSeq, LocalDateTime now) {
        MsgBroadcastCursorEntity current = msgBroadcastCursorMapper.selectById(userId);
        long currentSeq = current == null || current.getLastReadSeq() == null ? 0L : current.getLastReadSeq();
        if (targetSeq > currentSeq) {
            MsgBroadcastCursorEntity update = new MsgBroadcastCursorEntity();
            update.setUserId(userId);
            update.setLastReadSeq(targetSeq);
            update.setLastReadTime(now);
            msgBroadcastCursorMapper.updateById(update);
        }
    }

    /**
     * 计算广播已读目标序号：messageIds 为空时取当前最大序号，否则取其中广播消息的最大序号
     */
    private long resolveTargetSeq(List<String> messageIds) {
        if (CollUtil.isEmpty(messageIds)) {
            Long maxSeqNo = msgMessageMapper.selectMaxSeqNo();
            return maxSeqNo == null ? 0L : maxSeqNo;
        }
        List<String> validIds = messageIds.stream().filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(validIds)) {
            return 0L;
        }
        return msgMessageMapper.selectBatchIds(validIds).stream()
                .filter(message -> MsgTypeEnum.BROADCAST.getCode().equals(message.getMsgType()))
                .map(MsgMessageEntity::getSeqNo)
                .filter(Objects::nonNull)
                .max(Long::compareTo)
                .orElse(0L);
    }

    private long getLastReadSeq(String userId) {
        MsgBroadcastCursorEntity cursor = msgBroadcastCursorMapper.selectById(userId);
        return cursor == null || cursor.getLastReadSeq() == null ? 0L : cursor.getLastReadSeq();
    }

    private boolean isBroadcastRead(Long seqNo, long lastReadSeq) {
        return seqNo != null && seqNo <= lastReadSeq;
    }

    private Integer normalizeReadFlag(Integer readFlag) {
        return readFlag == null ? MsgConstants.READ_FLAG_UNREAD : readFlag;
    }

    private boolean isRecalled(MsgMessageEntity message) {
        return Objects.equals(message.getRecallFlag(), MsgConstants.RECALL_FLAG_YES);
    }

    /**
     * 按端解析跳转地址：PC 优先 jumpPathPc，APP 优先 jumpPathApp，均回退 jumpPath
     */
    private String resolveJumpPath(MsgMessageEntity message, boolean pcClient) {
        String path = pcClient ? message.getJumpPathPc() : message.getJumpPathApp();
        return StrUtil.isNotBlank(path) ? path : message.getJumpPath();
    }
}
