package cn.xianyum.message.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.message.entity.request.MsgTemplateRequest;
import cn.xianyum.message.entity.response.MsgTemplateResponse;

/**
 * 渠道模板
 */
public interface MsgTemplateService {

    PageResponse<MsgTemplateResponse> getPage(MsgTemplateRequest request);

    MsgTemplateResponse getById(String id);

    Integer save(MsgTemplateRequest request);

    Integer update(MsgTemplateRequest request);

    void deleteById(String[] ids);
}
