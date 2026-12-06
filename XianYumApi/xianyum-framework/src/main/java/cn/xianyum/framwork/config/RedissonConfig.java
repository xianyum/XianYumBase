package cn.xianyum.framwork.config;

import org.redisson.config.SingleServerConfig;
import org.redisson.spring.starter.RedissonAutoConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Redisson 网络参数配置
 * 公网访问 Redis 时开启 TCP 保活并按较短间隔 PING，避免空闲连接被 NAT/防火墙静默回收
 *
 * @author xianyum
 */
@Configuration
public class RedissonConfig {

    /**
     * PING 间隔，需小于链路（路由器/云 NAT）的空闲连接回收时间
     */
    private static final int PING_CONNECTION_INTERVAL = 15000;

    /**
     * 空闲连接超时，需大于 PING 间隔
     */
    private static final int IDLE_CONNECTION_TIMEOUT = 30000;

    private static final int CONNECT_TIMEOUT = 10000;

    private static final int COMMAND_TIMEOUT = 5000;

    private static final int RETRY_ATTEMPTS = 3;

    private static final int RETRY_INTERVAL = 1500;

    /**
     * 最小空闲连接数，公网远程 Redis 无需默认的 24 个常驻连接，减少启动建连耗时
     */
    private static final int CONNECTION_MINIMUM_IDLE_SIZE = 4;

    private static final int CONNECTION_POOL_SIZE = 32;

    private static final int SUBSCRIPTION_CONNECTION_MINIMUM_IDLE_SIZE = 1;

    private static final int SUBSCRIPTION_CONNECTION_POOL_SIZE = 8;

    @Bean
    public RedissonAutoConfigurationCustomizer redissonCustomizer() {
        return configuration -> {
            SingleServerConfig singleServerConfig = configuration.useSingleServer();
            singleServerConfig.setKeepAlive(true);
            singleServerConfig.setTcpNoDelay(true);
            singleServerConfig.setPingConnectionInterval(PING_CONNECTION_INTERVAL);
            singleServerConfig.setIdleConnectionTimeout(IDLE_CONNECTION_TIMEOUT);
            singleServerConfig.setConnectTimeout(CONNECT_TIMEOUT);
            singleServerConfig.setTimeout(COMMAND_TIMEOUT);
            singleServerConfig.setRetryAttempts(RETRY_ATTEMPTS);
            singleServerConfig.setRetryInterval(RETRY_INTERVAL);
            singleServerConfig.setConnectionMinimumIdleSize(CONNECTION_MINIMUM_IDLE_SIZE);
            singleServerConfig.setConnectionPoolSize(CONNECTION_POOL_SIZE);
            singleServerConfig.setSubscriptionConnectionMinimumIdleSize(SUBSCRIPTION_CONNECTION_MINIMUM_IDLE_SIZE);
            singleServerConfig.setSubscriptionConnectionPoolSize(SUBSCRIPTION_CONNECTION_POOL_SIZE);
        };
    }
}
