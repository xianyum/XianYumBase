package cn.xianyum.message.dao;

import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.vo.MsgEventMessageCountVo;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * 消息主表 Mapper
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgMessageMapper extends BaseMapper<MsgMessageEntity> {

    /**
     * 查询当前最大广播序号，用于 Redis 序号丢失时恢复
     */
    Long selectMaxSeqNo();

    /**
     * 按事件编码统计消息发送量，用于首页消息事件分布
     *
     * @return 事件编码与消息数量，按消息数量倒序
     */
    List<MsgEventMessageCountVo> selectEventMessageCount();
}
