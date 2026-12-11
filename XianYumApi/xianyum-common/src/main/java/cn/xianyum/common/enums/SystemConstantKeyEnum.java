package cn.xianyum.common.enums;

/**
 * @author zhangwei
 * @date 2025/3/14 20:43
 *
 */
public enum SystemConstantKeyEnum {

    SYSTEM("system","系统设置"),
    XIAN_YU_CLIENT("xianyu_client","获取咸鱼客户端信息"),
    BAIDU_AI_OCR("baidu_ai_ocr","百度ai开放平台ocr识别"),
    HAO_KA_LOT_LOGIN_INFO("hao_ka_lot_login_info","172号卡平台登录账号和密码"),
    GOLD_CONFIG("gold_config","金价接口配置"),
    HOLIDAY_CN("holiday_cn","中国法定节假日"),
    ELECTRICITY_PER_KM_THRESHOLD("electricity_per_km_threshold","百公里电耗阀值"),
    CAPTCHA_TYPE("captcha_type","验证码类型"),
    OPEN_AI_MODEL("open_ai_model","OpenAi模型"),
    FN_OS_MESSAGE_CODE("fn_os_message_code","飞牛消息推送编码"),
    GRAFANA_MESSAGE_CODE("grafana_message_code","grafana消息推送编码"),
    VEHICLE_CHARGING_UNIT_PRICE("vehicle_charging_unit_price","车辆充电单价"),
    FISH_TANK_CONFIG("fish_tank_config","鱼缸配置"),
    MESSAGE_ACCOUNT_REQUIRED_CHANNELS("message_account_required_channels","消息中心需绑定渠道账号的渠道类型（逗号分隔）");

    private String key;
    private String desc;

    SystemConstantKeyEnum(String key, String desc) {
        this.key = key;
        this.desc = desc;
    }

    public String getKey() {
        return key;
    }

    public String getDesc() {
        return desc;
    }
}
