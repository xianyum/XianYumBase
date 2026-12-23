package cn.xianyum.message.dao;

import cn.xianyum.message.entity.po.MsgUnreadCounterEntity;
import cn.xianyum.message.entity.request.MsgUnreadIncreaseRequest;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * 未读计数器 Mapper
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgUnreadCounterMapper extends BaseMapper<MsgUnreadCounterEntity> {

    /**
     * 批量增加定向未读数，无记录时初始化
     *
     * @param request 定向未读数批量增加请求
     * @return 受影响行数
     */
    int increaseDirect(MsgUnreadIncreaseRequest request);

    /**
     * 减少定向未读数，结果不小于 0
     *
     * @param userId 用户ID
     * @param delta  减量
     * @return 受影响行数
     */
    int decreaseDirect(@Param("userId") String userId, @Param("delta") int delta);
}
