package cn.xianyum.message.enums;

/**
 * 渠道模板内容格式
 *
 * @author xianyum
 */
public enum MsgContentFormatEnum {

    TEXT("TEXT", "纯文本"),
    HTML("HTML", "HTML"),
    MARKDOWN("MARKDOWN", "Markdown"),
    JSON("JSON", "JSON");

    private final String code;
    private final String description;

    MsgContentFormatEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static MsgContentFormatEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (MsgContentFormatEnum format : values()) {
            if (format.code.equals(code)) {
                return format;
            }
        }
        return null;
    }
}
