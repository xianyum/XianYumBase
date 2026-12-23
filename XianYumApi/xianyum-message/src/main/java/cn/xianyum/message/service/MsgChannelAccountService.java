package cn.xianyum.message.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.message.entity.request.MsgChannelAccountRequest;
import cn.xianyum.message.entity.response.MsgChannelAccountResponse;
import com.alibaba.fastjson2.JSONObject;

/**
 * 外部渠道账号
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgChannelAccountService {

    PageResponse<MsgChannelAccountResponse> getPage(MsgChannelAccountRequest request);

    MsgChannelAccountResponse getById(String id);

    /**
     * 解密查看渠道账号配置
     *
     * @param id 渠道账号 ID
     * @return 配置明文 JSON 对象
     */
    JSONObject getConfig(String id);

    Integer save(MsgChannelAccountRequest request);

    Integer update(MsgChannelAccountRequest request);

    void deleteById(String[] ids);
}
