package cn.xianyum.starter.config;

import me.ahoo.cosid.machine.HostAddressSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.UnknownHostException;
import java.util.Enumeration;

/**
 * CosId 机器标识配置。
 * <p>
 * CosId 默认实现通过 InetAddress.getLocalHost() 获取本机地址，当服务器主机名未在 hosts/DNS 中注册时，
 * 会抛出 UnknownHostException 导致 instanceId Bean 创建失败、应用无法启动。
 * 这里自定义 HostAddressSupplier 覆盖默认实现：优先取本机网卡上的非回环 IPv4 地址，不再强依赖主机名解析。
 *
 * @author zhangwei
 */
@Configuration
public class CosIdConfig {

    private static final Logger log = LoggerFactory.getLogger(CosIdConfig.class);

    /**
     * 提供 CosId 生成 instanceId 所需的本机地址。
     * <p>
     * 优先使用 InetAddress.getLocalHost()（行为与默认实现一致）；主机名无法解析时，
     * 遍历可用网卡取第一个非回环 IPv4 地址；仍取不到则回退为 127.0.0.1，保证应用可以正常启动。
     *
     * @return 本机地址提供器
     */
    @Bean
    public HostAddressSupplier hostAddressSupplier() {
        return () -> {
            String hostAddress = resolveHostAddress();
            log.info("CosId instance id resolved host address: {}", hostAddress);
            return hostAddress;
        };
    }

    /**
     * 解析本机地址。
     * <p>
     * 优先使用 InetAddress.getLocalHost()；主机名无法解析时遍历可用网卡取第一个非回环 IPv4 地址；
     * 仍取不到则回退为 127.0.0.1。
     *
     * @return 本机 IP 地址
     */
    private String resolveHostAddress() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            log.warn("Failed to resolve local hostname, fallback to network interface address for CosId instance id");
        }
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> inetAddresses = networkInterface.getInetAddresses();
                while (inetAddresses.hasMoreElements()) {
                    InetAddress inetAddress = inetAddresses.nextElement();
                    if (inetAddress instanceof Inet4Address
                            && !inetAddress.isLoopbackAddress()
                            && !inetAddress.isAnyLocalAddress()
                            && !inetAddress.isLinkLocalAddress()) {
                        return inetAddress.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to read network interface address, CosId instance id falls back to 127.0.0.1", e);
        }
        return "127.0.0.1";
    }
}
