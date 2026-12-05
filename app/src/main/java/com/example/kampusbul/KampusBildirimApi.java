
package com.example.kampusbul;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.HttpsURLConnection;

public final class KampusBildirimApi {

    private static final String TAG =
            "KampusBildirim";

    private static final String SUNUCU =
            "https://kampusbul-bildirim.umutsalih36.workers.dev";

    private static final ExecutorService EXECUTOR =
            Executors.newSingleThreadExecutor();

    private static final Handler MAIN_HANDLER =
            new Handler(Looper.getMainLooper());

    private KampusBildirimApi() {
    }

    public interface SonucCallback {

        void tamamlandi(boolean basarili);
    }

    // Aktif Firebase kullanıcısını getir.
    private static FirebaseUser aktifKullanici() {

        return FirebaseAuth.getInstance()
                .getCurrentUser();
    }

    private static boolean ayniKullanici(String uid) {

        FirebaseUser kullanici = aktifKullanici();

        return kullanici != null
                && kullanici.getUid().equals(uid);
    }

    private static boolean gecerliId(String id) {

        return id != null
                && !id.trim().isEmpty()
                && id.length() <= 256
                && !id.contains("/")
                && !id.contains("\\")
                && !id.equals(".")
                && !id.equals("..");
    }

    // Telefonun bildirim iznini kontrol et.
    public static boolean bildirimIzniVar(
            Context context) {

        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {

            return false;
        }

        return NotificationManagerCompat
                .from(context)
                .areNotificationsEnabled();
    }

    // Oturum açan kullanıcının cihazını kaydet.
    public static void cihazKaydet(Context context) {

        Context appContext =
                context.getApplicationContext();

        if (!bildirimIzniVar(appContext)) {
            return;
        }

        FirebaseUser kullanici = aktifKullanici();

        if (kullanici == null) {
            return;
        }

        String uid = kullanici.getUid();

        EXECUTOR.execute(() -> {

            try {

                String token = Tasks.await(
                        FirebaseMessaging.getInstance()
                                .getToken(),
                        15,
                        TimeUnit.SECONDS
                );

                if (!ayniKullanici(uid)
                        || !bildirimIzniVar(appContext)) {
                    return;
                }

                if (token == null
                        || token.trim().isEmpty()) {
                    return;
                }

                JSONObject veri = new JSONObject();
                veri.put("token", token);

                boolean sonuc = istekGonder(
                        "/register",
                        kullanici,
                        veri
                );

                Log.d(TAG,
                        sonuc
                                ? "Bildirim cihaz kaydi basarili"
                                : "Bildirim cihaz kaydi basarisiz"
                );

            } catch (Exception e) {

                Log.w(TAG,
                        "Bildirim cihaz kaydi tamamlanamadi"
                );
            }
        });
    }

    // Firebase cihaz anahtarı yenilendiğinde çağrılır.
    public static void tokenYenilendi(
            Context context,
            String token) {

        Context appContext =
                context.getApplicationContext();

        if (!bildirimIzniVar(appContext)
                || token == null
                || token.trim().isEmpty()) {
            return;
        }

        FirebaseUser kullanici = aktifKullanici();

        if (kullanici == null) {
            return;
        }

        String uid = kullanici.getUid();

        EXECUTOR.execute(() -> {

            try {

                if (!ayniKullanici(uid)
                        || !bildirimIzniVar(appContext)) {
                    return;
                }

                JSONObject veri = new JSONObject();
                veri.put("token", token);

                istekGonder(
                        "/register",
                        kullanici,
                        veri
                );

            } catch (Exception e) {

                Log.w(TAG,
                        "Bildirim anahtari yenilenemedi"
                );
            }
        });
    }

