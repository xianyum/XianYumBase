package cn.xianyum.message.dao;

import cn.xianyum.message.entity.po.MsgInboxEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 定向消息收件记录 Mapper
 */
public interface MsgInboxMapper extends BaseMapper<MsgInboxEntity> {

    /**
     * 批量写入收件记录，命中 (message_id, user_id) 唯一索引时忽略
     */
    int insertBatch(@Param("list") List<MsgInboxEntity> list);
}
