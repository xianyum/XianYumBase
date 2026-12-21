package cn.xianyum.message.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.DateUtils;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgDeliveryMapper;
import cn.xianyum.message.dao.MsgInboxMapper;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.po.MsgDeliveryEntity;
import cn.xianyum.message.entity.po.MsgInboxEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.request.MsgMessagePageRequest;
import cn.xianyum.message.entity.response.MsgMessageDetailResponse;
import cn.xianyum.message.entity.response.MsgMessageSummaryResponse;
import cn.xianyum.message.entity.response.MsgReceiverSummaryResponse;
import cn.xianyum.message.enums.MsgTypeEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.message.service.MsgAdminMessageService;
import cn.xianyum.message.service.MsgUnreadService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端消息管理服务实现
 */
@Service
public class MsgAdminMessageServiceImpl implements MsgAdminMessageService {

    @Autowired
    private MsgMessageMapper msgMessageMapper;

    @Autowired
    private MsgInboxMapper msgInboxMapper;

    @Autowired
    private MsgDeliveryMapper msgDeliveryMapper;

    @Autowired
    private MsgUnreadService msgUnreadService;

    @Autowired
    private MessageFacade messageFacade;

    /**
     * 分页查询消息，支持事件、类型、来源、撤回状态与创建时间筛选
     *
     * @param request 分页查询请求
     * @return 消息分页数据
     */
    @Override
    public PageResponse<MsgMessageSummaryResponse> getPage(MsgMessagePageRequest request) {
        Page<MsgMessageEntity> page = new Page<>(request.getPageNum(), request.getPageSize());
        LocalDateTime startTime = DateUtils.parseFlexible(request.getStartTime());
        LocalDateTime endTime = DateUtils.parseFlexible(request.getEndTime());
        LambdaQueryWrapper<MsgMessageEntity> queryWrapper = Wrappers.<MsgMessageEntity>lambdaQuery()
                .eq(StrUtil.isNotBlank(request.getEventCode()), MsgMessageEntity::getEventCode, request.getEventCode())
                .eq(StrUtil.isNotBlank(request.getMsgType()), MsgMessageEntity::getMsgType, request.getMsgType())
                .eq(StrUtil.isNotBlank(request.getSource()), MsgMessageEntity::getSource, request.getSource())
                .eq(request.getRecallFlag() != null, MsgMessageEntity::getRecallFlag, request.getRecallFlag())
                .ge(startTime != null, MsgMessageEntity::getCreateTime, startTime)
                .le(endTime != null, MsgMessageEntity::getCreateTime, endTime)
                .orderByDesc(MsgMessageEntity::getId);
        IPage<MsgMessageEntity> pageResult = msgMessageMapper.selectPage(page, queryWrapper);
        return PageResponse.of(pageResult, MsgMessageSummaryResponse.class);
    }

    /**
     * 查询消息详情，补齐正文、变量原文与跳转字段
     *
     * @param id 消息ID
     * @return 消息详情
     */
    @Override
    public MsgMessageDetailResponse getById(String id) {
        MsgMessageEntity entity = msgMessageMapper.selectById(id);
        if (entity == null) {
            throw new SoException("消息不存在");
        }
        MsgMessageDetailResponse response = BeanUtil.toBean(entity, MsgMessageDetailResponse.class);
        response.setJumpPath(entity.getJumpPath());
        response.setJumpPathApp(entity.getJumpPathApp());
        response.setJumpPathPc(entity.getJumpPathPc());
        response.setVariables(entity.getVariables());
        response.setIdemKey(entity.getIdemKey());
        response.setRecallable(resolveRecallable(entity));
        return response;
    }

    /**
     * 判断消息是否可撤回：已达撤回状态不可撤回，定向消息无站内信收件人时撤回无意义
     *
     * @param entity 消息实体
     * @return true-可撤回
     */
    private boolean resolveRecallable(MsgMessageEntity entity) {
        if (Integer.valueOf(MsgConstants.RECALL_FLAG_YES).equals(entity.getRecallFlag())) {
            return false;
        }
        if (MsgTypeEnum.DIRECT.getCode().equals(entity.getMsgType())) {
            return entity.getReceiverCount() != null && entity.getReceiverCount() > 0;
        }
        return true;
    }

