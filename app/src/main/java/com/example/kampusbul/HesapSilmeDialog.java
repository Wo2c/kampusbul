package com.example.kampusbul;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.function.Consumer;

public class HesapSilmeDialog {

    private static final String TAG = "HESAP_SILME";

    private static void mesaj(
            Activity activity,
            String text
    ) {

        Toast.makeText(
                activity,
                text,
                Toast.LENGTH_LONG
        ).show();
    }

    private static int dp(Activity activity, int value) {

        return (int) (
                value *
                        activity.getResources()
                                .getDisplayMetrics().density
                        + 0.5f
        );
    }

    private static boolean ayniKullanici(String uid) {

        FirebaseUser current =
                FirebaseAuth.getInstance().getCurrentUser();

        return current != null
                && uid.equals(current.getUid());
    }

    // =====================================
    // HESABI SIL
    // =====================================

    public static void goster(Activity activity) {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null || user.getEmail() == null) {

            mesaj(activity, "Oturum bulunamadı.");
            return;
        }

        EditText sifre = new EditText(activity);

        sifre.setHint("Mevcut şifren");

        sifre.setSingleLine(true);

        sifre.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        LinearLayout layout =
                new LinearLayout(activity);

        layout.setOrientation(
                LinearLayout.VERTICAL
        );

        layout.setPadding(
                dp(activity, 20),
                dp(activity, 10),
                dp(activity, 20),
                dp(activity, 10)
        );

        layout.addView(sifre);

        AlertDialog dialog =
                new AlertDialog.Builder(activity)

                        .setTitle("Hesabımı Sil")

                        .setMessage(
                                "Hesabını silmeden önce " +
                                        "güvenlik için mevcut şifreni gir.\n\n" +
                                        "Bu işlem geri alınamaz."
                        )

                        .setView(layout)

                        .setPositiveButton(
                                "Devam Et", null
                        )

                        .setNegativeButton(
                                "Vazgeç", null
                        )

                        .create();

        dialog.setOnShowListener(ignored -> {

            Button devam = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            devam.setOnClickListener(v -> {

                String password =
                        sifre.getText().toString();

                if (password.isEmpty()) {

                    sifre.setError(
                            "Mevcut şifreni gir."
                    );

                    sifre.requestFocus();
                    return;
                }

                if (!ayniKullanici(user.getUid())) {

                    dialog.dismiss();

                    mesaj(
                            activity,
                            "Oturum değişmiş. Tekrar giriş yap."
                    );

                    return;
                }

                devam.setEnabled(false);

                devam.setText("Doğrulanıyor...");

                AuthCredential credential =
                        EmailAuthProvider.getCredential(
                                user.getEmail(),
                                password
                        );

                user.reauthenticate(credential)

                        .addOnSuccessListener(unused -> {

                            if (activity.isFinishing()
                                    || activity.isDestroyed()
                                    || !dialog.isShowing()) {

                                return;
                            }

                            dialog.dismiss();

                            sonOnay(activity, user);
                        })

                        .addOnFailureListener(e -> {

                            if (activity.isFinishing()
                                    || activity.isDestroyed()
                                    || !dialog.isShowing()) {

                                return;
                            }

                            devam.setEnabled(true);

                            devam.setText("Devam Et");

                            hataGoster(
                                    activity,
                                    "Şifre Doğrulama",
                                    e
                            );
                        });
            });
        });

