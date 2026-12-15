package cn.xianyum.framwork.config;

import cn.xianyum.common.utils.IPUtils;
import lombok.extern.slf4j.Slf4j;
import me.ahoo.cosid.machine.HostAddressSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * CosId 机器标识配置。
 * <p>
 * CosId 默认实现通过 InetAddress.getLocalHost() 获取本机地址，当服务器主机名未在 hosts/DNS 中注册时，
 * 会抛出 UnknownHostException 导致 instanceId Bean 创建失败、应用无法启动。
 * 这里自定义 HostAddressSupplier 覆盖默认实现，复用 IPUtils.getHostIp() 的网卡兜底逻辑，不再强依赖主机名解析。
 *
 * @author zhangwei
 */
@Configuration
@Slf4j
public class CosIdConfig {

    /**
     * 提供 CosId 生成 instanceId 所需的本机地址。
     * <p>
     * 复用 IPUtils.getHostIp()：优先通过 InetAddress.getLocalHost() 获取；主机名无法解析时，
     * 遍历可用网卡取第一个非回环 IPv4 地址；仍取不到则回退为 127.0.0.1，保证应用可以正常启动。
     *
     * @return 本机地址提供器
     */
    @Bean
    public HostAddressSupplier hostAddressSupplier() {
        return () -> {
            String hostAddress = IPUtils.getHostIp();
            log.info("CosId instance id resolved host address: {}", hostAddress);
            return hostAddress;
        };
    }
}