    // Mesaj Firestore'a başarıyla kaydedildikten
    // sonra çağrılır.
    public static void mesajBildir(
            String gonderenUid,
            String sohbetId,
            String mesajId) {

        if (!gecerliId(gonderenUid)
                || !gecerliId(sohbetId)
                || !gecerliId(mesajId)) {
            return;
        }

        FirebaseUser kullanici = aktifKullanici();

        if (kullanici == null
                || !kullanici.getUid()
                .equals(gonderenUid)) {
            return;
        }

        EXECUTOR.execute(() -> {

            try {

                if (!ayniKullanici(gonderenUid)) {
                    return;
                }

                JSONObject veri = new JSONObject();

                veri.put("chatId", sohbetId);
                veri.put("messageId", mesajId);

                // Mesaj içeriği veya alıcı UID
                // sunucuya gönderilmez.
                boolean sonuc = istekGonder(
                        "/notify",
                        kullanici,
                        veri
                );

                Log.d(TAG,
                        sonuc
                                ? "Bildirim istegi tamamlandi"
                                : "Bildirim istegi basarisiz"
                );

            } catch (Exception e) {

                // Bildirim hatası normal mesajlaşmayı
                // hiçbir şekilde iptal etmez.
                Log.w(TAG,
                        "Mesaj bildirim istegi tamamlanamadi"
                );
            }
        });
    }

    // Hesaptan çıkmadan önce cihaz kaydını kaldır.
    public static void cihazKaydiniSil(
            Context context,
            SonucCallback callback) {

        Context appContext =
                context.getApplicationContext();

        FirebaseUser kullanici = aktifKullanici();

        NotificationManagerCompat
                .from(appContext)
                .cancelAll();

        if (kullanici == null) {

            sonucBildir(callback, false);
            return;
        }

        EXECUTOR.execute(() -> {

            boolean basarili = false;

            try {

                String token = Tasks.await(
                        FirebaseMessaging.getInstance()
                                .getToken(),
                        10,
                        TimeUnit.SECONDS
                );

                if (token != null
                        && !token.trim().isEmpty()) {

                    JSONObject veri = new JSONObject();

                    veri.put("token", token);

                    basarili = istekGonder(
                            "/unregister",
                            kullanici,
                            veri
                    );
                }

            } catch (Exception e) {

                Log.w(TAG,
                        "Cihaz kaydi kaldirilamadi"
                );

            } finally {

                sonucBildir(callback, basarili);
            }
        });
    }

    private static void sonucBildir(
            SonucCallback callback,
            boolean basarili) {

        if (callback != null) {

            MAIN_HANDLER.post(
                    () -> callback.tamamlandi(basarili)
            );
        }
    }

    // Firebase oturum anahtarıyla güvenli
    // HTTPS bağlantısı oluştur.
    private static boolean istekGonder(
            String yol,
            FirebaseUser kullanici,
            JSONObject veri) throws Exception {

        if (!ayniKullanici(kullanici.getUid())) {
            return false;
        }

        String idToken = Tasks.await(
                kullanici.getIdToken(false),
                10,
                TimeUnit.SECONDS
        ).getToken();

        if (idToken == null
                || idToken.trim().isEmpty()) {
            return false;
        }

        if (!ayniKullanici(kullanici.getUid())) {
            return false;
        }

        HttpsURLConnection connection = null;

        try {

            URL url = new URL(SUNUCU + yol);

            connection =
                    (HttpsURLConnection)
                            url.openConnection();

            connection.setRequestMethod("POST");

            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);

            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setDoOutput(true);

            connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + idToken
            );

            byte[] icerik = veri.toString()
                    .getBytes(StandardCharsets.UTF_8);

            connection.setFixedLengthStreamingMode(
                    icerik.length
            );

            try (OutputStream output =
                         connection.getOutputStream()) {

                output.write(icerik);
                output.flush();
            }

            int durumKodu =
                    connection.getResponseCode();

            Log.d(TAG,
                    "Bildirim HTTP sonucu: " + durumKodu
            );

            return durumKodu >= 200
                    && durumKodu < 300;

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