        dialog.show();
    }

    // =====================================
    // SON ONAY
    // =====================================

    private static void sonOnay(
            Activity activity,
            FirebaseUser user
    ) {

        AlertDialog dialog =
                new AlertDialog.Builder(activity)

                        .setTitle("Hesabımı Kalıcı Olarak Sil")

                        .setMessage(
                                "KampüsBul hesabını kalıcı olarak " +
                                        "silmek istediğine emin misin?\n\n" +

                                        "Silinecek bilgiler:\n\n" +

                                        "• Kayıp ve bulunan eşya ilanların\n" +

                                        "• Profil bilgilerin\n" +

                                        "• Kayıtlı kişisel bilgilerin\n" +

                                        "• Bu cihazın bildirim kaydı\n" +

                                        "• KampüsBul hesabın\n\n" +

                                        "Hesabın silindikten sonra " +
                                        "tekrar giriş yapamazsın.\n\n" +

                                        "Bu işlem geri alınamaz."
                        )

                        .setPositiveButton(
                                "Hesabımı Kalıcı Olarak Sil",
                                null
                        )

                        .setNegativeButton(
                                "Vazgeç",
                                null
                        )

                        .create();

        dialog.setOnShowListener(ignored -> {

            Button sil = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            Button vazgec = dialog.getButton(
                    AlertDialog.BUTTON_NEGATIVE
            );

            sil.setTextColor(Color.RED);

            sil.setOnClickListener(v -> {

                FirebaseUser current =
                        FirebaseAuth.getInstance()
                                .getCurrentUser();

                if (current == null
                        || !current.getUid().equals(
                        user.getUid()
                )) {

                    mesaj(
                            activity,
                            "Oturum değişmiş. " +
                                    "Tekrar giriş yapmalısın."
                    );

                    dialog.dismiss();
                    return;
                }

                sil.setEnabled(false);

                vazgec.setEnabled(false);

                sil.setText("Hesap Siliniyor...");

                String uid = user.getUid();

                Consumer<Exception> ilanHatasi = e -> {

                    vazgec.setEnabled(true);

                    silmeHatasi(
                            activity,
                            sil,
                            "İlanlar Silinirken",
                            e
                    );
                };

                Consumer<Exception> profilHatasi = e -> {

                    vazgec.setEnabled(true);

                    silmeHatasi(
                            activity,
                            sil,
                            "Profil Bilgileri Silinirken",
                            e
                    );
                };

                Consumer<Exception> hesapHatasi = e -> {

                    vazgec.setEnabled(true);

                    silmeHatasi(
                            activity,
                            sil,
                            "Hesap Silinirken",
                            e
                    );
                };

                // 1. ONCE ILANLARI SIL

                ilanlariSil(
                        uid,

                        () -> {

                            if (!ayniKullanici(uid)) {

                                profilHatasi.accept(
                                        new IllegalStateException(
                                                "Kullanıcı oturumu değişti."
                                        )
                                );

                                return;
                            }

                            // 2. BILDIRIM CIHAZ KAYDINI KALDIR
                            // Ozel profil silinmeden once yapilir.

                            bildirimKaydiniTemizle(

                                    activity,

                                    uid,

                                    () -> {

                                        if (!ayniKullanici(uid)) {

                                            profilHatasi.accept(
                                                    new IllegalStateException(
                                                            "Kullanıcı oturumu değişti."
                                                    )
                                            );

                                            return;
                                        }

                                        // 3. PROFIL VERILERINI SIL

                                        profilVerileriniSil(

                                                uid,

                                                () -> {

                                                    // 4. EN SON GIRIS HESABINI SIL

                                                    authHesabiniSil(
                                                            activity,
                                                            user,
                                                            dialog,
                                                            hesapHatasi
                                                    );
                                                },

                                                profilHatasi
                                        );
                                    }
                            );
                        },

                        ilanHatasi
                );
            });
        });

        dialog.setCancelable(false);

        dialog.show();
    }

    // =====================================
    // BILDIRIM KAYDINI TEMIZLE
    // =====================================

    private static void bildirimKaydiniTemizle(
            Activity activity,
            String uid,
            Runnable tamamlandi
    ) {

        Context appContext =
                activity.getApplicationContext();

        NotificationManagerCompat
                .from(appContext)
                .cancelAll();

        if (!ayniKullanici(uid)) {

            tamamlandi.run();
            return;
        }

        Handler handler =
                new Handler(Looper.getMainLooper());

        final boolean[] bitti = {false};

        Runnable devamEt = () -> {

            if (bitti[0]) {
                return;
            }

            bitti[0] = true;

            tamamlandi.run();
        };

        // Bildirim sunucusu yanit vermezse
        // hesap silme islemi engellenmesin.

        handler.postDelayed(
                devamEt,
                8000L
        );

        try {

            KampusBildirimApi.cihazKaydiniSil(

                    appContext,

                    basarili -> {

                        handler.removeCallbacks(devamEt);

                        if (basarili) {

                            Log.d(
                                    TAG,
                                    "Bildirim cihaz kaydi kaldirildi."
                            );

                        } else {

                            Log.w(
                                    TAG,
                                    "Bildirim cihaz kaydi kaldirilamadi."
                            );
                        }

                        devamEt.run();
                    }
            );

        } catch (Exception e) {

            handler.removeCallbacks(devamEt);

            Log.w(
                    TAG,
                    "Bildirim temizleme islemi tamamlanamadi."
            );

            devamEt.run();
        }
    }

    // =====================================
    // HATA PENCERESI
    // =====================================

    private static void silmeHatasi(
            Activity activity,
            Button silButonu,
            String asama,
            Exception e
    ) {

        if (activity.isFinishing()
                || activity.isDestroyed()) {

            return;
        }

        silButonu.setEnabled(true);

        silButonu.setText(
                "Hesabımı Kalıcı Olarak Sil"
        );

        hataGoster(activity, asama, e);
    }

    private static void hataGoster(
            Activity activity,
            String asama,
            Exception e
    ) {

        // Teknik hata ayrintilari sadece Logcat'te tutulur.

        Log.e(
                TAG,
                "İşlem başarısız: " + asama,
                e
        );

        if (activity.isFinishing()
                || activity.isDestroyed()) {

            return;
        }

        boolean sifreAsamasi =
                "Şifre Doğrulama".equals(asama);

        String baslik;
        String aciklama;

        if (sifreAsamasi) {

            baslik = "Doğrulama Başarısız";

            aciklama =
                    "Şifren doğrulanamadı.\n\n" +
                            "Şifreni ve internet bağlantını " +
                            "kontrol ederek tekrar dene.";

        } else {

            baslik = "Hesap Silme Hatası";

            aciklama =
                    "Hesabın silinirken bir sorun oluştu.\n\n" +

                            "İşlem aşaması: " + asama + "\n\n" +

                            "Bazı bilgiler silinmiş olabilir. " +
                            "Lütfen tekrar denemeden önce " +
                            "destek ekibiyle iletişime geç.";
        }

        new AlertDialog.Builder(activity)

                .setTitle(baslik)

                .setMessage(aciklama)

                .setPositiveButton("Tamam", null)

                .show();
    }

    // =====================================
    // ILANLARI SIL
    // =====================================

    private static void ilanlariSil(
            String uid,
            Runnable tamamlandi,
            Consumer<Exception> hata
    ) {

        if (!ayniKullanici(uid)) {

            hata.accept(
                    new IllegalStateException(
                            "Kullanıcı oturumu değişti."
                    )
            );

            return;
        }

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        db.collection("ilanlar")

                .whereEqualTo("kullaniciId", uid)

                .limit(100)

                .get(Source.SERVER)

                .addOnSuccessListener(result -> {

                    if (!ayniKullanici(uid)) {

                        hata.accept(
                                new IllegalStateException(
                                        "Kullanıcı oturumu değişti."
                                )
                        );

                        return;
                    }

                    if (result.isEmpty()) {

                        tamamlandi.run();

                        return;
                    }

                    WriteBatch batch = db.batch();

                    for (QueryDocumentSnapshot belge :
                            result) {

                        batch.delete(
                                belge.getReference()
                        );
                    }

                    batch.commit()

                            .addOnSuccessListener(unused -> {

                                // 100'den fazla ilan varsa
                                // sonraki grubu sil.

                                ilanlariSil(
                                        uid,
                                        tamamlandi,
                                        hata
                                );
                            })

                            .addOnFailureListener(e ->
                                    hata.accept(e)
                            );
                })

                .addOnFailureListener(e ->
                        hata.accept(e)
                );
    }

    // =====================================
    // PROFIL VERILERINI SIL
    // =====================================

    private static void profilVerileriniSil(
            String uid,
            Runnable tamamlandi,
            Consumer<Exception> hata
    ) {

        if (!ayniKullanici(uid)) {

            hata.accept(
                    new IllegalStateException(
                            "Kullanıcı oturumu değişti."
                    )
            );

            return;
        }

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        WriteBatch batch = db.batch();

        batch.delete(
                db.collection("kullaniciOzel")
                        .document(uid)
        );

        batch.delete(
                db.collection("kullanicilar")
                        .document(uid)
        );

        batch.commit()

                .addOnSuccessListener(unused -> {

                    tamamlandi.run();
                })

                .addOnFailureListener(e -> {

                    hata.accept(e);
                });
    }

    // =====================================
    // GIRIS HESABINI SIL
    // =====================================

    private static void authHesabiniSil(
            Activity activity,
            FirebaseUser user,
            AlertDialog dialog,
            Consumer<Exception> hata
    ) {

        String uid = user.getUid();

        if (!ayniKullanici(uid)) {

            hata.accept(
                    new IllegalStateException(
                            "Kullanıcı oturumu değişti."
                    )
            );

            return;
        }

        user.delete()

                .addOnSuccessListener(unused -> {

                    Context appContext =
                            activity.getApplicationContext();

                    // CIHAZDAKI PROFIL FOTOGRAFINI TEMIZLE

                    appContext.getSharedPreferences(
                                    "KampusBulProfilFotograflari",
                                    Context.MODE_PRIVATE
                            )

                            .edit()

                            .remove("foto_" + uid)

                            .apply();

                    FirebaseUser current =
                            FirebaseAuth.getInstance()
                                    .getCurrentUser();

                    // Baska hesap acildiysa
                    // yeni hesabin oturumunu kapatma.

                    if (current != null
                            && !uid.equals(current.getUid())) {

                        if (!activity.isFinishing()
                                && !activity.isDestroyed()) {

                            dialog.dismiss();
                        }

                        return;
                    }

                    // HATIRLANAN E-POSTA BILGISINI TEMIZLE

                    appContext.getSharedPreferences(
                                    "BozokEsyaBulPrefs",
                                    Context.MODE_PRIVATE
                            )

                            .edit()

                            .remove("kayitliEmail")

                            .putBoolean(
                                    "beniHatirla",
                                    false
                            )

                            .apply();

                    FirebaseAuth.getInstance().signOut();

                    // ESKI HESABA AIT TELEFON
                    // BILDIRIMLERINI TEMIZLE

                    NotificationManagerCompat
                            .from(appContext)
                            .cancelAll();

                    if (activity.isFinishing()
                            || activity.isDestroyed()) {

                        return;
                    }

                    dialog.dismiss();

                    mesaj(
                            activity,
                            "KampüsBul hesabın, profil bilgilerin " +
                                    "ve ilan kayıtların silindi."
                    );

                    // GIRIS EKRANINA DON

                    Intent intent = new Intent(
                            activity,
                            GirisActivity.class
                    );

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    activity.startActivity(intent);

                    activity.finish();
                })

                .addOnFailureListener(e -> {

                    hata.accept(e);
                });
    }
}
