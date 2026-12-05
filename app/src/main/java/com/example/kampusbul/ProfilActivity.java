
package com.example.kampusbul;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

public class ProfilActivity extends AppCompatActivity {

    private static final int FOTO_SEC_KODU = 1001;
    private static final Locale TR = new Locale("tr", "TR");

    private static final String ELLE_YAZ =
            "Listede yok, kendim yazacağım";

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private SharedPreferences fotoTercihleri;

    private TextView tvAdSoyad;
    private TextView tvEmail;
    private TextView tvUniversite;
    private TextView tvKampus;
    private TextView tvFakulte;
    private TextView tvBolum;
    private TextView tvPuan;
    private TextView tvDegerlendirmeSayisi;
    private TextView tvRozet;
    private TextView tvAvatarHarf;
    private ImageView ivProfilFoto;

    private String mevcutUniversiteId = "";

    private LinearLayout yorumlarPaneli;
    private ListenerRegistration yorumDinleyici;
    private ListenerRegistration profilDinleyici;

    private boolean profilEkraniAcik;
    private int yorumSurumu;
    private int profilSurumu;

    // BILDIRIM GUVENLI CIKIS
    private boolean cikisYapiliyor = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        fotoTercihleri = getSharedPreferences(
                "KampusBulProfilFotograflari",
                Context.MODE_PRIVATE
        );

        tvAdSoyad = findViewById(R.id.tvAdSoyad);
        tvEmail = findViewById(R.id.tvEmail);
        tvUniversite = findViewById(R.id.tvUniversite);
        tvKampus = findViewById(R.id.tvKampus);
        tvFakulte = findViewById(R.id.tvFakulte);
        tvBolum = findViewById(R.id.tvBolum);
        tvPuan = findViewById(R.id.tvPuan);

        tvDegerlendirmeSayisi =
                findViewById(R.id.tvDegerlendirmeSayisi);

        tvRozet = findViewById(R.id.tvRozet);
        tvAvatarHarf = findViewById(R.id.tvAvatarHarf);
        ivProfilFoto = findViewById(R.id.ivProfilFoto);

        Button btnFotografSec =
                findViewById(R.id.btnFotografSec);

        Button btnAyarlar =
                findViewById(R.id.btnProfiliDuzenle);

        Button btnBenimIlanlarim =
                findViewById(R.id.btnBenimIlanlarim);

        Button btnCikisYap =
                findViewById(R.id.btnCikisYap);

        kartStili(R.id.cardKimlik);
        kartStili(R.id.cardOkul);
        kartStili(R.id.cardPuan);
        kartStili(R.id.cardIslemler);

        yorumBolumuOlustur();

        tvAvatarHarf.setBackground(
                daire(Color.parseColor("#2563EB"))
        );

        ivProfilFoto.setBackground(
                daire(Color.parseColor("#DCE6F8"))
        );

        ivProfilFoto.setClipToOutline(true);

        btnAyarlar.setText("⚙ Ayarlar");

        btnAyarlar.setOnClickListener(
                v -> ayarlariAc()
        );

        // PROFIL FOTOGRAFI VE AVATAR EKRANI

        btnFotografSec.setText(
                "📷 Fotoğraf Yükle veya Avatar Seç"
        );

