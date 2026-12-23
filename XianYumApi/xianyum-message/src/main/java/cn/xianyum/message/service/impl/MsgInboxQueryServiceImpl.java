package cn.xianyum.message.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.dao.MsgInboxMapper;
import cn.xianyum.message.dao.MsgMessageMapper;
import cn.xianyum.message.entity.po.MsgInboxEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.vo.MsgCursorPage;
import cn.xianyum.message.enums.MsgRecallFlagEnum;
import cn.xianyum.message.enums.MsgTypeEnum;
import cn.xianyum.message.service.MsgInboxQueryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信游标查询服务实现
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Service
public class MsgInboxQueryServiceImpl implements MsgInboxQueryService {

    @Resource
    private MsgInboxMapper msgInboxMapper;

    @Resource
    private MsgMessageMapper msgMessageMapper;

    @Override
    public MsgCursorPage<MsgInboxEntity> pageDirect(String userId, String cursorId, int size, Integer readFlag) {
        if (StrUtil.isBlank(userId)) {
            throw new SoException("userId不能为空");
        }
        int pageSize = normalizeSize(size);
        LocalDateTime cursorTime = null;
        if (StrUtil.isNotBlank(cursorId)) {
            MsgInboxEntity cursorInbox = msgInboxMapper.selectById(cursorId);
            if (cursorInbox == null || !userId.equals(cursorInbox.getUserId())) {
                throw new SoException("游标无效");
            }
            cursorTime = cursorInbox.getCreateTime();
        }
        LambdaQueryWrapper<MsgInboxEntity> wrapper = Wrappers.<MsgInboxEntity>lambdaQuery()
                .eq(MsgInboxEntity::getUserId, userId)
                .eq(readFlag != null, MsgInboxEntity::getReadFlag, readFlag)
                .orderByDesc(MsgInboxEntity::getCreateTime)
                .orderByDesc(MsgInboxEntity::getId);
        if (cursorTime != null) {
            LocalDateTime finalCursorTime = cursorTime;
            wrapper.and(w -> w.lt(MsgInboxEntity::getCreateTime, finalCursorTime)
                    .or(o -> o.eq(MsgInboxEntity::getCreateTime, finalCursorTime)
                            .lt(MsgInboxEntity::getId, cursorId)));
        }
        Page<MsgInboxEntity> page = msgInboxMapper.selectPage(new Page<>(1, pageSize + 1, false), wrapper);
        List<MsgInboxEntity> list = page.getRecords();
        boolean hasMore = list.size() > pageSize;
        if (hasMore) {
            list = list.subList(0, pageSize);
        }
        MsgCursorPage<MsgInboxEntity> result = new MsgCursorPage<>();
        result.setList(list);
        result.setHasMore(hasMore);
        result.setNextCursor(list.isEmpty() ? null : list.get(list.size() - 1).getId());
        return result;
    }

    @Override
    public MsgCursorPage<MsgMessageEntity> pageBroadcast(Long cursorSeq, int size) {
        int pageSize = normalizeSize(size);
        LambdaQueryWrapper<MsgMessageEntity> wrapper = Wrappers.<MsgMessageEntity>lambdaQuery()
                .eq(MsgMessageEntity::getMsgType, MsgTypeEnum.BROADCAST.getCode())
                .eq(MsgMessageEntity::getRecallFlag, MsgRecallFlagEnum.NO.getCode())
                .lt(cursorSeq != null, MsgMessageEntity::getSeqNo, cursorSeq)
                .orderByDesc(MsgMessageEntity::getSeqNo);
        Page<MsgMessageEntity> page = msgMessageMapper.selectPage(new Page<>(1, pageSize + 1, false), wrapper);
        List<MsgMessageEntity> list = page.getRecords();
        boolean hasMore = list.size() > pageSize;
        if (hasMore) {
            list = list.subList(0, pageSize);
        }
        MsgCursorPage<MsgMessageEntity> result = new MsgCursorPage<>();
        result.setList(list);
        result.setHasMore(hasMore);
        result.setNextCursor(list.isEmpty() ? null : String.valueOf(list.get(list.size() - 1).getSeqNo()));
        return result;
    }

    /**
     * 归一化游标分页单页大小：必须大于 0，且不超过单页上限
     *
     * @param size 请求的单页大小
     * @return 归一化后的单页大小
     */
    private int normalizeSize(int size) {
        if (size <= 0) {
            throw new SoException("size必须大于0");
        }
        return Math.min(size, MsgConstants.MAX_PAGE_SIZE);
    }
}
