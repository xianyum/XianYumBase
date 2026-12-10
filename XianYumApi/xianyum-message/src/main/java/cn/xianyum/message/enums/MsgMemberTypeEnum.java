package cn.xianyum.message.enums;

/**
 * 通知组成员类型
 *
 * <p>人员成员（USER/ROLE/ALL）产站内信并按档案解析渠道地址；
 * 渠道目标（TARGET）自带渠道+账号+地址，仅外发。
 * DEPT 为预留位，当前系统无组织架构表。</p>
 *
 * @author xianyum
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
}
