package cn.xianyum.message.infra.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 消息中心配置脱敏工具
 */
public class MsgMaskUtils {

    private static final String MASK = "******";

    private static final String EMAIL_MASK = "***";

    private static final String PHONE_MASK = "****";

    private static final String HTTP_SCHEME = "http";

    /** 手机号脱敏保留的前缀长度 */
    private static final int KEEP_PHONE_PREFIX_LENGTH = 3;

    /** 手机号脱敏保留的后缀长度 */
    private static final int KEEP_PHONE_SUFFIX_LENGTH = 4;

    /** 超过该长度才截断保留前缀 */
    private static final int MASK_VALUE_THRESHOLD = 20;

    /** 截断时保留的前缀长度 */
    private static final int KEEP_PREFIX_LENGTH = 6;

    private static final String[] SENSITIVE_KEYS = {"password", "secret", "token", "accesskey", "mastersecret"};

    private static final Pattern URL_PATTERN = Pattern.compile("^(https?://[^/]+).*$");

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{7,}$");

    private MsgMaskUtils() {
    }

    /**
     * 脱敏投递目标地址
     *
     * <p>手机号保留前 3 位与后 4 位；邮箱保留首字符与域名；URL 只保留协议与主机；
     * 其它值超过阈值时只保留前缀。接口展示与日志只能使用本方法的结果。</p>
     *
     * @param target 目标原文，可为空
     * @return 脱敏值，原文为空时返回 null
     */
    public static String maskTarget(String target) {
        if (target == null || target.isBlank()) {
            return null;
        }
        String text = target.trim();
        int atIndex = text.indexOf('@');
        if (atIndex > 0) {
            return text.charAt(0) + EMAIL_MASK + text.substring(atIndex);
        }
        if (PHONE_PATTERN.matcher(text).matches()) {
            return text.substring(0, KEEP_PHONE_PREFIX_LENGTH) + PHONE_MASK
                    + text.substring(text.length() - KEEP_PHONE_SUFFIX_LENGTH);
        }
        if (text.startsWith(HTTP_SCHEME)) {
            Matcher matcher = URL_PATTERN.matcher(text);
            if (matcher.matches()) {
                return matcher.group(1) + "/" + MASK;
            }
        }
        if (text.length() > MASK_VALUE_THRESHOLD) {
            return text.substring(0, KEEP_PREFIX_LENGTH) + MASK;
        }
        return text;
    }

    /**
     * 将配置 JSON 转为脱敏摘要，形如 k=v, k2=******
     */
    public static String maskConfig(String plainJson) {
        if (plainJson == null) {
            return MASK;
        }
        JSONObject jsonObject;
        try {
            jsonObject = JSON.parseObject(plainJson);
        } catch (Exception e) {
            return MASK;
        }
        if (jsonObject == null) {
            return MASK;
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Object> entry : jsonObject.entrySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            String key = entry.getKey();
            Object value = entry.getValue();
            sb.append(key).append('=').append(maskValue(key, value));
        }
        return sb.toString();
    }

    private static String maskValue(String key, Object value) {
        if (isSensitiveKey(key)) {
            return MASK;
        }
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        int atIndex = text.indexOf('@');
        if (atIndex > 0) {
            return text.charAt(0) + EMAIL_MASK + text.substring(atIndex);
        }
        if (text.startsWith(HTTP_SCHEME)) {
            Matcher matcher = URL_PATTERN.matcher(text);
            if (matcher.matches()) {
                return matcher.group(1) + "/" + MASK;
            }
        }
        if (text.length() > MASK_VALUE_THRESHOLD) {
            return text.substring(0, KEEP_PREFIX_LENGTH) + MASK;
        }
        return text;
    }

    private static boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String lowerKey = key.toLowerCase();
        for (String sensitiveKey : SENSITIVE_KEYS) {
            if (lowerKey.contains(sensitiveKey)) {
                return true;
            }
        }
        return false;
    }
}
