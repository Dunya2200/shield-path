import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Zero-dependency LAN Wi-Fi HTTP server to download Shield Path APK directly onto your phone.
 * Prefers the latest signed Release APK (v1.1.0 -> v1.0.0), falling back to debug APK otherwise.
 */
public class ApkShareServer {
    private static File resolveApk() {
        File r231 = new File("releases/v2.3.1/shield-path-v2.3.1-android.apk");
        if (r231.exists()) return r231;
        File r23 = new File("releases/v2.3.0/shield-path-v2.3.0-android.apk");
        if (r23.exists()) return r23;
        File r22 = new File("releases/v2.2.0/shield-path-v2.2.0-android.apk");
        if (r22.exists()) return r22;
        File r21 = new File("releases/v2.1.0/shield-path-v2.1.0-android.apk");
        if (r21.exists()) return r21;
        File r20 = new File("releases/v2.0.0/shield-path-v2.0.0-android.apk");
        if (r20.exists()) return r20;
        File r12 = new File("releases/v1.2.0/shield-path-v1.2.0-android.apk");
        if (r12.exists()) return r12;
        File r11 = new File("releases/v1.1.0/shield-path-v1.1.0-android.apk");
        if (r11.exists()) return r11;
        File r10 = new File("releases/v1.0.0/shield-path-v1.0.0-android.apk");
        if (r10.exists()) return r10;
        return new File("android/build/outputs/apk/debug/android-debug.apk");
    }

    public static void main(String[] args) throws Exception {
        File apk = resolveApk();
        if (!apk.exists()) {
            System.out.println("ERROR: No APK found. Build release or debug APK first!");
            System.exit(1);
        }

        int port = 8080;
        String ip = detectLanIp();
        String url = "http://" + ip + ":" + port + "/";

        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);

