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

public class MainActivity extends Activity {
    private TextView status;
    private TextView details;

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
        subtitle.setText("اختبار مشاركة اتصال MikroTik عبر الهاتف");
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
        details.setPadding(dp(4), dp(20), dp(4), dp(20));
        page.addView(details, match());

        Button refresh = new Button(this);
        refresh.setText("تحديث حالة الاتصال");
        refresh.setOnClickListener(v -> refreshStatus());
        page.addView(refresh, match());

        Button hotspot = new Button(this);
        hotspot.setText("فتح إعدادات نقطة الاتصال");
        hotspot.setOnClickListener(v -> openHotspotSettings());
        page.addView(hotspot, match());

        TextView notice = new TextView(this);
        notice.setText("مهم: هذا الإصدار يفحص اتصال الهاتف فقط. أندرويد لا يسمح عادةً لتطبيق عادي، بدون Root أو VPN، بتحويل حركة كل أجهزة Hotspot تلقائياً إلى SOCKS5. لن نعرض التوجيه على أنه يعمل قبل إثباته على الجهاز الحقيقي.");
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
        text.append("الخطوة الحالية: إثبات سلوك مشاركة Wi-Fi على هاتف Xiaomi 15T Pro، ثم تحديد هل يمكن تمرير حركة أجهزة Hotspot بدون صلاحيات نظام.");
        details.setText(text.toString());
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
    protected void onResume() {
        super.onResume();
        if (status != null) refreshStatus();
    }
}
