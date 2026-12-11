package cn.xianyum.common.utils;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.crypto.KeyUtil;
import cn.hutool.crypto.symmetric.AES;
import cn.hutool.crypto.symmetric.SymmetricAlgorithm;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;

/**
 * AES-256-GCM 加解密工具（用于渠道账号配置、收件人目标等敏感数据）
 *
 * <p>基于 Hutool {@link AES} 实现，密文格式为 Base64(iv + cipherText)，iv 固定 12 字节并随机生成。
 * 密钥必须是 Base64 编码的 32 字节（AES-256），来自配置中心/环境变量，
 * 禁止硬编码到代码或落库。</p>
 *
 * <p>注意：项目原有的 {@link DesUtils} 为 DES + 硬编码密钥，不得用于新数据。</p>
 *
 * @author xianyum
 */
@Slf4j
public class AesUtils {

    private static final int IV_LENGTH = 12;

    private static final int KEY_LENGTH = 32;

    private static final int KEY_SIZE_BITS = 256;

    private static final String ALGORITHM = "AES";

    private static final String MODE = "GCM";

    private static final String PADDING = "NoPadding";

    private static final int TAG_LENGTH = 128;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private AesUtils() {
    }

    /**
     * 生成 Base64 编码的 AES-256 密钥（仅用于密钥初始化，禁止写入代码）
     *
     * @return Base64 密钥
     */
    public static String generateKey() {
        byte[] key = KeyUtil.generateKey(SymmetricAlgorithm.AES.getValue(), KEY_SIZE_BITS).getEncoded();
        return Base64.encode(key);
    }

    /**
     * 加密
     *
     * @param plainText 明文
     * @param base64Key Base64 编码的 32 字节密钥
     * @return Base64(iv + cipherText)
     */
    public static String encrypt(String plainText, String base64Key) {
        if (plainText == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);
            AES aes = buildCrypto(decodeKey(base64Key), iv);
            byte[] cipherText = aes.encrypt(plainText, CharsetUtil.CHARSET_UTF_8);
            return Base64.encode(ArrayUtil.addAll(iv, cipherText));
        } catch (Exception e) {
            log.error("AES 加密异常", e);
            throw new IllegalStateException("AES 加密失败", e);
        }
    }

    /**
     * 解密
     *
     * @param cipherText Base64(iv + cipherText)
     * @param base64Key  Base64 编码的 32 字节密钥
     * @return 明文
     */
    public static String decrypt(String cipherText, String base64Key) {
        if (cipherText == null) {
            return null;
        }
        try {
            byte[] all = Base64.decode(cipherText);
            if (all.length <= IV_LENGTH) {
                throw new IllegalArgumentException("密文长度非法");
            }
            byte[] iv = ArrayUtil.sub(all, 0, IV_LENGTH);
            byte[] realCipher = ArrayUtil.sub(all, IV_LENGTH, all.length);
            AES aes = buildCrypto(decodeKey(base64Key), iv);
            return aes.decryptStr(realCipher, CharsetUtil.CHARSET_UTF_8);
        } catch (Exception e) {
            log.error("AES 解密异常", e);
            throw new IllegalStateException("AES 解密失败", e);
        }
    }

    /**
     * 构建 Hutool AES 实例（GCM 模式，Hutool 5.8 的 Mode 枚举不含 GCM，需显式指定 transformation）
     *
     * @param key 32 字节密钥
     * @param iv  12 字节 IV
     * @return AES 实例
     */
    private static AES buildCrypto(byte[] key, byte[] iv) {
        return new AES(MODE, PADDING, new SecretKeySpec(key, ALGORITHM), new GCMParameterSpec(TAG_LENGTH, iv));
    }

    /**
     * 解析并校验 Base64 密钥
     *
     * @param base64Key Base64 编码的密钥
     * @return 32 字节密钥
     */
    private static byte[] decodeKey(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalArgumentException("AES 密钥未配置");
        }
        byte[] key = Base64.decode(base64Key);
        if (key.length != KEY_LENGTH) {
            throw new IllegalArgumentException("AES-256 密钥必须为 32 字节");
        }
        return key;
    }
}
