package cn.xianyum.message.infra.utils;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.constant.MsgConstants;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import java.util.Map;
import java.util.regex.Matcher;

/**
 * 消息中心配置脱敏工具
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public class MsgMaskUtils {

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
        if (StrUtil.isBlank(target)) {
            return null;
        }
        String text = target.trim();
        int atIndex = text.indexOf(MsgConstants.EMAIL_AT_SYMBOL);
        if (atIndex > 0) {
            return text.charAt(0) + MsgConstants.MASK_EMAIL + text.substring(atIndex);
        }
        if (MsgConstants.MASK_PHONE_PATTERN.matcher(text).matches()) {
            return text.substring(0, MsgConstants.MASK_KEEP_PHONE_PREFIX_LENGTH) + MsgConstants.MASK_PHONE
                    + text.substring(text.length() - MsgConstants.MASK_KEEP_PHONE_SUFFIX_LENGTH);
        }
        if (text.startsWith(MsgConstants.MASK_HTTP_SCHEME)) {
            Matcher matcher = MsgConstants.MASK_URL_PATTERN.matcher(text);
            if (matcher.matches()) {
                return matcher.group(1) + "/" + MsgConstants.MASK_VALUE;
            }
        }
        if (text.length() > MsgConstants.MASK_VALUE_THRESHOLD) {
            return text.substring(0, MsgConstants.MASK_KEEP_PREFIX_LENGTH) + MsgConstants.MASK_VALUE;
        }
        return text;
    }

    /**
     * 将配置 JSON 转为脱敏摘要，形如 k=v, k2=******
     */
    public static String maskConfig(String plainJson) {
        if (plainJson == null) {
            return MsgConstants.MASK_VALUE;
        }
        JSONObject jsonObject;
        try {
            jsonObject = JSON.parseObject(plainJson);
        } catch (Exception e) {
            return MsgConstants.MASK_VALUE;
        }
        if (jsonObject == null) {
            return MsgConstants.MASK_VALUE;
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

    /**
     * 对配置单项值脱敏：敏感键直接打码，邮箱保留首字符与域名，URL 只保留协议与主机
     *
     * @param key   配置键名
     * @param value 配置值
     * @return 脱敏后的值
     */
    private static String maskValue(String key, Object value) {
        if (isSensitiveKey(key)) {
            return MsgConstants.MASK_VALUE;
        }
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        int atIndex = text.indexOf(MsgConstants.EMAIL_AT_SYMBOL);
        if (atIndex > 0) {
            return text.charAt(0) + MsgConstants.MASK_EMAIL + text.substring(atIndex);
        }
        if (text.startsWith(MsgConstants.MASK_HTTP_SCHEME)) {
            Matcher matcher = MsgConstants.MASK_URL_PATTERN.matcher(text);
            if (matcher.matches()) {
                return matcher.group(1) + "/" + MsgConstants.MASK_VALUE;
            }
        }
        if (text.length() > MsgConstants.MASK_VALUE_THRESHOLD) {
            return text.substring(0, MsgConstants.MASK_KEEP_PREFIX_LENGTH) + MsgConstants.MASK_VALUE;
        }
        return text;
    }

    /**
     * 判断配置键名是否包含敏感词
     *
     * @param key 配置键名
     * @return true 表示敏感键
     */
    private static boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String lowerKey = key.toLowerCase();
        for (String sensitiveKey : MsgConstants.MASK_SENSITIVE_KEYS) {
            if (lowerKey.contains(sensitiveKey)) {
                return true;
            }
        }
        return false;
    }
}
