package cn.xianyum.message.enums;

/**
 * 投递状态
 *
 * <p>投递记录只有成功与失败两种状态，中间语义一律用 {@link MsgErrorCodeEnum} 表达。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgDeliveryStatusEnum {

    /** 投递成功 */
    SUCCESS("SUCCESS", "投递成功"),

    /** 投递失败 */
    FAILED("FAILED", "投递失败");

    private final String code;
    private final String description;

    MsgDeliveryStatusEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
