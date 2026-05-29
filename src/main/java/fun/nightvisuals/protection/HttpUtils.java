package fun.nightvisuals.protection;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;

public class HttpUtils {

    private static final String EXPECTED_CERT_HASH = "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";

    public static String get(String urlString) {
        try {
            String domain = new URL(urlString).getHost();
            checkDNS(domain);

            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");

            int responseCode = connection.getResponseCode();
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuilder response = new StringBuilder();

                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                return response.toString();
            }
        } catch (Exception e) {
            return "ERROR";
        }
        return "ERROR";
    }

    public static void checkDNS(String domain) {
        try {
            InetAddress address = InetAddress.getByName(domain);
            String ip = address.getHostAddress();
            if (ip.equals("127.0.0.1") || ip.equals("0.0.0.0") || ip.startsWith("192.168") || ip.startsWith("10.")) {
                Runtime.getRuntime().halt(0);
            }
        } catch (Exception e) {
        }
    }

    private static void enableCertificatePinning(HttpsURLConnection conn) {
        try {
            SSLContext context = SSLContext.getInstance("TLS");
            TrustManager[] trustManagers = new TrustManager[] {
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() { return null; }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {
                            try {
                                MessageDigest md = MessageDigest.getInstance("SHA-256");
                                byte[] hash = md.digest(certs[0].getEncoded());
                                String certHash = "sha256/" + bytesToHex(hash);
                                if (!certHash.equals(EXPECTED_CERT_HASH)) {
                                    throw new SecurityException("Certificate pinning failed!");
                                }
                            } catch (Exception e) {
                                throw new SecurityException(e);
                            }
                        }
                    }
            };
            context.init(null, trustManagers, null);
            conn.setSSLSocketFactory(context.getSocketFactory());
        } catch (Exception e) {
            Runtime.getRuntime().halt(0);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    public static String post(String urlString, String body) {
        try {
            String domain = new URL(urlString).getHost();
            checkDNS(domain);

            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setDoOutput(true);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            try (java.io.OutputStream os = connection.getOutputStream()) {
                os.write(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }

            int responseCode = connection.getResponseCode();
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String inputLine;
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                return response.toString();
            }
        } catch (Exception e) {
            return "ERROR";
        }
        return "ERROR";
    }
}