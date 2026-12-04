package cn.xianyum.sheduler.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.sheduler.entity.request.JobLogRequest;
import cn.xianyum.sheduler.entity.response.JobLogCountResponse;
import cn.xianyum.sheduler.entity.response.JobLogResponse;

public interface JobLogService {

	PageResponse<JobLogResponse> getPage(JobLogRequest request);

	JobLogResponse getById(Long id);

	Integer save(JobLogRequest request);

	Integer update(JobLogRequest request);

	void deleteById(String[] ids);

	/**
	 * 清空日志
	 * @param
	 */
	void truncateLog();

	Long getJobLogCount();

	/**
	 * 统计执行成功、失败数量
	 * @param request 支持jobName、jobHandler筛选
	 * @return 成功、失败数量
	 */
	JobLogCountResponse getStatusCount(JobLogRequest request);
}
