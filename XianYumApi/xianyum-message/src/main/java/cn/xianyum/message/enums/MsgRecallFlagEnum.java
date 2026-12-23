package cn.xianyum.message.enums;

/**
 * 消息撤回标记
 *
 * <p>对应 msg_message.recall_flag：0-未撤回，1-已撤回。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgRecallFlagEnum {

    /** 未撤回 */
    NO(0, "未撤回"),

    /** 已撤回 */
    YES(1, "已撤回");

    /** 标记编码 */
    private final Integer code;

    /** 标记描述 */
    private final String description;

    MsgRecallFlagEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public Integer getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 判断撤回标记是否为已撤回
     *
     * @param code 撤回标记编码
     * @return true 表示已撤回
     */
    public static boolean isRecalled(Integer code) {
        return YES.code.equals(code);
    }
}
