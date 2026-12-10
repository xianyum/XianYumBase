package cn.xianyum.message.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.message.entity.request.MsgChannelAccountRequest;
import cn.xianyum.message.entity.response.MsgChannelAccountResponse;

/**
 * 外部渠道账号
 */
public interface MsgChannelAccountService {

    PageResponse<MsgChannelAccountResponse> getPage(MsgChannelAccountRequest request);

    MsgChannelAccountResponse getById(String id);

    Integer save(MsgChannelAccountRequest request);

    Integer update(MsgChannelAccountRequest request);

    void deleteById(String[] ids);
}
