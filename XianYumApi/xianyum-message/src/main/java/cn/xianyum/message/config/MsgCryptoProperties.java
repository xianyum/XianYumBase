package cn.xianyum.message.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 消息中心加密配置
 *
 * <p>key 为 Base64 编码的 AES-256 密钥，来自环境变量 MESSAGE_CRYPTO_KEY，禁止落库。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@Component
@ConfigurationProperties(prefix = "xian-yum.message.crypto")
public class MsgCryptoProperties {

    /** Base64 编码的 AES-256 密钥 */
    private String key;
}
