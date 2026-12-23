package cn.xianyum.message.enums;

import cn.xianyum.common.exception.SoException;

/**
 * 消息中心配置状态
 *
 * @author xianyum
 * @date: 2026-12-23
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

    /**
     * 校验并获取配置状态（必填且必须合法）
     *
     * @param code 状态编码
     * @return 配置状态
     */
    public static MsgStatusEnum require(Integer code) {
        if (code == null) {
            throw new SoException("状态不能为空");
        }
        MsgStatusEnum status = getByCode(code);
        if (status == null) {
            throw new SoException("状态只能为0或1");
        }
        return status;
    }
}
