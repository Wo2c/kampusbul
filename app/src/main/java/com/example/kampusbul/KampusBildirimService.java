
package com.example.kampusbul;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class KampusBildirimService
        extends FirebaseMessagingService {

    public static final String KANAL_ID =
            "kampusbul_mesajlar";

    // FIREBASE CIHAZ ANAHTARI YENILENDIGINDE

    @Override
    public void onNewToken(@NonNull String token) {

        super.onNewToken(token);

        KampusBildirimApi.tokenYenilendi(
                getApplicationContext(),
                token
        );
    }

    // YENI MESAJ BILDIRIMI AL

    @Override
    public void onMessageReceived(
            @NonNull RemoteMessage remoteMessage) {

        super.onMessageReceived(remoteMessage);

        Map<String, String> veri =
                remoteMessage.getData();

        String tur = veri.get("type");
        String aliciUid = veri.get("recipientUid");
        String sohbetId = veri.get("chatId");
        String mesajId = veri.get("messageId");

        if (!"new_message".equals(tur)) {
            return;
        }

        if (!gecerliId(aliciUid)
                || !gecerliId(sohbetId)
                || !gecerliId(mesajId)) {
            return;
        }

        // Bildirim yalnizca dogru hesaba gosterilir.

        FirebaseUser kullanici =
                FirebaseAuth.getInstance().getCurrentUser();

        if (kullanici == null
                || !kullanici.getUid().equals(aliciUid)) {
            return;
        }

        bildirimGoster(aliciUid, sohbetId, mesajId);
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

    // BILDIRIM KANALI

    public static void kanalOlustur(Context context) {

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.O) {

            NotificationChannel kanal =
                    new NotificationChannel(
                            KANAL_ID,
                            "Yeni mesajlar",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            kanal.setDescription(
                    "KampüsBul yeni mesaj bildirimleri"
            );

            kanal.enableVibration(true);
            kanal.enableLights(true);

            kanal.setLightColor(
                    Color.parseColor("#8054CE")
            );

            kanal.setLockscreenVisibility(
                    Notification.VISIBILITY_PRIVATE
            );

            NotificationManager manager =
                    context.getSystemService(
                            NotificationManager.class
                    );

            if (manager != null) {
                manager.createNotificationChannel(kanal);
            }
        }
    }

    // TELEFONA BILDIRIM GOSTER

    @SuppressLint("MissingPermission")
    private void bildirimGoster(
            String aliciUid,
            String sohbetId,
            String mesajId) {

        // Android 13 ve uzeri bildirim izni.

        if (Build.VERSION.SDK_INT >= 33) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                return;
            }
        }

        NotificationManagerCompat manager =
                NotificationManagerCompat.from(this);

        if (!manager.areNotificationsEnabled()) {
            return;
        }

        kanalOlustur(this);

        // Bildirime dokunulunca ilgili sohbet acilir.

        Intent intent = new Intent(
                this,
                SohbetActivity.class
        );

        intent.putExtra("sohbetId", sohbetId);
        intent.putExtra("bildirimAliciUid", aliciUid);

        intent.setData(
                new Uri.Builder()
                        .scheme("kampusbul")
                        .authority("mesaj")
                        .appendPath(aliciUid)
                        .appendPath(sohbetId)
                        .appendPath(mesajId)
                        .build()
        );

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        this,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE
                );

        // Mesaj icerigi ve gonderen adi gizli kalir.

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        this,
                        KANAL_ID
                )
                        .setSmallIcon(
                                android.R.drawable.stat_notify_chat
                        )
                        .setContentTitle(
                                "Yeni mesajınız var!"
                        )
                        .setContentText(
                                "Mesajınızı okumak için dokunun."
                        )
                        .setColor(
                                Color.parseColor("#8054CE")
                        )
                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH
                        )
                        .setCategory(
                                NotificationCompat.CATEGORY_MESSAGE
                        )
                        .setVisibility(
                                NotificationCompat.VISIBILITY_PRIVATE
                        )
                        .setDefaults(
                                NotificationCompat.DEFAULT_ALL
                        )
                        .setAutoCancel(true)
                        .setOnlyAlertOnce(true)
                        .setContentIntent(pendingIntent);

        // Bildirimden once aktif hesabi tekrar kontrol et.

        FirebaseUser aktifKullanici =
                FirebaseAuth.getInstance().getCurrentUser();

        if (aktifKullanici == null
                || !aktifKullanici.getUid().equals(aliciUid)) {
            return;
        }

        try {

            manager.notify(
                    aliciUid + "_" + sohbetId
                            + "_" + mesajId,
                    1,
                    builder.build()
            );

        } catch (SecurityException ignored) {

            // Bildirim izni kaldirilmissa uygulama cokmesin.
        }
    }
}
