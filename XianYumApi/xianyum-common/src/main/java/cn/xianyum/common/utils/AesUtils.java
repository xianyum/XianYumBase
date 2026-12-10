package cn.xianyum.common.utils;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM 加解密工具（用于渠道账号配置、收件人目标等敏感数据）
 *
 * <p>密文格式为 Base64(iv + cipherText)，iv 固定 12 字节并随机生成。
 * 密钥必须是 Base64 编码的 32 字节（AES-256），来自配置中心/环境变量，
 * 禁止硬编码到代码或落库。</p>
 *
 * <p>注意：项目原有的 {@link DesUtils} 为 DES + 硬编码密钥，不得用于新数据。</p>
 *
 * @author xianyum
 */
@Slf4j
public class AesUtils {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String KEY_ALGORITHM = "AES";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;
    private static final int KEY_LENGTH = 32;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private AesUtils() {
    }

    /**
     * 生成 Base64 编码的 AES-256 密钥（仅用于密钥初始化，禁止写入代码）
     */
    public static String generateKey() {
        byte[] key = new byte[KEY_LENGTH];
        SECURE_RANDOM.nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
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
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, buildKey(base64Key), new GCMParameterSpec(TAG_LENGTH, iv));
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            byte[] result = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, result, 0, iv.length);
            System.arraycopy(cipherText, 0, result, iv.length, cipherText.length);
            return Base64.getEncoder().encodeToString(result);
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
            byte[] all = Base64.getDecoder().decode(cipherText);
            if (all.length <= IV_LENGTH) {
                throw new IllegalArgumentException("密文长度非法");
            }
            byte[] iv = new byte[IV_LENGTH];
            byte[] realCipher = new byte[all.length - IV_LENGTH];
            System.arraycopy(all, 0, iv, 0, IV_LENGTH);
            System.arraycopy(all, IV_LENGTH, realCipher, 0, realCipher.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, buildKey(base64Key), new GCMParameterSpec(TAG_LENGTH, iv));
            return new String(cipher.doFinal(realCipher), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("AES 解密异常", e);
            throw new IllegalStateException("AES 解密失败", e);
        }
    }

    private static SecretKeySpec buildKey(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalArgumentException("AES 密钥未配置");
        }
        byte[] key = Base64.getDecoder().decode(base64Key);
        if (key.length != KEY_LENGTH) {
            throw new IllegalArgumentException("AES-256 密钥必须为 32 字节");
        }
        return new SecretKeySpec(key, KEY_ALGORITHM);
    }
}
