package cn.xianyum.system.service.impl;

import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.spring.plugins.secondary.SecondaryVerificationApplication;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.IdUtil;
import cn.xianyum.common.entity.LoginUser;
import cn.xianyum.common.enums.*;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.*;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.enums.MessageCodeEnums;
import cn.xianyum.message.enums.MsgContentFormatEnum;
import cn.xianyum.message.enums.MsgSourceEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.system.entity.response.QrLoginTicketResponse;
import cn.xianyum.system.infra.login.LoginStrategy;
import cn.xianyum.system.entity.request.UserLoginRequest;
import cn.xianyum.system.entity.response.LoginTokenResponse;
import cn.xianyum.system.service.UserTokenService;
import com.alibaba.fastjson2.JSONObject;
import eu.bitwalker.useragentutils.UserAgent;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Slf4j
public class UserTokenServiceImpl implements UserTokenService {

    @Resource
    private RedisUtils redisUtils;

    @Resource
    private MessageFacade messageFacade;

    @Resource
    private TemplateEngine templateEngine;

    @Resource
    private ImageCaptchaApplication imageCaptchaApplication;

    @Resource
    private Map<LoginTypeEnum, LoginStrategy> loginStrategyMap;

    @Override
    public void setExtraUserInfo(LoginUser loginUser) {
        HttpServletRequest httpServletRequest = HttpContextUtils.getHttpServletRequest();
        UserAgent userAgent = UserAgent.parseUserAgentString(httpServletRequest.getHeader("User-Agent"));
        String ip = IPUtils.getIpAddr(httpServletRequest);
        loginUser.setIpaddr(ip);
        loginUser.setLoginLocation(IPUtils.getIpInfo(ip));
        loginUser.setBrowser(userAgent.getBrowser().getName());
        loginUser.setOs(userAgent.getOperatingSystem().getName());
        loginUser.setLoginTime(LocalDateTime.now());
    }

    @Override
    public void sendLoginCredentials(UserLoginRequest request) {
        if (StrUtil.isBlank(request.getUsername())
                || Objects.isNull(request.getLoginType()) || StrUtil.isBlank(request.getVerifyCode())) {
            throw new SoException("发送失败");
        }
        boolean valid = ((SecondaryVerificationApplication) imageCaptchaApplication).secondaryVerification(request.getVerifyCode());
        if (!valid) {
            throw new SoException("验证码错误");
        }
        String code = IdGeneratorUtil.getRandomNumber(6);
        switch (request.getLoginType()) {
            case EMAIL -> this.sendLoginCredentialsByEmail(request, code);
            default -> throw new SoException("目前只支持发送邮箱验证码");
        }
        redisUtils.setMin(String.format(RedisKeyEnum.TOKEN_CREDENTIALS_PREFIX.getKey(), request.getUsername()), code, 3);
    }

    /**
     * 发送登录验证码邮件
     *
     * <p>沿用 codeMail 模板渲染 HTML 正文，通过消息中心显式联系方式（仅外发）投递。</p>
     *
     * @param request 登录请求，username 即收件邮箱
     * @param code    验证码
     */
    @Override
    public void sendLoginCredentialsByEmail(UserLoginRequest request, String code) {
        Context context = new Context();
        context.setVariable("emailCode", code);
        String htmlContent = templateEngine.process("codeMail", context);
        Map<String,Object> variables = new LinkedHashMap<>();
        variables.put("title", "XianYum验证码通知");
        variables.put("content", htmlContent);
        try {
            NotifyCommand command = new NotifyCommand();
            command.setEventCode(MessageCodeEnums.COMMON_HTML_EMAIL_NOTIFY.getMessageCode());
            command.setVariables(variables);
            command.setContentFormat(MsgContentFormatEnum.HTML.getCode());
            command.setContacts(List.of(request.getUsername()));
            command.setSource(MsgSourceEnum.SYSTEM.getCode());
            messageFacade.notify(command);
        } catch (Exception e) {
            log.warn("发送登录验证码邮件失败, username={}", request.getUsername(), e);
        }
    }