    /**
     * 查询消息收件概况，广播消息不统计逐人已读
     *
     * @param id 消息ID
     * @return 收件概况
     */
    @Override
    public MsgReceiverSummaryResponse getReceiverSummary(String id) {
        MsgMessageEntity message = msgMessageMapper.selectById(id);
        if (message == null) {
            throw new SoException("消息不存在");
        }
        MsgReceiverSummaryResponse response = new MsgReceiverSummaryResponse();
        response.setMsgType(message.getMsgType());
        if (MsgTypeEnum.DIRECT.getCode().equals(message.getMsgType())) {
            long receiverCount = message.getReceiverCount() == null ? 0L : message.getReceiverCount().longValue();
            response.setReceiverCount(receiverCount);
            response.setReadCount(countInbox(id, MsgConstants.READ_FLAG_READ));
            response.setUnreadCount(countInbox(id, MsgConstants.READ_FLAG_UNREAD));
            if (receiverCount == 0L) {
                response.setNote(MsgConstants.DIRECT_EXTERNAL_ONLY_NOTE);
            }
        } else if (MsgTypeEnum.BROADCAST.getCode().equals(message.getMsgType())) {
            response.setNote(MsgConstants.BROADCAST_READ_NOTE);
        }
        return response;
    }

    /**
     * 撤回消息，消息不存在时抛出异常
     *
     * @param id 消息ID
     */
    @Override
    public void recall(String id) {
        if (!messageFacade.recall(id)) {
            throw new SoException("消息不存在");
        }
    }

    /**
     * 删除消息：物理删除，仅已撤回或定向发送的消息可删除，同时删除关联的投递记录与收件记录
     *
     * @param ids 消息ID数组
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByIds(String[] ids) {
        if (ids == null || ids.length == 0) {
            return;
        }
        List<MsgMessageEntity> messages = msgMessageMapper.selectBatchIds(Arrays.asList(ids));
        if (CollUtil.isEmpty(messages)) {
            return;
        }
        for (MsgMessageEntity message : messages) {
            boolean recalled = Integer.valueOf(MsgConstants.RECALL_FLAG_YES).equals(message.getRecallFlag());
            boolean direct = MsgTypeEnum.DIRECT.getCode().equals(message.getMsgType());
            if (!recalled && !direct) {
                throw new SoException("仅已撤回或定向发送的消息可以删除");
            }
        }
        List<String> messageIds = messages.stream()
                .map(MsgMessageEntity::getId)
                .collect(Collectors.toList());
        Map<String, MsgMessageEntity> messageMap = messages.stream()
                .collect(Collectors.toMap(MsgMessageEntity::getId, Function.identity()));
        // 未撤回的定向消息，删除未读收件记录需同步回退收件人的未读计数
        List<MsgInboxEntity> inboxList = msgInboxMapper.selectList(Wrappers.<MsgInboxEntity>lambdaQuery()
                .in(MsgInboxEntity::getMessageId, messageIds));
        Map<String, Long> unreadCountMap = inboxList.stream()
                .filter(inbox -> Integer.valueOf(MsgConstants.READ_FLAG_UNREAD).equals(inbox.getReadFlag()))
                .filter(inbox -> {
                    MsgMessageEntity message = messageMap.get(inbox.getMessageId());
                    return message != null
                            && !Integer.valueOf(MsgConstants.RECALL_FLAG_YES).equals(message.getRecallFlag());
                })
                .filter(inbox -> StrUtil.isNotBlank(inbox.getUserId()))
                .collect(Collectors.groupingBy(MsgInboxEntity::getUserId, Collectors.counting()));
        msgDeliveryMapper.delete(Wrappers.<MsgDeliveryEntity>lambdaQuery()
                .in(MsgDeliveryEntity::getMessageId, messageIds));
        msgInboxMapper.delete(Wrappers.<MsgInboxEntity>lambdaQuery()
                .in(MsgInboxEntity::getMessageId, messageIds));
        msgMessageMapper.deleteByIds(messageIds);
        unreadCountMap.forEach((userId, count) -> msgUnreadService.decreaseDirect(userId, count.intValue()));
        boolean hasBroadcast = messages.stream()
                .anyMatch(message -> MsgTypeEnum.BROADCAST.getCode().equals(message.getMsgType()));
        if (hasBroadcast) {
            msgUnreadService.invalidateBroadcastUnread();
        }
    }

    /**
     * 统计指定消息在收件记录中的已读状态数量
     *
     * @param messageId 消息ID
     * @param readFlag  已读标记：0-未读 1-已读
     * @return 数量
     */
    private Long countInbox(String messageId, int readFlag) {
        return msgInboxMapper.selectCount(Wrappers.<MsgInboxEntity>lambdaQuery()
                .eq(MsgInboxEntity::getMessageId, messageId)
                .eq(MsgInboxEntity::getReadFlag, readFlag));
    }
}
