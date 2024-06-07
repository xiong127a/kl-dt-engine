package com.zb.kl.util;

import java.net.*;
import java.util.Enumeration;

public class NetUtil {

    /**
     * 取得本机一个非回环地址IPv4 IP
     *
     * @param isIpv4
     * @param isIPv6
     * @return
     */
    public static String getFirstNonLoopbackAddress(boolean isIpv4, boolean isIPv6) {
        try {
            // 获得本机的所有网络接口
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();

            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface nif = networkInterfaces.nextElement();
                // 获得与该网络接口绑定的 IP 地址，一般只有一个
                Enumeration<InetAddress> addresses = nif.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    //去除回环地址
                    if (!addr.isLoopbackAddress()) {
                        // Ipv4
                        if (addr instanceof Inet4Address) {
                            if (isIPv6) {
                                continue;
                            }
                            return addr.getHostAddress();
                        }

                        // Ipv6
                        /*if (addr instanceof Inet6Address) {
                            if (isIpv4) {
                                continue;
                            }
                            return addr.getHostAddress();
                        }*/
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public static void main(String[] args) {
        System.out.println(getFirstNonLoopbackAddress(true, false));
    }

}
