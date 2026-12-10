package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 渠道模板表(msg_template)
 *
 * <p>同一事件在不同渠道的模板覆盖，缺失字段回退 msg_event 默认模板。</p>
 */
@Data
@TableName(value = "msg_template")
public class MsgTemplateEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 事件编码 */
    private String eventCode;

    /** 渠道类型 */
    private String channelType;

    /** 渠道标题模板，为空回退事件默认 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String titleTemplate;

    /** 渠道正文模板，为空回退事件默认 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String contentTemplate;

    /** 渠道摘要模板，为空回退事件默认 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String summaryTemplate;

    /** 渠道外发链接模板，仅允许绝对地址，为空回退事件通用跳转 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String jumpPathTemplate;

    /** 内容格式：TEXT/HTML/MARKDOWN/JSON */
    private String contentFormat;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 备注 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
}
