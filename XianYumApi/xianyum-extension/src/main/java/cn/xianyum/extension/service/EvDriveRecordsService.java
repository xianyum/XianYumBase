package cn.xianyum.extension.service;

import cn.xianyum.extension.entity.po.EvAutoReportEntity;
import cn.xianyum.extension.entity.request.EvAutoReportRequest;
import cn.xianyum.extension.entity.request.EvDriveRecordsRequest;
import cn.xianyum.extension.entity.response.EvAutoReportResponse;
import cn.xianyum.extension.entity.response.EvDriveRecordsAppReportResponse;
import cn.xianyum.extension.entity.response.EvDriveRecordsResponse;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.extension.entity.response.EvDriveRecordsSummaryResponse;
import com.alibaba.fastjson2.JSONObject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 新能源车行驶记录(EvDriveRecords)service层
 *
 * @author zhangwei
 * @since 2025-03-06 20:43:40
 */
public interface EvDriveRecordsService {

    PageResponse<EvDriveRecordsResponse> getPage(EvDriveRecordsRequest request);

    EvDriveRecordsResponse getById(Long id);

    Integer save(EvDriveRecordsRequest request);

    Integer update(EvDriveRecordsRequest request);

    Integer deleteById(Long[] ids);

    /**
     * 校验重复数据
     * @param request
     */
    void checkForDuplicateData(EvDriveRecordsRequest request);

    List<Map<String, Object>> getReportLineData(EvDriveRecordsRequest request);

    /**
     * 判断是否异常数据
     * @param electricityPerKm
     * @return
     */
    boolean checkNormalStatus(BigDecimal electricityPerKm);

    /**
     * 获取某一天的驾驶数据
     * @param driveDate
     * @return
     */
    EvDriveRecordsResponse selectByDay(LocalDate driveDate);

    /**
     * 获取app汇总数据
     * @return
     */
    EvDriveRecordsAppReportResponse getAppSummaryData();

    /**
     * 根据开始时间和结束时间查询汇总数据
     * @param startTime
     * @param endTime
     * @return
     */
    EvDriveRecordsSummaryResponse queryEvDriveRecordsSummary(String startTime, String endTime);

    /**
     * 行驶记录AI分析
     * @return
     */
    String aiAnalysis();

    /**
     * 保存自动上报数据
     * @param request
     */
    void saveAutoReportData(EvAutoReportRequest request);

    /**
     * 获取车辆当前位置信息
     * @return
     */
    EvAutoReportResponse getCurrentLocation();
}
