package cn.xianyum.message.dao;

import cn.xianyum.message.entity.po.MsgMessageEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 消息主表 Mapper
 */
public interface MsgMessageMapper extends BaseMapper<MsgMessageEntity> {

    /**
     * 查询当前最大广播序号，用于 Redis 序号丢失时恢复
     */
    Long selectMaxSeqNo();
}
