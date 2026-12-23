package cn.xianyum.message.service;

import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.vo.MsgRenderResult;

import java.util.Map;

/**
 * 消息模板渲染服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgRenderService {

    /**
     * 单次替换模板中的 {key}，缺失的 key 原样保留
     *
     * @param template  模板
     * @param variables 变量
     * @return 渲染结果，模板为空返回空串
     */
    String renderTemplate(String template, Map<String, Object> variables);

    /**
     * 按 variable_schema 校验必填变量
     *
     * @param eventCode      事件编码
     * @param variableSchema 变量定义 JSON 数组
     * @param variables      变量
     */
    void validateRequired(String eventCode, String variableSchema, Map<String, Object> variables);

    /**
     * 渲染事件的标题/摘要/正文/跳转地址
     *
     * @param event     事件定义
     * @param variables 变量
     * @return 渲染结果
     */
    MsgRenderResult render(MsgEventEntity event, Map<String, Object> variables);
}
