package com.example.kampusbul;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SohbetlerActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;
    private static final int KIRMIZI = 0xFFB42336;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private SharedPreferences okunanlar;

    private LinearLayout sohbetListesi;
    private ListenerRegistration sohbetDinleyici;

    private final List<ListenerRegistration> mesajDinleyicileri =
            new ArrayList<>();

    private String aktifUid = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        okunanlar = getSharedPreferences(
                "KampusBulOkunanMesajlar",
                Context.MODE_PRIVATE
        );

        ekranOlustur();
    }

    private int dp(int n) {
        return (int) (
                n * getResources()
                        .getDisplayMetrics()
                        .density
                        + 0.5f
        );
    }

    private GradientDrawable arkaPlan(
            int dolgu,
            int kenar
    ) {
        GradientDrawable d = new GradientDrawable();

        d.setColor(dolgu);
        d.setCornerRadius(dp(18));
        d.setStroke(dp(1), kenar);

        return d;
    }

    private TextView yazi(
            String metin,
            int boyut,
            int renk,
            boolean kalin
    ) {
        TextView tv = new TextView(this);

        tv.setText(metin);
        tv.setTextSize(boyut);
        tv.setTextColor(renk);

        if (kalin) {
            tv.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return tv;
    }

    private String alan(
            DocumentSnapshot doc,
            String key
    ) {
        if (doc == null || !doc.exists()) {
            return "";
        }

        String value = doc.getString(key);

        return value == null ? "" : value.trim();
    }

    private void ekranOlustur() {

        ScrollView scroll = new ScrollView(this);

        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFFF8F7FC);

        LinearLayout ana = new LinearLayout(this);

        ana.setOrientation(LinearLayout.VERTICAL);
        ana.setPadding(
                dp(18),
                dp(25),
                dp(18),
                dp(25)
        );

        scroll.addView(ana);

        setContentView(scroll);

        TextView baslik = yazi(
                "💬 Mesajlarım",
                26,
                KOYU,
                true
        );

        ana.addView(baslik);

        TextView aciklama = yazi(
                "Her ilan için ayrı sohbet. "
                        + "İlgili eşyaya dokunarak konuşmayı aç.",
                13,
                GRI,
                false
        );

        LinearLayout.LayoutParams ap =
                new LinearLayout.LayoutParams(-1, -2);

        ap.topMargin = dp(8);
        ap.bottomMargin = dp(22);

        ana.addView(aciklama, ap);

        sohbetListesi = new LinearLayout(this);

        sohbetListesi.setOrientation(
                LinearLayout.VERTICAL
        );

        ana.addView(sohbetListesi);

        durumGoster("Sohbetler yükleniyor...");
    }

    private void durumGoster(String metin) {

        sohbetListesi.removeAllViews();

        TextView durum = yazi(
                metin,
                15,
                GRI,
                false
        );

        durum.setGravity(Gravity.CENTER);

        durum.setPadding(
                dp(14),
                dp(38),
                dp(14),
                dp(38)
        );

        durum.setBackground(
                arkaPlan(
                        Color.WHITE,
                        0xFFE8E1F5
                )
        );

        sohbetListesi.addView(durum);
    }

    @Override
    protected void onStart() {
        super.onStart();

        sohbetleriDinle();
    }

    private void dinleyicileriTemizle() {

        if (sohbetDinleyici != null) {
            sohbetDinleyici.remove();
            sohbetDinleyici = null;
        }

        for (ListenerRegistration dinleyici
                : mesajDinleyicileri) {

            if (dinleyici != null) {
                dinleyici.remove();
            }
        }

        mesajDinleyicileri.clear();
    }

    private void sohbetleriDinle() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            durumGoster(
                    "Mesajları görmek için giriş yapmalısın."
            );
            return;
        }

        aktifUid = user.getUid();

        dinleyicileriTemizle();

        sohbetDinleyici = db.collection("sohbetler")
                .whereArrayContains(
                        "katilimcilar",
                        aktifUid
                )
                .addSnapshotListener((sonuc, hata) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (hata != null) {
                        durumGoster(
                                "Sohbetler yüklenemedi:\n"
                                        + hata.getMessage()
                        );
                        return;
                    }

                    if (sonuc == null || sonuc.isEmpty()) {
                        durumGoster(
                                "Henüz sohbetin yok.\n\n"
                                        + "Bir ilana mesaj gönderdiğinde "
                                        + "konuşman burada görünecek."
                        );
                        return;
                    }

                    // Liste her degistiginde eski
                    // mesaj dinleyicilerini temizle.

                    for (ListenerRegistration dinleyici
                            : mesajDinleyicileri) {

                        dinleyici.remove();
                    }

                    mesajDinleyicileri.clear();
                    sohbetListesi.removeAllViews();

                    int gecerliSohbet = 0;

                    for (DocumentSnapshot doc
                            : sonuc.getDocuments()) {

                        if (sohbetKartiEkle(
                                doc,
                                aktifUid
                        )) {
                            gecerliSohbet++;
                        }
                    }

                    if (gecerliSohbet == 0) {
                        durumGoster(
                                "Gösterilecek sohbet bulunamadı."
                        );
                    }
                });
    }

    private boolean sohbetKartiEkle(
            DocumentSnapshot sohbet,
            String benimUid
    ) {

        Object raw = sohbet.get("katilimcilar");

        if (!(raw instanceof List<?>)) {
            return false;
        }

        List<?> katilimcilar = (List<?>) raw;

        if (katilimcilar.size() != 2
                || !katilimcilar.contains(benimUid)) {

            return false;
        }

        String digerUid = "";

        for (Object uid : katilimcilar) {

            if (uid instanceof String
                    && !benimUid.equals(uid)) {

                digerUid = (String) uid;
                break;
            }
        }

        if (digerUid.isEmpty()) {
            return false;
        }

        final String sohbetId = sohbet.getId();
        final String hedefUid = digerUid;

        // Her sohbet kendi belge ID'siyle acilir.
        // Karsidaki kisi ayni olsa da farkli ilan,
        // farkli bir sohbet kartidir.

        LinearLayout kart = new LinearLayout(this);

        kart.setOrientation(LinearLayout.VERTICAL);

        kart.setPadding(
                dp(15),
                dp(15),
                dp(15),
                dp(15)
        );

        kart.setBackground(
                arkaPlan(
                        Color.WHITE,
                        0xFFE8E1F5
                )
        );

        kart.setElevation(dp(2));

        LinearLayout.LayoutParams kartParams =
                new LinearLayout.LayoutParams(-1, -2);

        kartParams.bottomMargin = dp(12);

        sohbetListesi.addView(kart, kartParams);

        // UST SATIR: AVATAR + AD + PUAN

        LinearLayout ustSatir =
                new LinearLayout(this);

        ustSatir.setOrientation(
                LinearLayout.HORIZONTAL
        );

        ustSatir.setGravity(
                Gravity.CENTER_VERTICAL
        );

        kart.addView(ustSatir);

        KampusProfilGorseli avatar =
                new KampusProfilGorseli(this);

        ustSatir.addView(
                avatar,
                new LinearLayout.LayoutParams(
                        dp(52),
                        dp(52)
                )
        );

        LinearLayout kisiBilgileri =
                new LinearLayout(this);

        kisiBilgileri.setOrientation(
                LinearLayout.VERTICAL
        );

        LinearLayout.LayoutParams kisiParams =
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1
                );

        kisiParams.leftMargin = dp(12);

        ustSatir.addView(
                kisiBilgileri,
                kisiParams
        );

        TextView tvKisiAdi = yazi(
                "Kullanıcı yükleniyor...",
                16,
                KOYU,
                true
        );

        kisiBilgileri.addView(tvKisiAdi);

        TextView tvPuan = yazi(
                "⭐ Henüz puan yok",
                12,
                GRI,
                false
        );

        tvPuan.setPadding(0, dp(4), 0, 0);

        kisiBilgileri.addView(tvPuan);

        // ILAN BASLIGI

        String esyaAdi = alan(
                sohbet,
                "esyaAdi"
        );

        if (esyaAdi.isEmpty()) {
            esyaAdi = "Eşya ilanı";
        }

        TextView tvEsya = yazi(
                "📦 " + esyaAdi,
                17,
                MOR,
                true
        );

        tvEsya.setPadding(
                0,
                dp(14),
                0,
                dp(5)
        );

        kart.addView(tvEsya);

        TextView tvAciklama = yazi(
                "Bu ilana ait konuşma",
                12,
                GRI,
                false
        );

        kart.addView(tvAciklama);

        TextView tvSonMesaj = yazi(
                "Mesajlar yükleniyor...",
                13,
                GRI,
                false
        );

        tvSonMesaj.setMaxLines(2);

        tvSonMesaj.setPadding(
                0,
                dp(10),
                0,
                dp(3)
        );

        kart.addView(tvSonMesaj);

        TextView tvYeniMesaj = yazi(
                "● YENİ MESAJ",
                12,
                KIRMIZI,
                true
        );

        tvYeniMesaj.setPadding(
                dp(2),
                dp(8),
                dp(2),
                dp(4)
        );

        tvYeniMesaj.setVisibility(View.GONE);

        kart.addView(tvYeniMesaj);

        final String[] sonMesajId = {""};

        // ILAN BASLIGINI ESKI VE YENI
        // SOHBET TIPLERINDE DOGRU GOSTER.

        if ("Eşya ilanı".equals(esyaAdi)) {

            String ilanId = alan(
                    sohbet,
                    "ilanId"
            );

            if (ilanId.isEmpty()) {
                ilanId = alan(
                        sohbet,
                        "bulunanIlanId"
                );
            }

            if (ilanId.isEmpty()) {
                ilanId = alan(
                        sohbet,
                        "kayipIlanId"
                );
            }

            if (!ilanId.isEmpty()) {

                db.collection("ilanlar")
                        .document(ilanId)
                        .get()
                        .addOnSuccessListener(ilan -> {

                            if (isFinishing()
                                    || isDestroyed()) {
                                return;
                            }

                            String ad = alan(
                                    ilan,
                                    "esyaAdi"
                            );

                            if (!ad.isEmpty()) {
                                tvEsya.setText(
                                        "📦 " + ad
                                );
                            }
                        });
            }
        }

        // KARSIDAKI KULLANICININ PROFILI

        db.collection("kullanicilar")
                .document(hedefUid)
                .get()
                .addOnSuccessListener(profil -> {

                    if (isFinishing()
                            || isDestroyed()) {
                        return;
                    }

                    if (!profil.exists()) {
                        tvKisiAdi.setText("Kullanıcı");
                        return;
                    }

                    String ad = alan(
                            profil,
                            "adSoyad"
                    );

                    tvKisiAdi.setText(
                            ad.isEmpty()
                                    ? "Kullanıcı"
                                    : ad
                    );

                    avatar.kullaniciyiGoster(profil);

                    Object sayi =
                            profil.get("degerlendirmeSayisi");

                    Object ort =
                            profil.get("ortalamaPuan");

                    long adet =
                            sayi instanceof Number
                                    ? ((Number) sayi).longValue()
                                    : 0;

                    double puan =
                            ort instanceof Number
                                    ? ((Number) ort).doubleValue()
                                    : 0;

                    tvPuan.setText(
                            adet > 0
                                    ? String.format(
                                    new Locale("tr", "TR"),
                                    "⭐ %.1f / 5",
                                    puan
                            )
                                    : "⭐ Henüz değerlendirme yok"
                    );
                });

        // SADECE BU SOHBETIN EN SON MESAJI

        ListenerRegistration sonMesajDinleyici =
                db.collection("sohbetler")
                        .document(sohbetId)
                        .collection("mesajlar")
                        .orderBy(
                                "olusturmaZamani",
                                Query.Direction.DESCENDING
                        )
                        .limit(1)
                        .addSnapshotListener((sonuc, hata) -> {

                            if (isFinishing()
                                    || isDestroyed()) {
                                return;
                            }

                            if (hata != null) {
                                tvSonMesaj.setText(
                                        "Mesaj önizlemesi yüklenemedi."
                                );
                                return;
                            }

                            if (sonuc == null
                                    || sonuc.isEmpty()) {

                                tvSonMesaj.setText(
                                        "Henüz mesaj gönderilmedi."
                                );

                                tvYeniMesaj.setVisibility(
                                        View.GONE
                                );

                                return;
                            }

                            DocumentSnapshot mesaj =
                                    sonuc.getDocuments().get(0);

                            sonMesajId[0] = mesaj.getId();

                            String metin = alan(
                                    mesaj,
                                    "metin"
                            );

                            boolean benimMesajim =
                                    benimUid.equals(
                                            alan(
                                                    mesaj,
                                                    "gonderenId"
                                            )
                                    );

                            tvSonMesaj.setText(
                                    (benimMesajim
                                            ? "Sen: "
                                            : "Karşı taraf: ")
                                            + metin
                            );

                            String kayitAnahtari =
                                    "okundu_"
                                            + benimUid
                                            + "_"
                                            + sohbetId;

                            String okunanId =
                                    okunanlar.getString(
                                            kayitAnahtari,
                                            ""
                                    );

                            boolean yeniMesaj =
                                    !benimMesajim
                                            && !mesaj.getId()
                                            .equals(okunanId);

                            tvYeniMesaj.setVisibility(
                                    yeniMesaj
                                            ? View.VISIBLE
                                            : View.GONE
                            );
                        });

        mesajDinleyicileri.add(
                sonMesajDinleyici
        );

        // ISME VEYA AVATARA BASINCA PROFIL

        tvKisiAdi.setOnClickListener(v ->
                profiliAc(hedefUid)
        );

        avatar.setOnClickListener(v ->
                profiliAc(hedefUid)
        );

        // KARTIN GERI KALANINA BASINCA
        // TAM OLARAK BU ILANIN SOHBETI

        kart.setOnClickListener(v -> {

            if (!sonMesajId[0].isEmpty()) {

                okunanlar.edit()
                        .putString(
                                "okundu_"
                                        + benimUid
                                        + "_"
                                        + sohbetId,
                                sonMesajId[0]
                        )
                        .apply();
            }

            tvYeniMesaj.setVisibility(View.GONE);

            sohbetAc(
                    sohbetId,
                    hedefUid,
                    tvEsya.getText().toString()
            );
        });

        return true;
    }

    private void profiliAc(String uid) {

        Intent intent = new Intent(
                this,
                KullaniciProfilActivity.class
        );

        intent.putExtra("kullaniciId", uid);

        startActivity(intent);
    }

    private void sohbetAc(
            String sohbetId,
            String digerUid,
            String esyaAdi
    ) {

        Intent intent = new Intent(
                this,
                SohbetActivity.class
        );

        intent.putExtra(
                "sohbetId",
                sohbetId
        );

        intent.putExtra(
                "digerUid",
                digerUid
        );

        intent.putExtra(
                "esyaAdi",
                esyaAdi.replaceFirst("^📦\\s*", "")
        );

        try {

            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Sohbet açılamadı: "
                            + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onStop() {
        dinleyicileriTemizle();
        super.onStop();
    }
}