    @Override
    public LoginTokenResponse login(UserLoginRequest request) {
        LoginStrategy strategy = loginStrategyMap.get(request.getLoginType());
        if (Objects.isNull(strategy)) {
            throw new SoException("不支持的登录类型：" + request.getLoginType().getDesc());
        }
        LoginUser loginUser = strategy.login(request);
        LoginTokenResponse response = this.createToken(loginUser);
        return response;
    }

    @Override
    public QrLoginTicketResponse generateQrCode() {
        QrLoginTicketResponse qrLoginTicketResponse = new QrLoginTicketResponse();
        String qrTicket = IdUtil.getSnowflakeNextIdStr();
        qrLoginTicketResponse.setLoginStatus(QrCodeLoginStatus.UNSCANNED);
        qrLoginTicketResponse.setTicket(qrTicket);
        String redisKey = String.format(RedisKeyEnum.TOKEN_QR_TICKET.getKey(), qrTicket);
        redisUtils.setMin(redisKey, JSONObject.toJSONString(qrLoginTicketResponse), 2);
        return qrLoginTicketResponse;
    }

    @Override
    public void scanQrCode(String ticket) {
        String redisKey = String.format(RedisKeyEnum.TOKEN_QR_TICKET.getKey(), ticket);
        if (!redisUtils.hasKey(redisKey)) {
            throw new SoException("二维码过期，请刷新");
        }
        QrLoginTicketResponse qrLoginTicketResponse = JSONObject.parseObject(redisUtils.getString(redisKey), QrLoginTicketResponse.class);
        if (!qrLoginTicketResponse.getLoginStatus().equals(QrCodeLoginStatus.UNSCANNED)) {
            throw new SoException("二维码已被使用，请刷新");
        }
        qrLoginTicketResponse.setLoginStatus(QrCodeLoginStatus.SCANNED);
        redisUtils.setMin(redisKey, JSONObject.toJSONString(qrLoginTicketResponse), 2);
    }

    @Override
    public void confirmQrCode(String ticket) {
        String redisKey = String.format(RedisKeyEnum.TOKEN_QR_TICKET.getKey(), ticket);
        if (!redisUtils.hasKey(redisKey)) {
            throw new SoException("二维码过期，请刷新");
        }
        QrLoginTicketResponse qrLoginTicketResponse = JSONObject.parseObject(redisUtils.getString(redisKey), QrLoginTicketResponse.class);
        if (!qrLoginTicketResponse.getLoginStatus().equals(QrCodeLoginStatus.SCANNED)) {
            throw new SoException("二维码已被使用，请刷新");
        }
        qrLoginTicketResponse.setUserName(UserContextHolder.getLoginUser().getUsername());
        qrLoginTicketResponse.setLoginStatus(QrCodeLoginStatus.CONFIRMED);
        redisUtils.setMin(redisKey, JSONObject.toJSONString(qrLoginTicketResponse), 2);
    }

    @Override
    public QrLoginTicketResponse getQrCodeStatus(String ticket) {
        String redisKey = String.format(RedisKeyEnum.TOKEN_QR_TICKET.getKey(), ticket);
        QrLoginTicketResponse response = new QrLoginTicketResponse();
        if (!redisUtils.hasKey(redisKey)) {
            response.setLoginStatus(QrCodeLoginStatus.EXPIRED);
            return response;
        }
        return JSONObject.parseObject(redisUtils.getString(redisKey), QrLoginTicketResponse.class);
    }

    @Override
    public LoginTokenResponse createToken(LoginUser loginUser) {
        StpUtil.login(loginUser.getId(), loginUser.getLoginType());
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        LoginTokenResponse loginTokenResponse = new LoginTokenResponse();
        loginTokenResponse.setToken(tokenInfo.getTokenValue());
        loginUser.setToken(tokenInfo.getTokenValue());
        loginTokenResponse.setExpireTime(tokenInfo.tokenTimeout);
        return loginTokenResponse;
    }

    @Override
    public void logout() {
        StpUtil.logout();
    }
}
