package cn.xianyum.extension.infra.task;

import cn.hutool.core.collection.CollUtil;
import cn.xianyum.common.annotation.JobHandler;
import cn.xianyum.common.enums.ReturnT;
import cn.xianyum.common.handler.IJobHandler;
import cn.xianyum.common.utils.SchedulerTool;
import cn.xianyum.extension.dao.EvTripMapper;
import cn.xianyum.extension.entity.po.EvTripEntity;
import cn.xianyum.extension.entity.request.EvDriveRecordsRequest;
import cn.xianyum.extension.entity.response.EvDriveRecordsResponse;
import cn.xianyum.extension.service.EvDriveRecordsService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@JobHandler("evDriveRecordsDailyTask")
public class EvDriveRecordsTask implements IJobHandler {

    @Resource
    private EvTripMapper evTripMapper;

    @Resource
    private EvDriveRecordsService evDriveRecordsService;

    @Override
    public ReturnT execute(Map<String, String> jobParamsMap, SchedulerTool tool) throws Exception {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDateTime yesterdayStart = yesterday.atStartOfDay();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        tool.info("开始统计行车记录，统计时间范围：" + yesterdayStart + " ~ " + todayStart);
        LambdaQueryWrapper<EvTripEntity> queryWrapper = Wrappers.<EvTripEntity>lambdaQuery()
                .ge(EvTripEntity::getTripStartTime, yesterdayStart)
                .lt(EvTripEntity::getTripStartTime, todayStart);
        List<EvTripEntity> tripList = evTripMapper.selectList(queryWrapper);
        tool.info("查询到行程数据 " + tripList.size() + " 条");
        if (CollUtil.isEmpty(tripList)) {
            return ReturnT.SUCCESS;
        }
        BigDecimal totalDistance = BigDecimal.ZERO;
        BigDecimal totalElectricity = BigDecimal.ZERO;
        for (EvTripEntity trip : tripList) {
            if (trip.getStartOdometer() != null && trip.getEndOdometer() != null) {
                BigDecimal tripDistance = trip.getEndOdometer().subtract(trip.getStartOdometer());
                if (tripDistance.compareTo(BigDecimal.ZERO) > 0) {
                    totalDistance = totalDistance.add(tripDistance);
                }
            } else {
                tool.warn("行程[" + trip.getId() + "]缺少里程数据，已跳过里程累加");
            }
            if (trip.getTripConsumeKwh() != null) {
                totalElectricity = totalElectricity.add(trip.getTripConsumeKwh());
            }
        }
        int distanceKm = totalDistance.intValue();
        tool.info("统计完成，总里程：" + distanceKm + "km，总耗电量：" + totalElectricity + "kWh");
        if (distanceKm <= 0 && totalElectricity.compareTo(BigDecimal.ZERO) <= 0) {
            tool.warn("总里程和总耗电量均为0，无需生成行车记录");
            return ReturnT.SUCCESS;
        }

        Date driveDate = Date.from(yesterdayStart.atZone(ZoneId.systemDefault()).toInstant());
        EvDriveRecordsResponse existing = evDriveRecordsService.selectByDay(driveDate);
        if (existing != null) {
            return ReturnT.SUCCESS;
        }
        EvDriveRecordsRequest request = new EvDriveRecordsRequest();
        request.setDriveDate(driveDate);
        request.setDistanceKm(distanceKm);
        request.setElectricityConsumed(totalElectricity);
        evDriveRecordsService.save(request);
        return ReturnT.SUCCESS;
    }
}
