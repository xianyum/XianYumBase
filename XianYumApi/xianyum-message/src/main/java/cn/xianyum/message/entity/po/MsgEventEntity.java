package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 消息事件定义(msg_event)
 *
 * <p>事件定义数据化，新增事件只插数据不改代码。标题/正文/跳转均为 {var} 模板，
 * 渲染结果固化到 msg_message。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_event")
public class MsgEventEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 事件编码，全局唯一 */
    private String eventCode;

    /** 事件名称 */
    private String eventName;

    /** 业务域，用于分类与跳转参数 bizType */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String bizType;

    /** 默认标题模板 */
    private String defaultTitle;

    /** 默认正文模板 */
    private String defaultContent;

    /** 默认摘要模板，为空时截取正文前 100 字 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String defaultSummary;

    /** 通用跳转模板，绝对地址或以 {变量} 提供完整地址，两端共用 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String defaultJumpPath;

    /** uniapp 端跳转模板（相对路由），为空回退 defaultJumpPath */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String defaultJumpPathApp;

    /** PC 端跳转模板（相对路由），为空回退 defaultJumpPath */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String defaultJumpPathPc;

    /** 变量定义 JSON 数组 [{name,type,required,description,example}]，此处按原始 JSON 字符串存储 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String variableSchema;

    /** 是否允许广播：0-否 1-是 */
    private Integer allowBroadcast;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 备注 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
}
