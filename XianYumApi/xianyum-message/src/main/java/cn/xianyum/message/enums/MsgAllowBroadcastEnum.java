package cn.xianyum.message.enums;

import cn.xianyum.common.exception.SoException;

/**
 * 事件是否允许广播
 *
 * @author xianyum
 * @date: 2026-12-23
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

    /**
     * 校验并获取是否允许广播（必填且必须合法）
     *
     * @param code 是否允许广播编码
     * @return 是否允许广播枚举
     */
    public static MsgAllowBroadcastEnum require(Integer code) {
        if (code == null) {
            throw new SoException("是否允许广播不能为空");
        }
        MsgAllowBroadcastEnum item = getByCode(code);
        if (item == null) {
            throw new SoException("是否允许广播只能为0或1");
        }
        return item;
    }
}
