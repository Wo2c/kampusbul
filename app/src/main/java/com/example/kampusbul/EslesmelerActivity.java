package com.example.kampusbul;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.util.List;

public class EslesmelerActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;
    private static final int YESIL = 0xFF16803C;

    private LinearLayout eslesmeContainer;
    private ListenerRegistration ilanDinleyici;

    private int dinleyiciSurumu = 0;

    private static class Eslesme {

        final DocumentSnapshot kayip;
        final DocumentSnapshot bulunan;
        final int puan;

        Eslesme(
                DocumentSnapshot kayip,
                DocumentSnapshot bulunan,
                int puan) {

            this.kayip = kayip;
            this.bulunan = bulunan;
            this.puan = puan;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_eslesmeler);

        eslesmeContainer =
                findViewById(R.id.eslesmeContainer);
    }

    @Override
    protected void onStart() {

        super.onStart();

        ilanlariGetir();
    }

    @Override
    protected void onStop() {

        dinleyiciyiKapat();

        super.onStop();
    }

    private void dinleyiciyiKapat() {

        dinleyiciSurumu++;

        if (ilanDinleyici != null) {

            ilanDinleyici.remove();
            ilanDinleyici = null;
        }
    }

    // FIREBASE ILANLARINI CANLI DINLE

    private void ilanlariGetir() {

        dinleyiciyiKapat();

        eslesmeContainer.removeAllViews();

        FirebaseUser kullanici =
                FirebaseAuth.getInstance().getCurrentUser();

        if (kullanici == null) {

            mesajEkle(
                    "Eşleşmeleri görmek için giriş yapmalısın.");

            return;
        }

        String uid = kullanici.getUid();

        final int surum = dinleyiciSurumu;

        mesajEkle("Akıllı eşleşmeler aranıyor...");

        ilanDinleyici =
                FirebaseFirestore.getInstance()
                        .collection("ilanlar")
                        .addSnapshotListener(
                                MetadataChanges.INCLUDE,
                                (sonuc, hata) -> {

                                    if (surum != dinleyiciSurumu
                                            || isFinishing()
                                            || isDestroyed()) {

                                        return;
                                    }

                                    eslesmeContainer.removeAllViews();

                                    FirebaseUser aktif =
                                            FirebaseAuth.getInstance().getCurrentUser();

                                    if (aktif == null
                                            || !uid.equals(aktif.getUid())) {

                                        mesajEkle("Kullanıcı oturumu değişti.");

                                        return;
                                    }

                                    if (hata != null) {

                                        mesajEkle(
                                                "İlanlar okunamadı: "
                                                        + hata.getMessage());

                                        return;
                                    }

                                    if (sonuc == null) {

                                        mesajEkle("İlanlar alınamadı.");

                                        return;
                                    }

                                    if (sonuc.getMetadata().isFromCache()
                                            || sonuc.getMetadata().hasPendingWrites()) {

                                        mesajEkle(
                                                "Sunucudan güncel ilanlar bekleniyor...");

                                        return;
                                    }

                                    eslesmeleriHesapla(
                                            sonuc.getDocuments(),
                                            uid
                                    );
                                });
    }

    // AKILLI ESLESME ALGORITMASI

    private void eslesmeleriHesapla(
            List<DocumentSnapshot> belgeler,
            String uid) {

        List<DocumentSnapshot> kayiplar =
                new ArrayList<>();

        List<DocumentSnapshot> bulunanlar =
                new ArrayList<>();

        for (DocumentSnapshot belge : belgeler) {

            if (!IlanDetayActivity.aktifMi(belge)) {
                continue;
            }

            String tur = EslesmeMotoru.temizle(
                    alan(belge, "tur"));

            if ("kayip".equals(tur)
                    || "kaybettim".equals(tur)
                    || "kayip ilan".equals(tur)
                    || "kayip ilani".equals(tur)
                    || "kayip esya".equals(tur)) {

                kayiplar.add(belge);

            } else if ("bulunan".equals(tur)
                    || "buldum".equals(tur)
                    || "bulunan esya".equals(tur)
                    || "bulunan ilan".equals(tur)
                    || "bulunan ilani".equals(tur)) {

                bulunanlar.add(belge);
            }
        }

        List<Eslesme> eslesmeler = new ArrayList<>();

        for (DocumentSnapshot kayip : kayiplar) {

            for (DocumentSnapshot bulunan : bulunanlar) {

                if (!EslesmeMotoru.ilgiliKullanicilar(
                        uid,
                        alan(kayip, "kullaniciId"),
                        alan(bulunan, "kullaniciId"))) {

                    continue;
                }

                int puan = EslesmeMotoru.puan(

                        alan(kayip, "esyaAdi"),
                        alan(kayip, "kategori"),
                        alan(kayip, "renk"),
                        alan(kayip, "konum"),
                        alan(kayip, "tarih"),
                        alan(kayip, "aciklama"),

                        alan(bulunan, "esyaAdi"),
                        alan(bulunan, "kategori"),
                        alan(bulunan, "renk"),
                        alan(bulunan, "konum"),
                        alan(bulunan, "tarih"),
                        alan(bulunan, "aciklama"),

                        alan(kayip, "universite"),
                        alan(kayip, "universiteId"),
                        alan(kayip, "kampus"),

                        alan(bulunan, "universite"),
                        alan(bulunan, "universiteId"),
                        alan(bulunan, "kampus")
                );

                if (puan >= EslesmeMotoru.MIN_PUAN) {

                    eslesmeler.add(
                            new Eslesme(kayip, bulunan, puan));
                }
            }
        }

        eslesmeler.sort(
                (a, b) -> Integer.compare(b.puan, a.puan));

        if (eslesmeler.isEmpty()) {

            mesajEkle(
                    "Henüz ilanlarınla uyumlu "
                            + "bir eşleşme bulunamadı.\n\n"
                            + "Yeni ilanlar eklendiğinde "
                            + "eşleşmeler otomatik güncellenecektir.");

            return;
        }

        mesajEkle(
                eslesmeler.size()
                        + " olası eşleşme bulundu.");

        for (Eslesme eslesme : eslesmeler) {

            kartEkle(eslesme, uid);
        }
    }

    // ESLESME KARTI

    private void kartEkle(Eslesme eslesme, String uid) {

        LinearLayout kart = new LinearLayout(this);

        kart.setOrientation(LinearLayout.VERTICAL);

        kart.setPadding(
                dp(17), dp(17), dp(17), dp(17));

        GradientDrawable arkaPlan =
                new GradientDrawable();

        arkaPlan.setColor(Color.WHITE);
        arkaPlan.setCornerRadius(dp(18));
        arkaPlan.setStroke(dp(1), 0xFFE8E1F5);

        kart.setBackground(arkaPlan);
        kart.setElevation(dp(3));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(16);

        eslesmeContainer.addView(kart, params);

        int puanRengi =
                eslesme.puan >= 90
                        ? YESIL
                        : eslesme.puan >= 80
                          ? 0xFF2563EB
                          : 0xFFE68A00;

        TextView tvPuan = metin(
                "%" + eslesme.puan + " Akıllı Eşleşme",
                21, puanRengi, true);

        tvPuan.setPadding(0, 0, 0, dp(15));

        kart.addView(tvPuan);

        // KAYIP ILANI

        kart.addView(metin(
                ilanBilgisi(
                        "🔎 KAYIP İLANI",
                        eslesme.kayip,
                        uid),
                15, KOYU, false));

        ayiriciEkle(kart);

        // BULUNAN ILAN

        kart.addView(metin(
                ilanBilgisi(
                        "📦 BULUNAN İLAN",
                        eslesme.bulunan,
                        uid),
                15, KOYU, false));

        ayiriciEkle(kart);

        // KARSIDAKI KULLANICIYI BELIRLE

        boolean bulanMi = uid.equals(
                alan(eslesme.bulunan, "kullaniciId"));

        DocumentSnapshot digerIlan =
                bulanMi
                        ? eslesme.kayip
                        : eslesme.bulunan;

        String digerUid =
                alan(digerIlan, "kullaniciId");

        // KULLANICI ILETISIMI

        kart.addView(metin(
                "👥 Kullanıcı İletişimi",
                18, MOR, true));

        kart.addView(metin(
                "Teslimden önce karşı tarafla "
                        + "mesajlaşabilir, telefonla arama "
                        + "izni isteyebilir ve profilini inceleyebilirsin.",
                13, GRI, false));

        // MESAJLASMA BUTONU

        Button btnMesaj = butonOlustur(
                "💬 Kullanıcıyla İletişime Geç",
                MOR,
                Color.WHITE);

        kart.addView(btnMesaj);

        btnMesaj.setOnClickListener(v -> {

            if (!oturumGecerli(uid)) {
                return;
            }

            Intent intent = new Intent(
                    this, IlanDetayActivity.class);

            intent.putExtra(
                    "ilanId", digerIlan.getId());

            intent.putExtra(
                    "kayipIlanId", eslesme.kayip.getId());

            intent.putExtra(
                    "bulunanIlanId", eslesme.bulunan.getId());

            intent.putExtra("sohbetBaslat", true);

            startActivity(intent);
        });

        // GERCEK KULLANICI PROFILI

        Button btnProfil = butonOlustur(
                "👤 Kullanıcının Profilini Gör",
                0xFFF0EBFF,
                MOR);

        kart.addView(btnProfil);

        btnProfil.setOnClickListener(v -> {

            if (!oturumGecerli(uid)) {
                return;
            }

            if (digerUid.isEmpty()
                    || digerUid.contains("/")
                    || uid.equals(digerUid)) {

                Toast.makeText(
                        this,
                        "Kullanıcı profili bulunamadı.",
                        Toast.LENGTH_LONG).show();

                return;
            }

            Intent intent = new Intent(
                    this,
                    KullaniciProfilActivity.class);

            intent.putExtra("kullaniciId", digerUid);
            intent.putExtra("hedefUid", digerUid);

            startActivity(intent);
        });

        // ILAN DETAYI

        Button btnDetay = butonOlustur(
                "📋 Karşı Tarafın İlanını Gör",
                0xFFF0EBFF,
                MOR);

        kart.addView(btnDetay);

        btnDetay.setOnClickListener(v -> {

            if (!oturumGecerli(uid)) {
                return;
            }

            Intent intent = new Intent(
                    this, IlanDetayActivity.class);

            intent.putExtra(
                    "ilanId", digerIlan.getId());

            intent.putExtra(
                    "kayipIlanId", eslesme.kayip.getId());

            intent.putExtra(
                    "bulunanIlanId", eslesme.bulunan.getId());

            startActivity(intent);
        });

        ayiriciEkle(kart);

        // QR TESLIM SISTEMI

        kart.addView(metin(
                "🔒 Güvenli Teslim",
                18, YESIL, true));

        String uyari = bulanMi

                ? "Eşyanın gerçek sahibini doğruladıktan "
                  + "sonra teslim QR kodunu oluştur."

                : "Eşyanı gerçekten teslim aldığında "
                  + "karşı tarafın QR kodunu okut.";

        kart.addView(metin(
                uyari, 13, GRI, false));

        Button btnQr = butonOlustur(
                bulanMi
                        ? "Teslim QR Oluştur"
                        : "Teslim QR Okut",
                YESIL,
                Color.WHITE);

        kart.addView(btnQr);

        btnQr.setOnClickListener(v -> {

            if (!oturumGecerli(uid)) {
                return;
            }

            if (!"kayip".equals(
                    alan(eslesme.kayip, "tur"))
                    || !"bulunan".equals(
                    alan(eslesme.bulunan, "tur"))) {

                Toast.makeText(
                        this,
                        "Bu eski ilan QR teslimiyle uyumlu değil.",
                        Toast.LENGTH_LONG).show();

                return;
            }

            Intent intent = new Intent(
                    this, QrActivity.class);

            intent.putExtra(
                    "kayipIlanId", eslesme.kayip.getId());

            intent.putExtra(
                    "bulunanIlanId", eslesme.bulunan.getId());

            intent.putExtra("bulanMi", bulanMi);

            startActivity(intent);
        });
    }

    // OTURUM KONTROLU

    private boolean oturumGecerli(String uid) {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null || !uid.equals(user.getUid())) {

            Toast.makeText(
                    this,
                    "Kullanıcı oturumu değişti.",
                    Toast.LENGTH_LONG).show();

            return false;
        }

        return true;
    }

    // BUTON TASARIMI

    private Button butonOlustur(
            String yazi,
            int renk,
            int yaziRengi) {

        Button btn = new Button(this);

        btn.setText(yazi);
        btn.setAllCaps(false);
        btn.setTextSize(14);
        btn.setTextColor(yaziRengi);

        btn.setBackgroundTintList(
                ColorStateList.valueOf(renk));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);

        p.topMargin = dp(5);
        p.bottomMargin = dp(3);

        btn.setLayoutParams(p);

        return btn;
    }

    private void ayiriciEkle(LinearLayout kart) {

        View cizgi = new View(this);

        cizgi.setBackgroundColor(0xFFE8E1F5);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, dp(1));

        p.topMargin = dp(15);
        p.bottomMargin = dp(15);

        kart.addView(cizgi, p);
    }

    private String ilanBilgisi(
            String baslik,
            DocumentSnapshot belge,
            String uid) {

        return baslik

                + (uid.equals(alan(belge, "kullaniciId"))
                ? " (Senin ilanın)" : "")

                + "\n\nEşya: "
                + goster(belge, "esyaAdi")

                + "\nKategori: "
                + goster(belge, "kategori")

                + "\nRenk: "
                + goster(belge, "renk")

                + "\nÜniversite: "
                + goster(belge, "universite")

                + "\nKampüs: "
                + kampusGoster(belge)

                + "\nFakülte: "
                + fakulteGoster(belge)

                + "\nTarih: "
                + goster(belge, "tarih")

                + "\nAçıklama: "
                + goster(belge, "aciklama");
    }

    private static String kampusGoster(
            DocumentSnapshot belge) {

        String kampus = alan(belge, "kampus");

        if (!kampus.isEmpty()) {
            return kampus;
        }

        String konum = alan(belge, "konum");

        return konum.isEmpty()
                ? "Belirtilmemiş"
                : konum.split("/", 2)[0].trim();
    }

    private static String fakulteGoster(
            DocumentSnapshot belge) {

        String fakulte = alan(belge, "fakulte");

        if (!fakulte.isEmpty()) {
            return fakulte;
        }

        String[] parcalar =
                alan(belge, "konum").split("/", 2);

        if (parcalar.length == 2
                && !parcalar[1].trim().isEmpty()) {

            return parcalar[1].trim();
        }

        return "Belirtilmemiş";
    }

    private static String alan(
            DocumentSnapshot belge,
            String key) {

        Object veri = belge.get(key);

        return veri instanceof String
                ? ((String) veri).trim()
                : "";
    }

    private static String goster(
            DocumentSnapshot belge,
            String key) {

        String veri = alan(belge, key);

        return veri.isEmpty()
                ? "Belirtilmemiş"
                : veri;
    }

    private TextView metin(
            String yazi,
            int boyut,
            int renk,
            boolean kalin) {

        TextView t = new TextView(this);

        t.setText(yazi);
        t.setTextSize(boyut);
        t.setTextColor(renk);
        t.setLineSpacing(dp(3), 1f);

        t.setPadding(0, dp(5), 0, dp(5));

        if (kalin) {

            t.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD);
        }

        return t;
    }

    private void mesajEkle(String mesaj) {

        TextView t = metin(
                mesaj, 16, GRI, false);

        t.setPadding(
                dp(12), dp(12), dp(12), dp(12));

        eslesmeContainer.addView(t);
    }

    private int dp(int deger) {

        return Math.round(
                deger * getResources()
                        .getDisplayMetrics().density);
    }
}