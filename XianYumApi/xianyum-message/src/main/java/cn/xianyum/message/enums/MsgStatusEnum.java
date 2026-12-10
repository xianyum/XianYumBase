package cn.xianyum.message.enums;

/**
 * 消息中心配置状态
 *
 * @author xianyum
 */
public enum MsgStatusEnum {

    /** 启用 */
    ENABLED(0, "启用"),

    /** 禁用 */
    DISABLED(1, "禁用");

    private final Integer code;
    private final String description;

    MsgStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public Integer getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static MsgStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MsgStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
