package cn.xianyum.message.dao;

import cn.xianyum.message.entity.po.MsgUnreadCounterEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 未读计数器 Mapper
 */
public interface MsgUnreadCounterMapper extends BaseMapper<MsgUnreadCounterEntity> {

    /**
     * 批量增加定向未读数，无记录时初始化
     */
    int increaseDirect(@Param("userIds") List<String> userIds, @Param("delta") int delta);

    /**
     * 减少定向未读数，结果不小于 0
     */
    int decreaseDirect(@Param("userId") String userId, @Param("delta") int delta);
}
