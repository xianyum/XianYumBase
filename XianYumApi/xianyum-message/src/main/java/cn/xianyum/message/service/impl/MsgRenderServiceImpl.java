package cn.xianyum.message.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.vo.MsgRenderResult;
import cn.xianyum.message.service.MsgRenderService;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 消息模板渲染服务实现
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Service
public class MsgRenderServiceImpl implements MsgRenderService {

    @Override
    public String renderTemplate(String template, Map<String, Object> variables) {
        if (StrUtil.isEmpty(template)) {
            return "";
        }
        return StrUtil.format(template, variables);
    }

    @Override
    public void validateRequired(String eventCode, String variableSchema, Map<String, Object> variables) {
        if (StrUtil.isBlank(variableSchema)) {
            return;
        }
        JSONArray schemaItems;
        try {
            schemaItems = JSON.parseArray(variableSchema);
        } catch (Exception e) {
            return;
        }
        if (schemaItems == null || schemaItems.isEmpty()) {
            return;
        }
        for (int i = 0; i < schemaItems.size(); i++) {
            JSONObject item = schemaItems.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String name = item.getString(MsgConstants.VARIABLE_SCHEMA_NAME_KEY);
            Boolean required = item.getBoolean(MsgConstants.VARIABLE_SCHEMA_REQUIRED_KEY);
            if (StrUtil.isBlank(name) || !Boolean.TRUE.equals(required)) {
                continue;
            }
            Object value = variables == null ? null : variables.get(name);
            if (value == null || StrUtil.isBlank(String.valueOf(value))) {
                throw new SoException("事件[" + eventCode + "]缺少必填变量:" + name);
            }
        }
    }

    @Override
    public MsgRenderResult render(MsgEventEntity event, Map<String, Object> variables) {
        String title = renderTemplate(event.getDefaultTitle(), variables);
        String content = renderTemplate(event.getDefaultContent(), variables);
        if (StrUtil.isBlank(title)) {
            throw new SoException("标题渲染结果为空");
        }
        if (StrUtil.isBlank(content)) {
            throw new SoException("正文渲染结果为空");
        }
        String summary;
        if (StrUtil.isBlank(event.getDefaultSummary())) {
            summary = StrUtil.subPre(content, MsgConstants.SUMMARY_MAX_LENGTH);
        } else {
            summary = renderTemplate(event.getDefaultSummary(), variables);
        }
        MsgRenderResult result = new MsgRenderResult();
        result.setTitle(title);
        result.setSummary(summary);
        result.setContent(content);
        result.setJumpPath(renderOptional(event.getDefaultJumpPath(), variables));
        result.setJumpPathApp(renderOptional(event.getDefaultJumpPathApp(), variables));
        result.setJumpPathPc(renderOptional(event.getDefaultJumpPathPc(), variables));
        return result;
    }

    /**
     * 渲染可选模板字段，模板为空时返回 null
     *
     * @param template  模板字符串
     * @param variables 渲染变量
     * @return 渲染结果
     */
    private String renderOptional(String template, Map<String, Object> variables) {
        if (StrUtil.isBlank(template)) {
            return null;
        }
        return renderTemplate(template, variables);
    }
}
