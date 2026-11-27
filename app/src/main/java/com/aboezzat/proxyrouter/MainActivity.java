package com.aboezzat.proxyrouter;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;

public class MainActivity extends Activity {
    private static final int TEST_PORT = 8765;
    private TextView status;
    private TextView details;
    private TextView serverStatus;
    private TextView clientStatus;
    private volatile boolean serverRunning = false;
    private ServerSocket testServer;
    private Thread serverThread;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        refreshStatus();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(24));
        page.setBackgroundColor(Color.rgb(13, 19, 31));

        TextView title = new TextView(this);
        title.setText("AboEzzat Proxy Router");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(12), 0, dp(8));
        page.addView(title, match());

        TextView subtitle = new TextView(this);
        subtitle.setText("المرحلة الثانية: اختبار وصول أجهزة Hotspot");
        subtitle.setTextColor(Color.rgb(166, 184, 207));
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, dp(24));
        page.addView(subtitle, match());

        status = new TextView(this);
        status.setTextColor(Color.rgb(116, 224, 176));
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), dp(18), dp(12), dp(18));
        status.setBackgroundColor(Color.rgb(26, 39, 56));
        page.addView(status, match());

        details = new TextView(this);
        details.setTextColor(Color.rgb(225, 232, 242));
        details.setTextSize(15);
        details.setLineSpacing(dp(5), 1f);
        details.setPadding(dp(4), dp(16), dp(4), dp(16));
        page.addView(details, match());

        Button refresh = new Button(this);
        refresh.setText("تحديث حالة اتصال الإنترنت");
        refresh.setOnClickListener(v -> refreshStatus());
        page.addView(refresh, match());

        Button hotspot = new Button(this);
        hotspot.setText("فتح إعدادات نقطة الاتصال");
        hotspot.setOnClickListener(v -> openHotspotSettings());
        page.addView(hotspot, match());

        TextView section = new TextView(this);
        section.setText("اختبار الاتصال من جهاز آخر");
        section.setTextColor(Color.WHITE);
        section.setTextSize(19);
        section.setPadding(0, dp(22), 0, dp(8));
        page.addView(section, match());

        TextView explanation = new TextView(this);
        explanation.setText("شغّل خادم الاختبار هنا. بعد ذلك، من الموبايل المتصل بالهوت سبوت افتح عنوان الاختبار الظاهر بالأسفل في المتصفح. لو وصل الطلب، سيظهر عنوان الجهاز هنا.");
        explanation.setTextColor(Color.rgb(205, 216, 230));
        explanation.setTextSize(14);
        explanation.setLineSpacing(dp(4), 1f);
        page.addView(explanation, match());

        serverStatus = new TextView(this);
        serverStatus.setText("خادم الاختبار متوقف");
        serverStatus.setTextColor(Color.rgb(255, 207, 132));
        serverStatus.setTextSize(16);
        serverStatus.setPadding(0, dp(12), 0, dp(8));
        page.addView(serverStatus, match());

        Button startServer = new Button(this);
        startServer.setText("تشغيل خادم الاختبار");
        startServer.setOnClickListener(v -> startTestServer());
        page.addView(startServer, match());

        Button stopServer = new Button(this);
        stopServer.setText("إيقاف خادم الاختبار");
        stopServer.setOnClickListener(v -> stopTestServer());
        page.addView(stopServer, match());

        TextView addresses = new TextView(this);
        addresses.setTextColor(Color.rgb(116, 224, 176));
        addresses.setTextSize(14);
        addresses.setPadding(0, dp(12), 0, dp(12));
        addresses.setText("عناوين الاختبار ستظهر هنا بعد تشغيل الخادم.");
        page.addView(addresses, match());
        serverStatus.setTag(addresses);

        clientStatus = new TextView(this);
        clientStatus.setTextColor(Color.WHITE);
        clientStatus.setTextSize(14);
        clientStatus.setPadding(dp(12), dp(12), dp(12), dp(12));
        clientStatus.setBackgroundColor(Color.rgb(26, 39, 56));
        clientStatus.setText("لم يصل أي جهاز للاختبار بعد.");
        page.addView(clientStatus, match());

        TextView notice = new TextView(this);
        notice.setText("تنبيه: هذا الخادم يختبر وصول جهاز الهوت سبوت إلى التطبيق فقط. لا يعترض حركة الإنترنت ولا يحوّلها إلى SOCKS5. نجاح الاختبار لا يعني أن التوجيه التلقائي أصبح جاهزاً.");
        notice.setTextColor(Color.rgb(255, 207, 132));
        notice.setTextSize(14);
        notice.setPadding(dp(14), dp(16), dp(14), dp(16));
        notice.setBackgroundColor(Color.rgb(48, 39, 27));
        page.addView(notice, match());

        scroll.addView(page);
        setContentView(scroll);
    }

    private void refreshStatus() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        Network active = cm == null ? null : cm.getActiveNetwork();
        NetworkCapabilities caps = active == null ? null : cm.getNetworkCapabilities(active);

        boolean wifi = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        boolean validated = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        boolean captive = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);

        status.setText(validated ? "اتصال إنترنت مؤكد" : captive ? "شبكة تتطلب تسجيل دخول" : "لم يتم تأكيد الإنترنت");

        StringBuilder text = new StringBuilder();
        text.append("الشبكة النشطة: ").append(active == null ? "لا توجد" : "موجودة").append("\n");
        text.append("نوع الاتصال: ").append(wifi ? "Wi-Fi" : caps == null ? "غير معروف" : "ليس Wi-Fi").append("\n");
        text.append("الإنترنت مؤكد من أندرويد: ").append(validated ? "نعم" : "لا").append("\n");
        text.append("بوابة تسجيل الدخول Captive Portal: ").append(captive ? "مكتشفة" : "غير مكتشفة").append("\n\n");
        text.append("تم تجاوز اختبار تشغيل Wi-Fi وHotspot؛ الاختبار الحالي يفحص وصول جهاز آخر إلى التطبيق.");
        details.setText(text.toString());
    }

    private void startTestServer() {
        if (serverRunning) {
            serverStatus.setText("خادم الاختبار يعمل بالفعل على المنفذ " + TEST_PORT);
            return;
        }
        serverRunning = true;
        serverThread = new Thread(() -> {
            try {
                testServer = new ServerSocket(TEST_PORT, 20, InetAddress.getByName("0.0.0.0"));
                runOnUiThread(() -> {
                    serverStatus.setText("خادم الاختبار يعمل على المنفذ " + TEST_PORT);
                    TextView addresses = (TextView) serverStatus.getTag();
                    addresses.setText(buildAddressList());
                });
                while (serverRunning) {
                    Socket client = testServer.accept();
                    new Thread(() -> handleTestClient(client)).start();
                }
            } catch (Exception e) {
                if (serverRunning) {
                    runOnUiThread(() -> serverStatus.setText("تعذر تشغيل الخادم: " + e.getMessage()));
                }
            } finally {
                serverRunning = false;
                closeServerSocket();
            }
        }, "AboEzzat-Test-Server");
        serverThread.start();
    }

    private String buildAddressList() {
        StringBuilder result = new StringBuilder("جرّب العناوين التالية من متصفح الجهاز المتصل بالهوت سبوت:\n");
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface networkInterface : Collections.list(interfaces)) {
                if (!networkInterface.isUp() || networkInterface.isLoopback()) continue;
                for (InetAddress address : Collections.list(networkInterface.getInetAddresses())) {
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        result.append("http://").append(address.getHostAddress()).append(":").append(TEST_PORT).append("/\n");
                    }
                }
            }
        } catch (Exception e) {
            result.append("تعذر قراءة عناوين الشبكة: ").append(e.getMessage());
        }
        if (result.toString().endsWith(":\n")) {
            result.append("لم يظهر عنوان محلي؛ تأكد أن Hotspot يعمل.");
        }
        return result.toString();
    }

    private void handleTestClient(Socket client) {
        String remote = client.getInetAddress().getHostAddress();
        try (Socket socket = client;
             BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             OutputStream output = socket.getOutputStream()) {
            socket.setSoTimeout(5000);
            String requestLine = reader.readLine();
            int lines = 0;
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty() && lines++ < 30) { }
            String body = "AboEzzat Proxy Router: hotspot device reached the phone successfully.\nClient: " + remote + "\n";
            byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
            String header = "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: " + bodyBytes.length + "\r\nConnection: close\r\n\r\n";
            output.write(header.getBytes(StandardCharsets.UTF_8));
            output.write(bodyBytes);
            output.flush();
            runOnUiThread(() -> clientStatus.setText("نجح الاتصال من الجهاز: " + remote + "\nالطلب: " + (requestLine == null ? "غير معروف" : requestLine)));
        } catch (Exception e) {
            runOnUiThread(() -> clientStatus.setText("وصل جهاز " + remote + " لكن حدث خطأ أثناء الرد: " + e.getMessage()));
        }
    }

    private void stopTestServer() {
        serverRunning = false;
        closeServerSocket();
        serverStatus.setText("خادم الاختبار متوقف");
    }

    private void closeServerSocket() {
        try {
            if (testServer != null) testServer.close();
        } catch (Exception ignored) { }
        testServer = null;
    }

    private void openHotspotSettings() {
        try {
            startActivity(new Intent("android.settings.TETHER_SETTINGS"));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
            } catch (Exception ignored) {
                details.setText("افتح إعدادات الهاتف ثم: نقطة الاتصال المحمولة.");
            }
        }
    }

    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        stopTestServer();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (status != null) refreshStatus();
    }
}
