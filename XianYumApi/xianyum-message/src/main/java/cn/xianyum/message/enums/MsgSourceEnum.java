package cn.xianyum.message.enums;

/**
 * 消息来源
 *
 * @author xianyum
 */
public enum MsgSourceEnum {

    BIZ("BIZ", "业务调用"),
    ADMIN("ADMIN", "管理端人工发送"),
    SYSTEM("SYSTEM", "系统内部");

    private final String code;
    private final String description;

    MsgSourceEnum(String code, String description) {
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
