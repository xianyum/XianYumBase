package cn.xianyum.sheduler.service.impl;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.exception.SoException;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.sheduler.dao.JobLogMapper;
import cn.xianyum.sheduler.entity.po.JobLogEntity;
import cn.xianyum.sheduler.entity.request.JobLogRequest;
import cn.xianyum.sheduler.entity.response.JobLogCountResponse;
import cn.xianyum.sheduler.entity.response.JobLogResponse;
import cn.xianyum.sheduler.service.JobLogService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

@Service
@Slf4j
public class JobLogServiceImpl implements JobLogService {

	@Autowired
	private JobLogMapper jobLogMapper;

	@Override
	public PageResponse<JobLogResponse> getPage(JobLogRequest request) {
		Page<JobLogEntity> page = new Page<>(request.getPageNum(),request.getPageSize());
		LambdaQueryWrapper<JobLogEntity> queryWrapper = Wrappers.<JobLogEntity>lambdaQuery()
				.select(JobLogEntity.class, field -> !"log_message".equals(field.getColumn()))
				.eq(null != request.getStatus(),JobLogEntity::getStatus,request.getStatus())
				.eq(null != request.getJobId(),JobLogEntity::getJobId,request.getJobId())
				.like(StrUtil.isNotEmpty(request.getJobName()),JobLogEntity::getJobName,request.getJobName())
				.like(StrUtil.isNotEmpty(request.getJobHandler()),JobLogEntity::getJobHandler,request.getJobHandler())
				.orderByDesc(JobLogEntity::getStartTime);
		IPage<JobLogEntity> pageResult = jobLogMapper.selectPage(page,queryWrapper);
		return PageResponse.of(pageResult,JobLogResponse.class);
	}

	@Override
	public JobLogResponse getById(Long id) {

		if(null == id){
			throw new SoException("id不能为空");
		}
		JobLogEntity result = jobLogMapper.selectById(id);
		JobLogResponse response = BeanUtil.toBean(result, JobLogResponse.class);
		return response;

	}

	@Override
	public Integer save(JobLogRequest request) {

		JobLogEntity bean = BeanUtil.toBean(request,JobLogEntity.class);
		return jobLogMapper.insert(bean);

	}

	@Override
	public Integer update(JobLogRequest request) {

		if(null == request.getId()){
			throw new SoException("id不能为空");
		}
		JobLogEntity bean = BeanUtil.toBean(request,JobLogEntity.class);
		return jobLogMapper.updateById(bean);

	}

	@Override
	public void deleteById(String[] ids) {

		if(null == ids || ids.length == 0){
			throw new SoException("id不能为空");
		}
		for (String id : ids){
			jobLogMapper.deleteById(id);
		}
	}

	@Override
	public void truncateLog() {
		jobLogMapper.truncateLog();
	}

	@Override
	public Long getJobLogCount() {
		return jobLogMapper.selectCount(null);
	}

	@Override
	public JobLogCountResponse getStatusCount(JobLogRequest request) {
		return jobLogMapper.selectStatusCount(request.getJobName(), request.getJobHandler());
	}
}
