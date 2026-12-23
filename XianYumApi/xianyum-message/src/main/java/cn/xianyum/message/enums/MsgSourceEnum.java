package cn.xianyum.message.enums;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;

/**
 * 消息来源
 *
 * @author xianyum
 * @date: 2026-12-23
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

    /**
     * 按 code 查找消息来源
     *
     * @param code 消息来源编码
     * @return 匹配的枚举，未匹配返回 null
     */
    public static MsgSourceEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (MsgSourceEnum source : values()) {
            if (source.code.equals(code)) {
                return source;
            }
        }
        return null;
    }

    /**
     * 校验并获取消息来源（必填且必须合法）
     *
     * @param code 消息来源编码
     * @return 消息来源
     */
    public static MsgSourceEnum require(String code) {
        if (StrUtil.isBlank(code)) {
            throw new SoException("消息来源不能为空");
        }
        MsgSourceEnum source = getByCode(code);
        if (source == null) {
            throw new SoException("消息来源不合法");
        }
        return source;
    }
}
