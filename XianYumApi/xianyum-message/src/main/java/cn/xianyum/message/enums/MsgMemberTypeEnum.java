package cn.xianyum.message.enums;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;

/**
 * 通知组成员类型
 *
 * <p>人员成员（USER/ROLE/ALL）产站内信并按档案解析渠道地址；
 * 渠道目标（TARGET）自带渠道+账号+地址，仅外发。
 * DEPT 为预留位，当前系统无组织架构表。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgMemberTypeEnum {

    USER("USER", "系统用户"),
    ROLE("ROLE", "角色"),
    ALL("ALL", "全员"),
    TARGET("TARGET", "渠道目标"),
    DEPT("DEPT", "部门（预留）");

    private final String code;
    private final String description;

    MsgMemberTypeEnum(String code, String description) {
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
     * 按 code 查找成员类型
     *
     * @param code 成员类型编码
     * @return 匹配的枚举，未匹配返回 null
     */
    public static MsgMemberTypeEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (MsgMemberTypeEnum memberType : values()) {
            if (memberType.code.equals(code)) {
                return memberType;
            }
        }
        return null;
    }

    /**
     * 校验并获取成员类型（必填且必须合法）
     *
     * @param code 成员类型编码
     * @return 成员类型
     */
    public static MsgMemberTypeEnum require(String code) {
        if (StrUtil.isBlank(code)) {
            throw new SoException("成员类型不能为空");
        }
        MsgMemberTypeEnum memberType = getByCode(code);
        if (memberType == null) {
            throw new SoException("成员类型不合法");
        }
        return memberType;
    }
}
