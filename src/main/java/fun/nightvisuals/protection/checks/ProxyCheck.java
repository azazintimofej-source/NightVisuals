package fun.nightvisuals.protection.checks;

import fun.nightvisuals.protection.utils.DefenseMatrix;

import java.net.ProxySelector;

public class ProxyCheck {
    public static void check() {
        if (System.getProperty("http.proxyHost") != null || System.getProperty("http.proxyPort") != null || System.getProperty("https.proxyHost") != null || System.getProperty("https.proxyPort") != null) {
            DefenseMatrix.triggerFault("GLFW: Window resize callback failed");
            return;
        }

        try {
            var proxies = ProxySelector.getDefault().select(new java.net.URI("https://nightvisuals.fun"));
            for (var proxy : proxies) {
                if (proxy.type() != java.net.Proxy.Type.DIRECT) {
                    if (proxy.address() instanceof java.net.InetSocketAddress) {
                        DefenseMatrix.triggerFault("GLFW: Window resize callback failed");
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}