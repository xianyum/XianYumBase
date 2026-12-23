package cn.xianyum.message.entity.vo;

import lombok.Data;

/**
 * 模板渲染结果
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgRenderResult {

    /** 渲染后的标题 */
    private String title;

    /** 列表摘要 */
    private String summary;

    /** 渲染后的正文 */
    private String content;

    /** 通用跳转地址（绝对地址） */
    private String jumpPath;

    /** uniapp 端跳转地址（相对路由） */
    private String jumpPathApp;

    /** PC 端跳转地址（相对路由） */
    private String jumpPathPc;
}
