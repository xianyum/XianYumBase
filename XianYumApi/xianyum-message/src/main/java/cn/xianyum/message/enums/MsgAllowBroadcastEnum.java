package cn.xianyum.message.enums;

/**
 * 事件是否允许广播
 *
 * @author xianyum
 */
public enum MsgAllowBroadcastEnum {

    NO(0, "不允许"),

    YES(1, "允许");

    private final Integer code;
    private final String description;

    MsgAllowBroadcastEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public Integer getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static MsgAllowBroadcastEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MsgAllowBroadcastEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
