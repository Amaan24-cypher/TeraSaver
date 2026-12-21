package com.example.teradl;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.Toast;
import java.util.regex.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setUserAgentString("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36");
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) {
                String scheme = Uri.parse(u).getScheme();
                return !"https".equals(scheme) && !"http".equals(scheme);
            }
        });
        web.setDownloadListener(new DownloadListener() {
            @Override public void onDownloadStart(String url, String ua, String disposition, String mime, long len) {
                try {
                    String name = URLUtil.guessFileName(url, disposition, mime);
                    DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                    String cookie = CookieManager.getInstance().getCookie(url);
                    if (cookie != null) r.addRequestHeader("Cookie", cookie);
                    r.addRequestHeader("User-Agent", ua);
                    r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                    ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                    toast("Downloading " + name);
                } catch (Exception e) { toast("Could not download this file"); }
            }
        });
        open(getIntent());
        checkUpdate();
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); open(i); }

    private void open(Intent i) {
        String text = i.getStringExtra(Intent.EXTRA_TEXT);
        String url = "https://www.terabox.com";
        if (text != null) {
            Matcher m = Pattern.compile("https?://\\S+").matcher(text);
            if (m.find()) url = m.group();
            else toast("No link found in shared text");
        }
        web.loadUrl(url);
    }

    private void checkUpdate() {
        new Thread(() -> {
            try {
                String repo = new BufferedReader(new InputStreamReader(getAssets().open("repo.txt"))).readLine();
                if (repo == null || repo.isEmpty()) return;
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/" + repo + "/releases/latest").openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                StringBuilder body = new StringBuilder();
                try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                    for (String line; (line = in.readLine()) != null; ) body.append(line);
                }
                JSONObject release = new JSONObject(body.toString());
                long latest = Long.parseLong(release.getString("tag_name").substring(1));
                long mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
                String page = release.getString("html_url");
                if (latest <= mine) return;
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    new AlertDialog.Builder(this)
                        .setTitle("Update available")
                        .setMessage("Version " + latest + " is ready.")
                        .setPositiveButton("Get it", (d, w) -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(page))))
                        .setNegativeButton("Later", null)
                        .show();
                });
            } catch (Exception ignored) { }
        }).start();
    }

    private void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
