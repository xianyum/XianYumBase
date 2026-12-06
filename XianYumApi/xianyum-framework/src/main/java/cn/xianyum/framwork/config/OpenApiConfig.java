package cn.xianyum.framwork.config;

import cn.xianyum.common.config.XianYumConfig;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.swagger.v3.oas.models.info.Info;

/**
 * @author xianyum
 * @date 2025/11/19 23:17
 */
@Configuration
public class OpenApiConfig {

    @Value("${xian_yum.version}")
    private String version;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().components(new Components()
                        // 设置认证的请求头
                        .addSecuritySchemes("Authorization", securityScheme())
                        .addSecuritySchemes("apikey", apiKeySecurityScheme()))
                .addSecurityItem(new SecurityRequirement().addList("Authorization"))
                .addSecurityItem(new SecurityRequirement().addList("apikey"))
                .info(getApiInfo());
    }


    /**
     * 按业务模块分组的接口文档
     */
    @Bean
    public GroupedOpenApi systemApi() {
        return buildGroup("system", "系统管理", "cn.xianyum.system.controller");
    }

    @Bean
    public GroupedOpenApi extensionApi() {
        return buildGroup("extension", "扩展功能", "cn.xianyum.extension.controller");
    }

    @Bean
    public GroupedOpenApi messageApi() {
        return buildGroup("message", "消息中心", "cn.xianyum.message.controller");
    }

    @Bean
    public GroupedOpenApi mqttApi() {
        return buildGroup("mqtt", "MQTT", "cn.xianyum.mqtt.controller");
    }

    @Bean
    public GroupedOpenApi proxyApi() {
        return buildGroup("proxy", "代理服务", "cn.xianyum.proxy.controller");
    }

    @Bean
    public GroupedOpenApi shedulerApi() {
        return buildGroup("sheduler", "定时任务", "cn.xianyum.sheduler.controller");
    }

    private GroupedOpenApi buildGroup(String group, String displayName, String basePackage) {
        return GroupedOpenApi.builder()
                .group(group)
                .displayName(displayName)
                .packagesToScan(basePackage)
                .build();
    }

    @Bean
    public SecurityScheme securityScheme() {
        return new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .name("Authorization")
                .in(SecurityScheme.In.HEADER)
                .scheme("Bearer");
    }

    /**
     * ApiKey 认证请求头
     */
    public SecurityScheme apiKeySecurityScheme() {
        return new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .name("apikey")
                .in(SecurityScheme.In.HEADER);
    }

    /**
     * 添加摘要信息
     */
    public Info getApiInfo() {
        return new Info()
                // 设置标题
                .title("XianYumApi_接口文档")
                // 描述
                .description("XianYumApi_接口文档")
                // 作者信息
                .contact(new Contact().url(XianYumConfig.getXianYumConfig().getWebUrl())
                        .name(XianYumConfig.getXianYumConfig().getName()))
                // 版本号
                .version(version);
    }
}
