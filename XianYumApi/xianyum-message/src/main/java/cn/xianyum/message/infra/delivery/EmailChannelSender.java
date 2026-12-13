package cn.xianyum.message.infra.delivery;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HtmlUtil;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgContentFormatEnum;
import cn.xianyum.message.enums.MsgErrorCodeEnum;
import com.alibaba.fastjson2.JSONObject;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.util.Properties;

/**
 * 邮件渠道发送器
 *
 * <p>按渠道账号配置动态构建 {@link JavaMailSenderImpl} 发送 HTML 邮件。
 * 账号配置兼容两种键名：smtpHost/smtp、port（默认 465）、ssl（默认 true）、
 * username、password、from（默认取 username）。</p>
 */
@Component
public class EmailChannelSender extends AbstractChannelSender {

    private static final String KEY_SMTP_HOST = "smtpHost";

    private static final String KEY_SMTP = "smtp";

    private static final String KEY_PORT = "port";

    private static final String KEY_SSL = "ssl";

    private static final String KEY_USERNAME = "username";

    private static final String KEY_PASSWORD = "password";

    private static final String KEY_FROM = "from";

    private static final String MAIL_SMTP_AUTH = "mail.smtp.auth";

    private static final String MAIL_SMTP_SSL_ENABLE = "mail.smtp.ssl.enable";

    private static final String MAIL_SMTP_SOCKET_FACTORY_PORT = "mail.smtp.socketFactory.port";

    private static final String MAIL_SMTP_SOCKET_FACTORY_CLASS = "mail.smtp.socketFactory.class";

    private static final String SSL_SOCKET_FACTORY_CLASS = "javax.net.ssl.SSLSocketFactory";

    private static final String DEFAULT_ENCODING = "UTF-8";

    @Override
    public MsgChannelTypeEnum getChannelType() {
        return MsgChannelTypeEnum.EMAIL;
    }

    /**
     * 发送 HTML 邮件，标题取消息标题，正文取消息正文
     *
     * @param context       发送上下文
     * @param accountConfig 解密后的邮件账号配置
     * @param target        收件人邮箱
     * @return 发送结果
     * @throws Exception 邮件发送异常，由模板统一兜底
     */
    @Override
    protected ChannelSendResult doSend(ChannelSendContext context, JSONObject accountConfig, String target)
            throws Exception {
        String host = StrUtil.blankToDefault(accountConfig.getString(KEY_SMTP_HOST),
                accountConfig.getString(KEY_SMTP));
        String username = accountConfig.getString(KEY_USERNAME);
        if (StrUtil.isBlank(host) || StrUtil.isBlank(username)) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.ACCOUNT_NOT_FOUND, "邮件账号缺少 smtp 或 username 配置");
        }
        String password = accountConfig.getString(KEY_PASSWORD);
        String from = StrUtil.blankToDefault(accountConfig.getString(KEY_FROM), username);
        int port = accountConfig.getIntValue(KEY_PORT, MsgConstants.DEFAULT_SMTP_PORT);
        boolean ssl = accountConfig.getBooleanValue(KEY_SSL, MsgConstants.DEFAULT_SMTP_SSL);

        JavaMailSenderImpl mailSender = buildMailSender(host, port, username, password, ssl);
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, DEFAULT_ENCODING);
        helper.setFrom(from);
        helper.setTo(target);
        helper.setSubject(StrUtil.blankToDefault(context.getMessage().getTitle(), ""));
        helper.setText(buildHtml(context), true);
        mailSender.send(mimeMessage);
        return ChannelSendResult.success(null);
    }

    /**
     * 构建邮件发送器
     *
     * @param host     邮件服务器地址
     * @param port     端口
     * @param username 账号
     * @param password 密码
     * @param ssl      是否启用 SSL
     * @return 邮件发送器
     */
    private JavaMailSenderImpl buildMailSender(String host, int port, String username, String password, boolean ssl) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        mailSender.setDefaultEncoding(DEFAULT_ENCODING);
        Properties properties = new Properties();
        properties.setProperty(MAIL_SMTP_AUTH, "true");
        if (ssl) {
            properties.setProperty(MAIL_SMTP_SSL_ENABLE, "true");
            properties.setProperty(MAIL_SMTP_SOCKET_FACTORY_PORT, String.valueOf(port));
            properties.setProperty(MAIL_SMTP_SOCKET_FACTORY_CLASS, SSL_SOCKET_FACTORY_CLASS);
        }
        mailSender.setJavaMailProperties(properties);
        return mailSender;
    }

    /**
     * 构建邮件正文：HTML 格式原样发送，其余格式转义后包一层 div 按纯文本展示；
     * 标题已作为邮件主题，正文不再重复拼接
     *
     * @param context 发送上下文
     * @return HTML 正文
     */
    private String buildHtml(ChannelSendContext context) {
        String content = StrUtil.blankToDefault(context.getMessage().getContent(), "");
        if (MsgContentFormatEnum.HTML.getCode().equals(context.getMessage().getContentFormat())) {
            return content;
        }
        return "<div style=\"font-family:Arial,sans-serif;white-space:pre-wrap;line-height:1.6;\">"
                + HtmlUtil.escape(content)
                + "</div>";
    }
}
