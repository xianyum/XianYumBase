package cn.xianyum.sheduler.dao;

import cn.xianyum.sheduler.entity.po.JobLogEntity;
import cn.xianyum.sheduler.entity.response.JobLogCountResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

public interface JobLogMapper extends BaseMapper<JobLogEntity> {

    void truncateLog();

    /**
     * 统计执行成功、失败数量
     * @param jobName 任务名称，模糊匹配
     * @param jobHandler 任务handler，模糊匹配
     * @return 成功、失败数量
     */
    JobLogCountResponse selectStatusCount(@Param("jobName") String jobName, @Param("jobHandler") String jobHandler);
}
