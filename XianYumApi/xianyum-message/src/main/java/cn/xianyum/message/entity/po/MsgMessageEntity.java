package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息主表(msg_message)
 *
 * <p>站内信内容真相，定向与广播共用；渲染后的内容固化，模板变更不影响历史消息。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_message")
public class MsgMessageEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 事件编码 */
    private String eventCode;

    /** 消息类型：DIRECT-定向（写扩散）/ BROADCAST-广播（读扩散） */
    private String msgType;

    /** 广播序号，仅 BROADCAST 使用 */
    private Long seqNo;

    /** 业务类型，C 端跳转参数 bizType */
    private String bizType;

    /** 业务主键，C 端跳转参数 bizId */
    private String bizId;

    /** 渲染后的标题 */
    private String title;

    /** 列表摘要 */
    private String summary;

    /** 渲染后的正文 */
    private String content;

    /** 渲染正文格式快照：TEXT/HTML/MARKDOWN/JSON，投递时决定渠道如何处理正文 */
    private String contentFormat;

    /** 渲染后的通用跳转地址（绝对地址） */
    private String jumpPath;

    /** 渲染后的 uniapp 端跳转地址（相对路由） */
    private String jumpPathApp;

    /** 渲染后的 PC 端跳转地址（相对路由） */
    private String jumpPathPc;

    /** 渲染入参原文，按原始 JSON 字符串存储 */
    private String variables;

    /** 幂等键，为空表示不做幂等 */
    private String idemKey;

    /** 来源：BIZ-业务调用 / ADMIN-管理端人工发送 / SYSTEM-系统内部 */
    private String source;

    /** 管理端人工发送时的发送人用户ID */
    private String senderId;

    /** 定向收件人数，广播固定 0 */
    private Integer receiverCount;

    /** 是否已撤回：0-否 1-是 */
    private Integer recallFlag;

    /** 撤回时间 */
    private LocalDateTime recallTime;

    /** 撤回操作人ID */
    private String recallBy;
}
