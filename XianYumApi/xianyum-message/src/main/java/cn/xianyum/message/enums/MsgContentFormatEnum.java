package cn.xianyum.message.enums;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;

/**
 * 渠道模板内容格式
 *
 * @author xianyum
 * @date: 2026-12-23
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

    /**
     * 校验并获取正文格式（必填且必须合法）
     *
     * @param code 正文格式编码
     * @return 正文格式
     */
    public static MsgContentFormatEnum require(String code) {
        if (StrUtil.isBlank(code)) {
            throw new SoException("正文格式不能为空");
        }
        MsgContentFormatEnum format = getByCode(code);
        if (format == null) {
            throw new SoException("正文格式不合法");
        }
        return format;
    }
}
