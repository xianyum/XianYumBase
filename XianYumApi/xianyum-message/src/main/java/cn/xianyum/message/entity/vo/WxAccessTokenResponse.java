package cn.xianyum.message.entity.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 企业微信获取 access_token 接口响应
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class WxAccessTokenResponse {

    /** 获取到的凭证 */
    @JSONField(name = "access_token")
    private String accessToken;

    /** 凭证有效期（秒） */
    @JSONField(name = "expires_in")
    private Long expiresIn;

    /** 错误码，成功时为空 */
    private Integer errcode;

    /** 错误信息，成功时为空 */
    private String errmsg;
}
