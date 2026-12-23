package cn.xianyum.extension.infra.task;

import cn.xianyum.common.annotation.JobHandler;
import cn.xianyum.common.constant.Constants;
import cn.xianyum.common.enums.ReturnT;
import cn.xianyum.common.enums.SystemConstantKeyEnum;
import cn.xianyum.common.enums.YesOrNoEnum;
import cn.xianyum.common.handler.IJobHandler;
import cn.xianyum.common.utils.*;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;


/**
 * 中国法定节假日获取
 * @author zhangwei
 * @date 2025/3/14 20:38
 */
@JobHandler("holidayCnTask")
@Slf4j
public class HolidayCnTask implements IJobHandler {

    @Override
    public ReturnT execute(Map<String, String> jobParamsMap, SchedulerTool tool) throws Exception {
        String year = DateUtils.format(LocalDateTime.now(), DatePattern.NORM_YEAR_PATTERN);
        String formatHolidayUrl = String.format(Constants.HOLIDAY_URL, year,System.currentTimeMillis());
        Map<String, String> headers = new HashMap<>();
        headers.put("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        String result = HttpUtils.get(formatHolidayUrl, headers);
        if(StrUtil.isEmpty(result)){
            return ReturnT.FAILURE;
        }
        JSONObject jsonObject = JSONObject.parseObject(result);
        String holidayJson = jsonObject.getString("holiday");
        if(StrUtil.isNotBlank(holidayJson)){
            SystemConstantUtils.saveSystemConstant(SystemConstantKeyEnum.HOLIDAY_CN,holidayJson,YesOrNoEnum.YES.getStatus());
        }
        return ReturnT.SUCCESS;
    }
}