        server.createContext("/", exchange -> {
            File active = resolveApk();
            String name = active.getName();
            boolean isV231 = name.contains("v2.3.1");
            boolean isV23 = name.contains("v2.3.0");
            boolean isV22 = name.contains("v2.2.0");
            boolean isV21 = name.contains("v2.1.0");
            boolean isV20 = name.contains("v2.0.0");
            boolean isV12 = name.contains("v1.2.0");
            boolean isV11 = name.contains("v1.1.0");
            boolean isRel = name.contains("v2.") || name.contains("v1.");
            String dlName = isV231 ? "shield-path-v2.3.1.apk"
                          : (isV23 ? "shield-path-v2.3.0.apk"
                          : (isV22 ? "shield-path-v2.2.0.apk"
                          : (isV21 ? "shield-path-v2.1.0.apk"
                          : (isV20 ? "shield-path-v2.0.0.apk"
                          : (isV12 ? "shield-path-v1.2.0.apk"
                          : (isV11 ? "shield-path-v1.1.0.apk"
                          : (isRel ? "shield-path-v1.0.0.apk" : "shield-path-debug.apk")))))));

            String path = exchange.getRequestURI().getPath();
            if ("/shield-path.apk".equals(path)) {
                byte[] bytes = Files.readAllBytes(active.toPath());
                exchange.getResponseHeaders().set("Content-Type", "application/vnd.android.package-archive");
                exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + dlName + "\"");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                System.out.println("[" + timeNow() + "] " + dlName + " downloaded by "
                        + exchange.getRemoteAddress().getAddress().getHostAddress());
                return;
            }

            double mb = active.length() / (1024.0 * 1024.0);
            String mod = new SimpleDateFormat("HH:mm:ss dd.MM.yyyy").format(new Date(active.lastModified()));
            String ver = isV231 ? "v2.3.1" : (isV23 ? "v2.3.0" : (isV22 ? "v2.2.0" : (isV21 ? "v2.1.0" : (isV20 ? "v2.0.0" : (isV12 ? "v1.2.0" : (isV11 ? "v1.1.0" : (isRel ? "v1.0.0" : "APK")))))));
            String badge = isV231
                ? "Релиз v2.3.1 — Исправлено отображение букв Й и Ё в пиксельном шрифте!"
                : (isV23
                ? "Релиз v2.3.0 — Новый саундтрек и SFX в духе Тоби Фокса (8 тем OGG + 24 звука)!"
                : (isV22
                ? "Релиз v2.2.0 — Отзывчивое управление, крупные кнопки, новый 5-9 и усиленный Босс!"
                : (isV21
                ? "Релиз v2.1.0 — Парение на щите, Кольца ветра, Хрупкие уступы, Призмы и Босс!"
                : (isV20 ? "Финальный релиз v2.0.0 — Все 5 миров (50 уровней) + Финальный Босс!"
                : (isV12 ? "Релиз v1.2.0 — Бирюзовые водопады + Рывок щитом"
                : (isV11 ? "Релиз v1.1.0 — Рыжая каменоломня + Настройки кнопок"
                : (isRel ? "Релиз v1.0.0 — Солнечная опушка" : "Тестовая сборка под Android")))))));
            String note = isRel
                ? "Подписано ключом релиза: обновится поверх прошлой версии с сохранением прогресса!"
                : "Если телефон спросит разрешение — разреши установку из браузера.";

            String html = "<!DOCTYPE html><html lang='ru'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>Путь Щитоносца — " + ver + "</title>"
                + "<style>"
                + "body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;"
                + "background:linear-gradient(160deg,#2c2345,#7d4f6b,#d49852);font-family:system-ui,-apple-system,sans-serif;color:#fff;padding:20px;box-sizing:border-box;}"
                + ".card{background:rgba(20,16,28,.92);border:2px solid #f2b632;border-radius:18px;padding:28px 24px;max-width:380px;width:100%;text-align:center;box-shadow:0 14px 40px rgba(0,0,0,.45);}"
                + "h1{margin:0 0 8px;font-size:24px;color:#fff07c;}"
                + "p{margin:6px 0;color:#cbd5e1;font-size:14px;}"
                + ".btn{display:block;margin:22px 0 14px;padding:16px 20px;background:linear-gradient(180deg,#52c459,#2f8c39);"
                + "color:#fff;text-decoration:none;font-weight:700;font-size:18px;border-radius:12px;border:2px solid #96f28a;box-shadow:0 6px 0 #1f5c26;}"
                + ".btn:active{transform:translateY(3px);box-shadow:0 3px 0 #1f5c26;}"
                + ".meta{font-size:12px;color:#94a3b8;margin-top:12px;}"
                + ".qr{margin-top:16px;background:#fff;padding:10px;border-radius:10px;display:inline-block;}"
                + "</style></head><body><div class='card'>"
                + "<h1>Путь Щитоносца</h1>"
                + "<p>" + badge + "</p>"
                + "<a class='btn' href='/shield-path.apk'>Скачать APK (" + String.format(Locale.US, "%.1f МБ", mb) + ")</a>"
                + "<p class='meta'>Собрано: " + mod + "</p>"
                + "<p class='meta'>" + note + "</p>"
                + "<div class='qr'><img alt='QR' width='180' height='180' src='https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=" + URLEncoder.encode(url, "UTF-8") + "'/></div>"
                + "<p class='meta'>Адрес: <b>" + url + "</b></p>"
                + "</div></body></html>";

            byte[] out = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, out.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(out);
            }
        });

        server.start();
        System.out.println("============================================================");
        System.out.println("  RAZDACHA APK NA TELEFON ZAPUSHCHENA! (" + apk.getName() + ")");
        System.out.println("  Otkroi v brauzere telefona:  " + url);
        System.out.println("============================================================");
    }

    private static String timeNow() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date());
    }

    private static String detectLanIp() {
        try {
            String fallback = "127.0.0.1";
            Enumeration<NetworkInterface> nics = NetworkInterface.getNetworkInterfaces();
            while (nics.hasMoreElements()) {
                NetworkInterface nic = nics.nextElement();
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) continue;
                String name = nic.getDisplayName().toLowerCase(Locale.ROOT);
                if (name.contains("virtual") || name.contains("vmware") || name.contains("vbox") || name.contains("wsl") || name.contains("radmin")) {
                    continue;
                }
                Enumeration<InetAddress> addrs = nic.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (ip.startsWith("192.168.") || ip.startsWith("10.")) return ip;
                        fallback = ip;
                    }
                }
            }
            return fallback;
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }
}