        btnFotografSec.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ProfilActivity.this,
                    AvatarSecActivity.class
            );

            startActivity(intent);
        });

        btnBenimIlanlarim.setOnClickListener(v -> {

            startActivity(new Intent(
                    this,
                    BenimIlanlarimActivity.class
            ));
        });

        // GUVENLI HESAP CIKISI

        btnCikisYap.setOnClickListener(
                v -> guvenliCikisYap(btnCikisYap)
        );
    }

    // =====================================
    // BILDIRIM KAYDINI TEMIZLE VE CIKIS YAP
    // =====================================

    private void guvenliCikisYap(Button buton) {

        if (cikisYapiliyor) {
            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {

            NotificationManagerCompat.from(this)
                    .cancelAll();

            giriseDon();
            return;
        }

        final String cikisUid = user.getUid();

        cikisYapiliyor = true;

        buton.setEnabled(false);
        buton.setText("Çıkış yapılıyor...");

        Context appContext = getApplicationContext();

        Handler handler =
                new Handler(Looper.getMainLooper());

        final boolean[] tamamlandi = {false};

        Runnable cikisiTamamla = () -> {

            if (tamamlandi[0]) {
                return;
            }

            tamamlandi[0] = true;

            FirebaseUser current = auth.getCurrentUser();

            // Bu sırada hesap değişmişse yeni hesabı kapatma.
            if (current != null
                    && !cikisUid.equals(current.getUid())) {

                cikisYapiliyor = false;

                if (!isFinishing() && !isDestroyed()) {
                    buton.setEnabled(true);
                    buton.setText("Çıkış Yap");
                }

                return;
            }

            auth.signOut();

            // Eski hesaba ait telefon bildirimlerini temizle.
            NotificationManagerCompat
                    .from(appContext)
                    .cancelAll();

            Intent intent = new Intent(
                    appContext,
                    GirisActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            appContext.startActivity(intent);

            if (!isDestroyed()) {
                finish();
            }
        };

        // İnternet yoksa kullanıcı çıkış ekranında kalmasın.
        handler.postDelayed(cikisiTamamla, 8000L);

        try {

            KampusBildirimApi.cihazKaydiniSil(
                    appContext,
                    basarili -> {

                        handler.removeCallbacks(cikisiTamamla);
                        cikisiTamamla.run();
                    }
            );

        } catch (Exception e) {

            handler.removeCallbacks(cikisiTamamla);
            cikisiTamamla.run();
        }
    }

    @Override
    protected void onStart() {

        super.onStart();

        profilEkraniAcik = true;

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            giriseDon();
            return;
        }

        tvEmail.setText(user.getEmail());

        fotografYukle(user.getUid());
        profilYukle(user.getUid());
        yorumlariDinle(user.getUid());
        rozetGuncelle(user);

        user.reload().addOnSuccessListener(unused -> {

            FirebaseUser current = auth.getCurrentUser();

            if (current != null &&
                    current.getUid().equals(user.getUid())) {

                tvEmail.setText(current.getEmail());

                rozetGuncelle(current);

                ozelEmailEsitle(
                        current.getUid(),
                        current.getEmail()
                );
            }
        });
    }

    @Override
    protected void onStop() {

        profilEkraniAcik = false;
        yorumSurumu++;
        profilSurumu++;

        if (yorumDinleyici != null) {
            yorumDinleyici.remove();
            yorumDinleyici = null;
        }

        if (profilDinleyici != null) {
            profilDinleyici.remove();
            profilDinleyici = null;
        }

        super.onStop();
    }

    private void giriseDon() {

        Intent intent = new Intent(
                this,
                GirisActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void ozelEmailEsitle(String uid, String email) {

        if (email == null || email.isEmpty()) {
            return;
        }

        db.collection("kullaniciOzel")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {

                    FirebaseUser current =
                            auth.getCurrentUser();

                    if (current == null ||
                            !current.getUid().equals(uid) ||
                            !email.equals(current.getEmail()) ||
                            !doc.exists()) {
                        return;
                    }

                    String eski = doc.getString("email");

                    if (!email.equals(eski)) {

                        db.collection("kullaniciOzel")
                                .document(uid)
                                .update("email", email);
                    }
                });
    }

    private int dp(int value) {

        return (int) (
                value *
                        getResources().getDisplayMetrics().density
                        + 0.5f
        );
    }

    private void kartStili(int id) {

        View card = findViewById(id);

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(20));

        card.setBackground(bg);
        card.setElevation(dp(2));
    }

    private GradientDrawable daire(int color) {

        GradientDrawable bg = new GradientDrawable();

        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(color);

        return bg;
    }

    private void mesaj(String text) {

        Toast.makeText(
                this, text, Toast.LENGTH_LONG
        ).show();
    }

    private boolean aktifKullanici(String uid) {

        FirebaseUser current = auth.getCurrentUser();

        return current != null &&
                uid.equals(current.getUid()) &&
                !isFinishing() &&
                !isDestroyed();
    }

    private String alan(DocumentSnapshot doc, String key) {

        String value = doc.getString(key);

        return value == null || value.trim().isEmpty()
                ? "Belirtilmedi"
                : value.trim();
    }

    // =====================================
    // PROFIL
    // =====================================

    private void profilYukle(String uid) {

        if (!profilEkraniAcik || !aktifKullanici(uid)) {
            return;
        }

        if (profilDinleyici != null) {
            profilDinleyici.remove();
        }

        final int surum = ++profilSurumu;

        profilDinleyici = db.collection("kullanicilar")
                .document(uid)
                .addSnapshotListener(
                        MetadataChanges.INCLUDE,
                        (doc, e) -> {

                            if (!profilEkraniAcik ||
                                    !aktifKullanici(uid) ||
                                    surum != profilSurumu) {
                                return;
                            }

                            if (e != null) {
                                mesaj("Profil yüklenemedi: "
                                        + e.getMessage());
                                return;
                            }

                            if (doc == null ||
                                    doc.getMetadata().isFromCache() ||
                                    doc.getMetadata().hasPendingWrites()) {
                                return;
                            }

                            if (!doc.exists()) {
                                mesaj("Profil kaydı bulunamadı.");
                                return;
                            }

                            tvAdSoyad.setText(alan(doc, "adSoyad"));
                            tvUniversite.setText(alan(doc, "universite"));
                            tvKampus.setText(alan(doc, "kampus"));
                            tvFakulte.setText(alan(doc, "fakulte"));
                            tvBolum.setText(alan(doc, "bolum"));

                            mevcutUniversiteId =
                                    doc.getString("universiteId");

                            basHarfler(alan(doc, "adSoyad"));

                            Object sayiObj =
                                    doc.get("degerlendirmeSayisi");

                            Object puanObj =
                                    doc.get("ortalamaPuan");

                            long count = sayiObj instanceof Number
                                    ? ((Number) sayiObj).longValue()
                                    : 0;

                            double average = puanObj instanceof Number
                                    ? ((Number) puanObj).doubleValue()
                                    : 0;

                            tvPuan.setText(
                                    count == 0
                                            ? "Henüz puan yok"
                                            : String.format(
                                            TR,
                                            "★ %.1f / 5",
                                            average
                                    )
                            );

                            tvDegerlendirmeSayisi.setText(
                                    count + " değerlendirme"
                                            + (yorumlarPaneli == null
                                            ? " • Yorumları gör ›" : "")
                            );
                        });
    }

    // =====================================
    // BANA YAPILAN YORUMLAR
    // =====================================

    private void yorumBolumuOlustur() {

        // XML'deki mevcut yorum kartını kullan.
        // İkinci bir yorum kartı oluşturma.

        View kok = findViewById(android.R.id.content);

        TextView baslik =
                yorumYazisiniBul(kok, "yorumlarım");

        if (baslik == null) {
            baslik = yorumYazisiniBul(kok, "yorumlarim");
        }

        if (baslik != null) {

            View alan = baslik;

            while (alan.getParent() instanceof ViewGroup) {

                ViewGroup ust =
                        (ViewGroup) alan.getParent();

                TextView bos = yorumYazisiniBul(
                        ust,
                        "henüz yorum yapılmamış"
                );

                if (bos != null) {

                    View icerik = bos;

                    while (icerik.getParent() instanceof ViewGroup) {

                        ViewGroup ebeveyn =
                                (ViewGroup) icerik.getParent();

                        if (ebeveyn instanceof LinearLayout
                                && ((LinearLayout) ebeveyn)
                                .getOrientation()
                                == LinearLayout.VERTICAL) {

                            LinearLayout liste =
                                    (LinearLayout) ebeveyn;

                            int sira =
                                    liste.indexOfChild(icerik);

                            if (sira >= 0) {

                                ViewGroup.LayoutParams eski =
                                        icerik.getLayoutParams();

                                LinearLayout.LayoutParams p =
                                        new LinearLayout.LayoutParams(
                                                -1, -2
                                        );

                                if (eski instanceof
                                        ViewGroup.MarginLayoutParams) {

                                    ViewGroup.MarginLayoutParams m =
                                            (ViewGroup.MarginLayoutParams) eski;

                                    p.setMargins(
                                            m.leftMargin,
                                            m.topMargin,
                                            m.rightMargin,
                                            m.bottomMargin
                                    );
                                }

                                yorumlarPaneli =
                                        new LinearLayout(this);

                                yorumlarPaneli.setOrientation(
                                        LinearLayout.VERTICAL
                                );

                                liste.removeViewAt(sira);

                                liste.addView(
                                        yorumlarPaneli,
                                        sira,
                                        p
                                );

                                yorumDurumu(
                                        "Yorumlar yükleniyor..."
                                );

                                return;
                            }
                        }

                        if (ebeveyn == ust ||
                                yorumMetniSayisi(ebeveyn) > 1) {
                            break;
                        }

                        icerik = ebeveyn;
                    }

                    bos.setText("Yorumları görüntüle ›");

                    bos.setOnClickListener(
                            v -> kendiYorumlarimiAc()
                    );

                    break;
                }

                alan = ust;
            }

            baslik.setOnClickListener(
                    v -> kendiYorumlarimiAc()
            );
        }

        tvDegerlendirmeSayisi.setOnClickListener(
                v -> kendiYorumlarimiAc()
        );

        tvDegerlendirmeSayisi.setText(
                "Yorumları gör ›"
        );
    }

    private TextView yorumYazisiniBul(
            View v,
            String aranan) {

        if (v == null) return null;

        if (v instanceof TextView) {

            String s = ((TextView) v).getText()
                    .toString()
                    .replaceAll("[^\\p{L}]+", " ")
                    .trim()
                    .toLowerCase(TR);

            if (aranan.equals(s)) {
                return (TextView) v;
            }
        }

        if (v instanceof ViewGroup) {

            ViewGroup g = (ViewGroup) v;

            for (int i = 0; i < g.getChildCount(); i++) {

                TextView sonuc = yorumYazisiniBul(
                        g.getChildAt(i),
                        aranan
                );

                if (sonuc != null) return sonuc;
            }
        }

        return null;
    }

    private int yorumMetniSayisi(View v) {

        if (v instanceof TextView) return 1;

        int sayi = 0;

        if (v instanceof ViewGroup) {

            ViewGroup g = (ViewGroup) v;

            for (int i = 0; i < g.getChildCount(); i++) {

                sayi += yorumMetniSayisi(
                        g.getChildAt(i)
                );
            }
        }

        return sayi;
    }

    private void kendiYorumlarimiAc() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) return;

        Intent i = new Intent(
                this,
                KullaniciProfilActivity.class
        );

        i.putExtra("kullaniciId", user.getUid());
        i.putExtra("hedefUid", user.getUid());

        startActivity(i);
    }

    private TextView yorumMetni(
            String metin,
            int boyut,
            int renk,
            boolean kalin) {

        TextView t = new TextView(this);

        t.setText(metin);
        t.setTextSize(boyut);
        t.setTextColor(renk);

        if (kalin) {
            t.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return t;
    }

    private void yorumDurumu(String metin) {

        if (yorumlarPaneli == null) return;

        yorumlarPaneli.removeAllViews();

        TextView t = yorumMetni(
                metin,
                14,
                0xFF6E7191,
                false
        );

        t.setPadding(0, dp(8), 0, dp(8));

        yorumlarPaneli.addView(t);
    }

    private void yorumlariDinle(String uid) {

        if (yorumlarPaneli == null) return;

        if (yorumDinleyici != null) {
            yorumDinleyici.remove();
        }

        yorumDurumu("Yorumlar yükleniyor...");

        final int nesil = ++yorumSurumu;

        yorumDinleyici = db.collection("kullanicilar")
                .document(uid)
                .collection("yorumlar")
                .orderBy(
                        "zaman",
                        Query.Direction.DESCENDING
                )
                .limit(50)
                .addSnapshotListener(
                        MetadataChanges.INCLUDE,
                        (docs, e) -> {

                            if (!profilEkraniAcik ||
                                    !aktifKullanici(uid) ||
                                    nesil != yorumSurumu) {
                                return;
                            }

                            if (e != null) {

                                yorumDurumu(
                                        "Yorumlar okunamadı: "
                                                + e.getMessage()
                                );

                                return;
                            }

                            if (docs == null) return;

                            if (docs.getMetadata().isFromCache()
                                    || docs.getMetadata()
                                    .hasPendingWrites()) {

                                yorumDurumu(
                                        "Sunucudan güncel yorumlar bekleniyor..."
                                );

                                return;
                            }

                            if (docs.isEmpty()) {

                                yorumDurumu(
                                        "Henüz sana yapılan değerlendirme yok."
                                );

                                return;
                            }

                            yorumlarPaneli.removeAllViews();

                            for (DocumentSnapshot doc :
                                    docs.getDocuments()) {

                                yorumKartiEkle(doc, uid, nesil);
                            }
                        });
    }

    private void yorumKartiEkle(
            DocumentSnapshot doc,
            String uid,
            int nesil) {

        LinearLayout kart = new LinearLayout(this);

        kart.setOrientation(LinearLayout.VERTICAL);

        kart.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );

        GradientDrawable bg =
                new GradientDrawable();

        bg.setColor(0xFFF6F2FF);
        bg.setCornerRadius(dp(12));

        kart.setBackground(bg);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);

        p.bottomMargin = dp(10);

        yorumlarPaneli.addView(kart, p);

        Object puan = doc.get("puan");

        int yildiz = puan instanceof Number
                ? Math.max(
                0,
                Math.min(
                        5,
                        ((Number) puan).intValue()
                )
        )
                : 0;

        StringBuilder s = new StringBuilder();

        for (int i = 1; i <= 5; i++) {

            s.append(i <= yildiz ? "★" : "☆");
        }

        TextView yildizlar = yorumMetni(
                s + "  " + yildiz + "/5",
                17,
                0xFF6F45E9,
                true
        );

        kart.addView(yildizlar);

        TextView yazar = yorumMetni(
                "Değerlendiren kullanıcı",
                13,
                0xFF1F2350,
                true
        );

        yazar.setPadding(0, dp(7), 0, dp(4));

        kart.addView(yazar);

        Object yorum = doc.get("yorum");

        String metin = yorum instanceof String
                ? ((String) yorum).trim()
                : "";

        kart.addView(
                yorumMetni(
                        metin.isEmpty()
                                ? "Yazılı yorum eklenmedi."
                                : metin,
                        14,
                        0xFF1F2350,
                        false
                )
        );

        Object zaman = doc.get("zaman");

        if (zaman instanceof Timestamp) {

            TextView tarih = yorumMetni(
                    new SimpleDateFormat(
                            "dd.MM.yyyy HH:mm",
                            TR
                    ).format(((Timestamp) zaman).toDate()),
                    12,
                    0xFF6E7191,
                    false
            );

            tarih.setPadding(0, dp(7), 0, 0);

            kart.addView(tarih);
        }

        Object veren = doc.get("verenUid");

        if (veren instanceof String
                && !((String) veren).trim().isEmpty()
                && !((String) veren).contains("/")) {

            db.collection("kullanicilar")

                    .document((String) veren)

                    .get()

                    .addOnSuccessListener(yazan -> {

                        if (!profilEkraniAcik ||
                                !aktifKullanici(uid) ||
                                nesil != yorumSurumu ||
                                kart.getParent() != yorumlarPaneli) {

                            return;
                        }

                        Object ad = yazan.get("adSoyad");

                        if (ad instanceof String
                                && !((String) ad).trim().isEmpty()) {

                            yazar.setText((String) ad);
                        }
                    });
        }
    }

    private void basHarfler(String name) {

        if (name == null ||
                name.isEmpty() ||
                name.equals("Belirtilmedi")) {

            tvAvatarHarf.setText("KB");
            return;
        }

        String[] names =
                name.trim().split("\\s+");

        String first = names[0]
                .substring(0, 1)
                .toUpperCase(TR);

        String last = names.length > 1
                ? names[names.length - 1]
                .substring(0, 1)
                .toUpperCase(TR)
                : "";

        tvAvatarHarf.setText(first + last);
    }

    // =====================================
    // E-POSTA DOGRULAMA ROZETI
    // =====================================

    private void rozetGuncelle(FirebaseUser user) {

        if (user == null) return;

        String uid = user.getUid();

        boolean verified = user.isEmailVerified();

        tvRozet.setTextSize(16);

        tvRozet.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        tvRozet.setGravity(Gravity.CENTER);

        tvRozet.setMinHeight(dp(54));

        tvRozet.setPadding(
                dp(18), dp(13), dp(18), dp(13)
        );

        GradientDrawable bg =
                new GradientDrawable();

        bg.setCornerRadius(dp(14));

        if (verified) {

            bg.setColor(Color.parseColor("#DCFCE7"));

            bg.setStroke(
                    dp(1),
                    Color.parseColor("#86EFAC")
            );

            tvRozet.setBackground(bg);

            tvRozet.setText(
                    "✓ Doğrulanmış Kullanıcı"
            );

            tvRozet.setTextColor(
                    Color.parseColor("#166534")
            );

            tvRozet.setOnClickListener(null);

            tvRozet.setClickable(false);

            return;
        }

        bg.setColor(Color.parseColor("#EFF6FF"));

        bg.setStroke(
                dp(1),
                Color.parseColor("#93C5FD")
        );

        tvRozet.setBackground(bg);

        tvRozet.setText(
                "✉ E-postanı Doğrula"
        );

        tvRozet.setTextColor(
                Color.parseColor("#1D4ED8")
        );

        tvRozet.setClickable(true);

        tvRozet.setOnClickListener(
                v -> emailDogrulamaPenceresi(uid)
        );
    }

    private void emailDogrulamaPenceresi(String uid) {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || !uid.equals(user.getUid())) {

            mesaj("Oturum bulunamadı.");
            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("E-posta Doğrulaması")

                .setMessage(
                        "Hesabının e-posta adresi:\n\n" +
                                user.getEmail() +
                                "\n\nDoğrulama bağlantısı gönderelim mi?"
                )

                .setPositiveButton(
                        "E-posta Gönder",
                        (dialog, which) ->
                                dogrulamaMailiGonder(uid)
                )

                .setNeutralButton(
                        "Doğrulamayı Kontrol Et",
                        (dialog, which) ->
                                dogrulamayiKontrolEt(uid)
                )

                .setNegativeButton("Vazgeç", null)

                .show();
    }

    private void dogrulamaMailiGonder(String uid) {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || !uid.equals(user.getUid())) {
            return;
        }

        auth.setLanguageCode("tr");

        user.sendEmailVerification()

                .addOnCompleteListener(task -> {

                    if (!aktifKullanici(uid)) return;

                    if (task.isSuccessful()) {

                        mesaj(
                                "Doğrulama e-postası gönderildi. " +
                                        "Gelen kutunu ve spam klasörünü " +
                                        "kontrol et."
                        );

                    } else {

                        mesaj(
                                "E-posta gönderilemedi. " +
                                        "Biraz sonra tekrar dene."
                        );
                    }
                });
    }

    private void dogrulamayiKontrolEt(String uid) {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || !uid.equals(user.getUid())) {
            return;
        }

        user.reload().addOnCompleteListener(task -> {

            if (!aktifKullanici(uid)) return;

            if (!task.isSuccessful()) {

                mesaj("Doğrulama kontrol edilemedi.");
                return;
            }

            FirebaseUser current = auth.getCurrentUser();

            if (current == null) return;

            rozetGuncelle(current);

            if (current.isEmailVerified()) {

                mesaj(
                        "E-postan doğrulandı! " +
                                "Doğrulanmış kullanıcı rozetin aktif."
                );

            } else {

                mesaj(
                        "Henüz doğrulanmadı. " +
                                "E-postandaki bağlantıyı aç."
                );
            }
        });
    }

    // =====================================
    // HESAP AYARLARI
    // =====================================

    private void ayarlariAc() {

        String[] options = {

                "Profil Bilgilerimi Düzenle",

                "E-posta Adresimi Değiştir",

                "Şifremi Değiştir",

                "Telefon Numarası Ekle / Güncelle",

                "Hesabımı Kalıcı Olarak Sil"
        };

        new AlertDialog.Builder(this)

                .setTitle("⚙ Hesap Ayarları")

                .setItems(options, (dialog, position) -> {

                    switch (position) {

                        case 0:

                            new ProfilDuzenleme().goster();

                            break;

                        case 1:

                            emailDegistir();

                            break;

                        case 2:

                            sifreDegistir();

                            break;

                        case 3:

                            telefonNumarasiEkle();

                            break;

                        case 4:

                            new AlertDialog.Builder(this)

                                    .setTitle("Hesabı Sil")

                                    .setMessage(
                                            "Hesabını kalıcı olarak " +
                                                    "silmek istediğine emin misin?\n\n" +
                                                    "Bu işlem geri alınamaz."
                                    )

                                    .setPositiveButton(
                                            "Devam Et",
                                            (d, w) ->
                                                    HesapSilmeDialog.goster(this)
                                    )

                                    .setNegativeButton(
                                            "Vazgeç", null
                                    )

                                    .show();

                            break;
                    }
                })

                .setNegativeButton("Kapat", null)

                .show();
    }

    private EditText metinKutusu(
            String hint,
            int inputType) {

        EditText input = new EditText(this);

        input.setHint(hint);
        input.setSingleLine(true);
        input.setInputType(inputType);

        return input;
    }

    private LinearLayout form() {

        LinearLayout root = new LinearLayout(this);

        root.setOrientation(LinearLayout.VERTICAL);

        root.setPadding(
                dp(20), dp(12), dp(20), dp(8)
        );

        return root;
    }

    // =====================================
    // TELEFON MASKESI
    // =====================================

    private String telefonRakamlariniAyikla(String raw) {

        String value = raw == null
                ? ""
                : raw.trim();

        if (value.startsWith("+90")) {

            value = value.substring(3);
        }

        String digits = value.replaceAll("\\D", "");

        if (digits.startsWith("90")
                && digits.length() > 10) {

            digits = digits.substring(2);
        }

        if (digits.startsWith("0")) {

            digits = digits.substring(1);
        }

        if (digits.length() > 10) {

            digits = digits.substring(0, 10);
        }

        return digits;
    }

    private String telefonuBicimlendir(String digits) {

        if (digits == null || digits.isEmpty()) {
            return "";
        }

        int n = digits.length();

        StringBuilder result =
                new StringBuilder("+90 (");

        result.append(
                digits.substring(0, Math.min(3, n))
        );

        if (n >= 3) {
            result.append(")");
        }

        if (n > 3) {

            result.append(" ");

            result.append(
                    digits, 3, Math.min(6, n)
            );
        }

        if (n > 6) {

            result.append("-");

            result.append(
                    digits, 6, Math.min(8, n)
            );
        }

        if (n > 8) {

            result.append("-");

            result.append(
                    digits, 8, Math.min(10, n)
            );
        }

        return result.toString();
    }

    private void telefonMaskesiEkle(EditText alan) {

        final boolean[] degisiyor = {false};

        alan.addTextChangedListener(new TextWatcher() {

            private String onceki = "";

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {

                onceki = s.toString();
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {

                if (degisiyor[0]) return;

                String yazilan = editable.toString();

                String digits =
                        telefonRakamlariniAyikla(yazilan);

                if (yazilan.length() < onceki.length() &&
                        digits.equals(
                                telefonRakamlariniAyikla(onceki)
                        ) &&
                        !digits.isEmpty()) {

                    digits = digits.substring(
                            0, digits.length() - 1
                    );
                }

                String formatted =
                        telefonuBicimlendir(digits);

                if (!formatted.equals(yazilan)) {

                    degisiyor[0] = true;

                    alan.setText(formatted);

                    alan.setSelection(formatted.length());

                    degisiyor[0] = false;
                }
            }
        });
    }

    // =====================================
    // TELEFON NUMARASI KAYDI
    // =====================================

    private void telefonNumarasiEkle() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {

            mesaj("Önce giriş yapmalısın.");
            return;
        }

        String uid = user.getUid();

        LinearLayout root = form();

        TextView aciklama = new TextView(this);

        aciklama.setText(
                "Türkiye cep telefonu numaranı gir."
        );

        aciklama.setTextSize(15);

        aciklama.setTextColor(
                Color.parseColor("#475569")
        );

        root.addView(aciklama);

        EditText telefonAlani = metinKutusu(
                "+90 (5XX) XXX-XX-XX",
                InputType.TYPE_CLASS_PHONE
        );

        telefonAlani.setTextSize(19);

        telefonAlani.setTextColor(
                Color.parseColor("#0F172A")
        );

        telefonAlani.setHintTextColor(
                Color.parseColor("#94A3B8")
        );

        telefonAlani.setPadding(
                dp(16), dp(14), dp(16), dp(14)
        );

        telefonAlani.setMinHeight(dp(60));

        telefonAlani.setGravity(
                Gravity.CENTER_VERTICAL
        );

        GradientDrawable alanArkaPlan =
                new GradientDrawable();

        alanArkaPlan.setColor(
                Color.parseColor("#F8FAFC")
        );

        alanArkaPlan.setCornerRadius(dp(12));

        alanArkaPlan.setStroke(
                dp(1),
                Color.parseColor("#CBD5E1")
        );

        telefonAlani.setBackground(alanArkaPlan);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.topMargin = dp(16);

        root.addView(telefonAlani, params);

        telefonMaskesiEkle(telefonAlani);

        TextView bilgi = new TextView(this);

        bilgi.setText(
                "Örnek: +90 (555) 123-45-67\n" +
                        "Numaran gizli saklanır. " +
                        "SMS doğrulaması henüz yapılmaz."
        );

        bilgi.setTextSize(12);

        bilgi.setTextColor(
                Color.parseColor("#64748B")
        );

        LinearLayout.LayoutParams bilgiParams =
                new LinearLayout.LayoutParams(-1, -2);

        bilgiParams.topMargin = dp(12);

        root.addView(bilgi, bilgiParams);

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle("Telefon Numarası")

                        .setView(root)

                        .setPositiveButton(
                                "Numarayı Kaydet", null
                        )

                        .setNegativeButton("İptal", null)

                        .create();

        dialog.setOnShowListener(ignored -> {

            Button kaydet = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            kaydet.setOnClickListener(v -> {

                String digits = telefonRakamlariniAyikla(
                        telefonAlani.getText().toString()
                );

                if (!digits.matches("5\\d{9}")) {

                    telefonAlani.setError(
                            "10 haneli geçerli bir " +
                                    "Türkiye cep telefonu numarası gir."
                    );

                    telefonAlani.requestFocus();

                    return;
                }

                String telefon = "+90" + digits;

                kaydet.setEnabled(false);

                db.collection("kullaniciOzel")

                        .document(uid)

                        .update("telefon", telefon)

                        .addOnSuccessListener(unused -> {

                            if (!aktifKullanici(uid)) return;

                            mesaj(
                                    "Telefon numaran kaydedildi. " +
                                            "Henüz doğrulanmadı."
                            );

                            dialog.dismiss();
                        })

                        .addOnFailureListener(e -> {

                            kaydet.setEnabled(true);

                            mesaj(
                                    "Telefon kaydedilemedi: " +
                                            e.getMessage()
                            );
                        });
            });
        });

        dialog.show();

        db.collection("kullaniciOzel")

                .document(uid)

                .get()

                .addOnSuccessListener(doc -> {

                    if (!aktifKullanici(uid) ||
                            !dialog.isShowing()) return;

                    String kayitli =
                            doc.getString("telefon");

                    if (kayitli != null &&
                            telefonAlani.length() == 0 &&
                            kayitli.startsWith("+90")) {

                        telefonAlani.setText(
                                telefonuBicimlendir(
                                        telefonRakamlariniAyikla(
                                                kayitli
                                        )
                                )
                        );
                    }
                })

                .addOnFailureListener(e -> {

                    if (dialog.isShowing()) {

                        mesaj(
                                "Kayıtlı telefon bilgisi okunamadı."
                        );
                    }
                });
    }

    // =====================================
    // E-POSTA DEGISTIRME
    // =====================================

    private void emailDegistir() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || user.getEmail() == null) {

            mesaj("Önce hesabına giriş yapmalısın.");
            return;
        }

        LinearLayout root = form();

        EditText yeniEmail = metinKutusu(
                "Yeni e-posta adresi",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        EditText sifre = metinKutusu(
                "Mevcut şifren",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        root.addView(yeniEmail);
        root.addView(sifre);

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle("E-posta Değiştir")

                        .setMessage(
                                "Yeni e-posta adresine onay bağlantısı " +
                                        "gönderilecek. Bağlantıyı açınca " +
                                        "hesabının e-postası değişecek."
                        )

                        .setView(root)

                        .setPositiveButton(
                                "Bağlantı Gönder", null
                        )

                        .setNegativeButton("İptal", null)

                        .create();

        dialog.setOnShowListener(ignored -> {

            Button save = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            save.setOnClickListener(v -> {

                String yeni = yeniEmail.getText()
                        .toString().trim();

                String mevcutSifre =
                        sifre.getText().toString();

                if (!Patterns.EMAIL_ADDRESS
                        .matcher(yeni).matches()) {

                    yeniEmail.setError(
                            "Geçerli e-posta adresi gir."
                    );

                    return;
                }

                if (yeni.equalsIgnoreCase(user.getEmail())) {

                    yeniEmail.setError(
                            "Yeni adres farklı olmalı."
                    );

                    return;
                }

                if (mevcutSifre.isEmpty()) {

                    sifre.setError(
                            "Mevcut şifren gerekli."
                    );

                    return;
                }

                save.setEnabled(false);

                AuthCredential credential =
                        EmailAuthProvider.getCredential(
                                user.getEmail(),
                                mevcutSifre
                        );

                user.reauthenticate(credential)

                        .addOnSuccessListener(unused ->

                                user.verifyBeforeUpdateEmail(yeni)

                                        .addOnSuccessListener(ok -> {

                                            mesaj(
                                                    "Onay bağlantısı yeni " +
                                                            "e-posta adresine gönderildi."
                                            );

                                            dialog.dismiss();
                                        })

                                        .addOnFailureListener(e -> {

                                            save.setEnabled(true);

                                            mesaj(
                                                    "E-posta değişikliği " +
                                                            "başlatılamadı: " +
                                                            e.getMessage()
                                            );
                                        })
                        )

                        .addOnFailureListener(e -> {

                            save.setEnabled(true);

                            mesaj(
                                    "Mevcut şifre doğrulanamadı: " +
                                            e.getMessage()
                            );
                        });
            });
        });

        dialog.show();
    }

    // =====================================
    // SIFRE DEGISTIRME
    // =====================================

    private void sifreDegistir() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || user.getEmail() == null) {

            mesaj("Önce hesabına giriş yapmalısın.");
            return;
        }

        LinearLayout root = form();

        int passwordType =
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD;

        EditText eski = metinKutusu(
                "Mevcut şifre",
                passwordType
        );

        EditText yeni = metinKutusu(
                "Yeni şifre",
                passwordType
        );

        EditText tekrar = metinKutusu(
                "Yeni şifre tekrar",
                passwordType
        );

        root.addView(eski);
        root.addView(yeni);
        root.addView(tekrar);

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle("Şifremi Değiştir")

                        .setView(root)

                        .setPositiveButton(
                                "Şifreyi Değiştir", null
                        )

                        .setNegativeButton("İptal", null)

                        .create();

        dialog.setOnShowListener(ignored -> {

            Button save = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            save.setOnClickListener(v -> {

                String eskiSifre =
                        eski.getText().toString();

                String yeniSifre =
                        yeni.getText().toString();

                String tekrarSifre =
                        tekrar.getText().toString();

                if (eskiSifre.isEmpty()) {

                    eski.setError(
                            "Mevcut şifre gerekli."
                    );

                    return;
                }

                if (yeniSifre.length() < 8) {

                    yeni.setError(
                            "En az 8 karakter kullan."
                    );

                    return;
                }

                if (yeniSifre.equals(eskiSifre)) {

                    yeni.setError(
                            "Yeni şifre eskisinden farklı olmalı."
                    );

                    return;
                }

                if (!yeniSifre.equals(tekrarSifre)) {

                    tekrar.setError(
                            "Yeni şifreler eşleşmiyor."
                    );

                    return;
                }

                save.setEnabled(false);

                AuthCredential credential =
                        EmailAuthProvider.getCredential(
                                user.getEmail(),
                                eskiSifre
                        );

                user.reauthenticate(credential)

                        .addOnSuccessListener(unused ->

                                user.updatePassword(yeniSifre)

                                        .addOnSuccessListener(ok -> {

                                            mesaj(
                                                    "Şifren başarıyla değiştirildi."
                                            );

                                            dialog.dismiss();
                                        })

                                        .addOnFailureListener(e -> {

                                            save.setEnabled(true);

                                            mesaj(
                                                    "Şifre değiştirilemedi: " +
                                                            e.getMessage()
                                            );
                                        })
                        )

                        .addOnFailureListener(e -> {

                            save.setEnabled(true);

                            mesaj(
                                    "Mevcut şifre doğrulanamadı: " +
                                            e.getMessage()
                            );
                        });
            });
        });

        dialog.show();
    }

    // =====================================
    // PROFIL BILGILERINI DUZENLEME
    // =====================================

    private class ProfilDuzenleme {

        private final String[] secim =
                new String[5];

        private final Button[] butonlar =
                new Button[5];

        private EditText adSoyadAlani;

        private final List<String> universiteler =
                new ArrayList<>();

        private final List<String> kampusler =
                new ArrayList<>();

        private final List<String> fakulteler =
                new ArrayList<>();

        private final List<String> bolumler =
                new ArrayList<>();

        private final List<String> tumFakulteler =
                new ArrayList<>();

        private final Map<String, List<String>> kampusFakulte =
                new HashMap<>();

        private final Map<String, List<String>> fakulteBolum =
                new HashMap<>();

        private String universiteId;

        private int istekNo = 0;

        private boolean yukleniyor = false;

        ProfilDuzenleme() {

            secim[0] = tvAdSoyad.getText().toString();
            secim[1] = tvUniversite.getText().toString();
            secim[2] = tvKampus.getText().toString();
            secim[3] = tvFakulte.getText().toString();
            secim[4] = tvBolum.getText().toString();

            universiteId = mevcutUniversiteId;

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            getAssets().open("universiteler.txt"),
                            StandardCharsets.UTF_8
                    )
            )) {

                String line;

                while ((line = reader.readLine()) != null) {

                    if (!line.trim().isEmpty()) {

                        universiteler.add(line.trim());
                    }
                }

                Collections.sort(
                        universiteler,
                        String.CASE_INSENSITIVE_ORDER
                );

            } catch (Exception e) {

                mesaj("Üniversite listesi okunamadı.");
            }
        }

        private Button secimButonu(
                LinearLayout root,
                String label,
                int index) {

            Button button =
                    new Button(ProfilActivity.this);

            button.setAllCaps(false);

            String value = secim[index];

            button.setText(
                    label + "\n" +
                            (value == null || value.isEmpty()
                                    ? "Seçiniz" : value)
            );

            root.addView(button);

            butonlar[index] = button;

            return button;
        }

        private void yaz(int index, String value) {

            secim[index] = value;

            String[] labels = {
                    "",
                    "Üniversite",
                    "Kampüs",
                    "Fakülte",
                    "Bölüm"
            };

            butonlar[index].setText(
                    labels[index] + "\n" +
                            (value == null || value.isEmpty()
                                    ? "Seçiniz" : value)
            );
        }

        void goster() {

            LinearLayout root = form();

            ScrollView scroll =
                    new ScrollView(ProfilActivity.this);

            scroll.addView(root);

            adSoyadAlani = metinKutusu(
                    "Ad Soyad",
                    InputType.TYPE_CLASS_TEXT |
                            InputType.TYPE_TEXT_FLAG_CAP_WORDS
            );

            if (!"Belirtilmedi".equals(secim[0])) {

                adSoyadAlani.setText(secim[0]);
            }

            root.addView(adSoyadAlani);

            // UNIVERSITE SECIMI

            secimButonu(root, "Üniversite", 1)

                    .setOnClickListener(v ->

                            listeAc(
                                    "Üniversite Seç",
                                    universiteler,
                                    (value, manual) -> {

                                        yaz(1, value);
                                        yaz(2, "");
                                        yaz(3, "");
                                        yaz(4, "");

                                        kampusler.clear();
                                        fakulteler.clear();
                                        bolumler.clear();
                                        tumFakulteler.clear();

                                        kampusFakulte.clear();
                                        fakulteBolum.clear();

                                        if (manual) {

                                            ++istekNo;

                                            yukleniyor = false;

                                            FirebaseUser user =
                                                    auth.getCurrentUser();

                                            universiteId =
                                                    user == null
                                                            ? ""
                                                            : "manuel-" +
                                                            user.getUid();

                                        } else {

                                            universiteId = "";

                                            okulYukle(value);
                                        }
                                    }
                            )
                    );

            // KAMPUS SECIMI

            secimButonu(root, "Kampüs", 2)

                    .setOnClickListener(v ->

                            listeAc(
                                    "Kampüs Seç",
                                    kampusler,
                                    (value, manual) -> {

                                        yaz(2, value);
                                        yaz(3, "");
                                        yaz(4, "");

                                        fakulteler.clear();
                                        bolumler.clear();

                                        List<String> ilgili =
                                                kampusFakulte.get(value);

                                        fakulteler.addAll(
                                                ilgili == null
                                                        ? tumFakulteler
                                                        : ilgili
                                        );
                                    }
                            )
                    );

            // FAKULTE SECIMI

            secimButonu(root, "Fakülte", 3)

                    .setOnClickListener(v ->

                            listeAc(
                                    "Fakülte Seç",
                                    fakulteler,
                                    (value, manual) -> {

                                        yaz(3, value);
                                        yaz(4, "");

                                        bolumler.clear();

                                        List<String> ilgili =
                                                fakulteBolum.get(value);

                                        if (ilgili != null) {

                                            bolumler.addAll(ilgili);
                                        }
                                    }
                            )
                    );

            // BOLUM SECIMI

            secimButonu(root, "Bölüm", 4)

                    .setOnClickListener(v ->

                            listeAc(
                                    "Bölüm Seç",
                                    bolumler,
                                    (value, manual) ->
                                            yaz(4, value)
                            )
                    );

            AlertDialog dialog =
                    new AlertDialog.Builder(ProfilActivity.this)

                            .setTitle(
                                    "Profil Bilgilerini Düzenle"
                            )

                            .setView(scroll)

                            .setPositiveButton(
                                    "Kaydet", null
                            )

                            .setNegativeButton(
                                    "İptal", null
                            )

                            .create();

            dialog.setOnShowListener(ignored -> {

                Button kaydet = dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                );

                kaydet.setOnClickListener(v ->

                        kaydet(dialog, kaydet)
                );
            });

            dialog.show();

            if (secim[1] != null &&
                    !secim[1].isEmpty() &&
                    !"Belirtilmedi".equals(secim[1]) &&
                    universiteId != null &&
                    !universiteId.startsWith("manuel-")) {

                okulYukle(secim[1]);
            }
        }

        // OKUL KATALOG SISTEMI

        private void okulYukle(String okul) {

            final int buIstek = ++istekNo;

            yukleniyor = true;

            db.collection("okulKatalog")

                    .whereEqualTo("ad", okul)

                    .limit(1)

                    .get()

                    .addOnSuccessListener(result -> {

                        if (buIstek != istekNo) return;

                        yukleniyor = false;

                        if (result.isEmpty()) {

                            mesaj("Okul katalogda bulunamadı.");
                            return;
                        }

                        DocumentSnapshot doc =
                                result.getDocuments().get(0);

                        universiteId = doc.getId();

                        kampusler.clear();

                        kampusler.addAll(
                                metinListesi(doc.get("kampusler"))
                        );

                        tumFakulteler.clear();

                        tumFakulteler.addAll(
                                metinListesi(doc.get("fakulteler"))
                        );

                        kampusFakulte.clear();

                        fakulteBolum.clear();

                        haritaOku(
                                doc.get("kampusFakulteleri"),
                                kampusFakulte
                        );

                        haritaOku(
                                doc.get("bolumler"),
                                fakulteBolum
                        );

                        fakulteler.clear();

                        List<String> ilgili =
                                kampusFakulte.get(secim[2]);

                        fakulteler.addAll(
                                ilgili == null
                                        ? tumFakulteler
                                        : ilgili
                        );

                        bolumler.clear();

                        List<String> dep =
                                fakulteBolum.get(secim[3]);

                        if (dep != null) {

                            bolumler.addAll(dep);
                        }
                    })

                    .addOnFailureListener(e -> {

                        if (buIstek == istekNo) {

                            yukleniyor = false;

                            mesaj(
                                    "Katalog yüklenemedi: " +
                                            e.getMessage()
                            );
                        }
                    });
        }

        private List<String> metinListesi(Object raw) {

            LinkedHashSet<String> values =
                    new LinkedHashSet<>();

            if (raw instanceof List<?>) {

                for (Object item : (List<?>) raw) {

                    if (item instanceof String) {

                        values.add((String) item);
                    }
                }
            }

            return new ArrayList<>(values);
        }

        private void haritaOku(
                Object raw,
                Map<String, List<String>> target) {

            if (!(raw instanceof Map<?, ?>)) return;

            for (Map.Entry<?, ?> entry :
                    ((Map<?, ?>) raw).entrySet()) {

                if (entry.getKey() instanceof String) {

                    target.put(
                            (String) entry.getKey(),
                            metinListesi(entry.getValue())
                    );
                }
            }
        }

        // PROFIL BILGILERINI FIREBASE'E KAYDET

        private void kaydet(
                AlertDialog dialog,
                Button button) {

            FirebaseUser user = auth.getCurrentUser();

            if (user == null) {

                mesaj("Oturum bulunamadı.");
                return;
            }

            if (yukleniyor) {

                mesaj("Üniversite verisi yükleniyor.");
                return;
            }

            String isim = adSoyadAlani.getText()
                    .toString().trim();

            if (isim.length() < 3 || isim.length() > 80) {

                adSoyadAlani.setError(
                        "Ad soyad 3-80 karakter olmalı."
                );

                return;
            }

            for (int i = 1; i <= 4; i++) {

                String value = secim[i];

                if (value == null ||
                        value.trim().length() < 2 ||
                        value.length() > 120 ||
                        "Belirtilmedi".equals(value)) {

                    mesaj(
                            "Üniversite, kampüs, fakülte " +
                                    "ve bölüm alanlarını doldur."
                    );

                    return;
                }
            }

            if (universiteId == null ||
                    universiteId.trim().isEmpty()) {

                mesaj("Üniversite seçimini yeniden yap.");
                return;
            }

            Map<String, Object> update =
                    new HashMap<>();

            update.put("adSoyad", isim);
            update.put("universite", secim[1]);
            update.put("universiteId", universiteId);
            update.put("kampus", secim[2]);
            update.put("fakulte", secim[3]);
            update.put("bolum", secim[4]);

            button.setEnabled(false);

            db.collection("kullanicilar")

                    .document(user.getUid())

                    .update(update)

                    .addOnSuccessListener(ok -> {

                        mesaj(
                                "Profil bilgileri güncellendi."
                        );

                        dialog.dismiss();

                        profilYukle(user.getUid());
                    })

                    .addOnFailureListener(e -> {

                        button.setEnabled(true);

                        mesaj(
                                "Profil kaydedilemedi: " +
                                        e.getMessage()
                        );
                    });
        }
    }

    // =====================================
    // ARAMALI SECIM PENCERESI
    // =====================================

    private void listeAc(
            String title,
            List<String> kaynak,
            BiConsumer<String, Boolean> onPick) {

        LinearLayout layout = form();

        EditText search = metinKutusu(
                "Listede ara...",
                InputType.TYPE_CLASS_TEXT
        );

        ListView listView = new ListView(this);

        layout.addView(search);

        layout.addView(
                listView,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(300)
                )
        );

        List<String> all =
                new ArrayList<>(kaynak);

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_list_item_1,
                        new ArrayList<>()
                );

        listView.setAdapter(adapter);

        Runnable refresh = () -> {

            String searchText = search.getText()
                    .toString()
                    .toLowerCase(TR);

            adapter.clear();

            for (String item : all) {

                if (item.toLowerCase(TR)
                        .contains(searchText)) {

                    adapter.add(item);
                }
            }

            adapter.add(ELLE_YAZ);

            adapter.notifyDataSetChanged();
        };

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle(title)

                        .setView(layout)

                        .setNegativeButton("Kapat", null)

                        .create();

        listView.setOnItemClickListener(

                (parent, view, position, id) -> {

                    String value =
                            adapter.getItem(position);

                    dialog.dismiss();

                    if (ELLE_YAZ.equals(value)) {

                        elleYazPenceresi(
                                title,
                                onPick
                        );

                    } else if (value != null) {

                        onPick.accept(value, false);
                    }
                }
        );

        search.addTextChangedListener(

                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        refresh.run();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        refresh.run();

        dialog.show();
    }

    private void elleYazPenceresi(
            String title,
            BiConsumer<String, Boolean> onPick) {

        EditText input = metinKutusu(
                "Listede olmayan adı yaz",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS
        );

        LinearLayout layout = form();

        layout.addView(input);

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle(
                                title + " — Kendim Yazacağım"
                        )

                        .setView(layout)

                        .setPositiveButton("Kullan", null)

                        .setNegativeButton("İptal", null)

                        .create();

        dialog.setOnShowListener(ignored ->

                dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                ).setOnClickListener(v -> {

                    String value = input.getText()
                            .toString().trim();

                    if (value.length() < 2 ||
                            value.length() > 120) {

                        input.setError(
                                "2-120 karakter arasında olmalı."
                        );

                        return;
                    }

                    onPick.accept(value, true);

                    dialog.dismiss();
                })
        );

        dialog.show();
    }

    // =====================================
    // PROFIL FOTOGRAFI
    // =====================================

    private void fotografSec() {

        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT
        );

        intent.addCategory(
                Intent.CATEGORY_OPENABLE
        );

        intent.setType("image/*");

        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
        );

        try {

            startActivityForResult(
                    intent,
                    FOTO_SEC_KODU
            );

        } catch (ActivityNotFoundException e) {

            mesaj("Fotoğraf seçici açılamadı.");
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode != FOTO_SEC_KODU ||
                resultCode != Activity.RESULT_OK ||
                data == null ||
                data.getData() == null) {

            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) return;

        Uri uri = data.getData();

        try {

            getContentResolver()

                    .takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );

        } catch (SecurityException e) {

            mesaj("Fotoğraf erişim izni alınamadı.");

            return;
        }

        fotoTercihleri.edit()

                .putString(
                        "foto_" + user.getUid(),
                        uri.toString()
                )

                .apply();

        fotografGoster(uri);

        mesaj("Fotoğraf bu cihazda kaydedildi.");
    }

    private void fotografYukle(String uid) {

        String saved = fotoTercihleri.getString(
                "foto_" + uid,
                ""
        );

        if (saved == null || saved.isEmpty()) {

            ivProfilFoto.setVisibility(View.GONE);

            tvAvatarHarf.setVisibility(View.VISIBLE);

            return;
        }

        fotografGoster(Uri.parse(saved));
    }

    private void fotografGoster(Uri uri) {

        try {

            ivProfilFoto.setVisibility(View.VISIBLE);

            ivProfilFoto.setImageURI(null);

            ivProfilFoto.setImageURI(uri);

            tvAvatarHarf.setVisibility(View.GONE);

            if (ivProfilFoto.getDrawable() == null) {

                ivProfilFoto.setVisibility(View.GONE);

                tvAvatarHarf.setVisibility(View.VISIBLE);
            }

        } catch (Exception e) {

            ivProfilFoto.setVisibility(View.GONE);

            tvAvatarHarf.setVisibility(View.VISIBLE);
        }
    }
}
