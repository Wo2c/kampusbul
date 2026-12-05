package com.example.kampusbul;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class BenimIlanlarimActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;
    private static final int KIRMIZI = 0xFFB42336;

    private FirebaseFirestore firestore;
    private LinearLayout ilanlarContainer;

    private int yuklemeSurumu = 0;
    private int dinlemeSurumu = 0;

    private ListenerRegistration ilanDinleyici;

    private boolean ekranAcik;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_benim_ilanlarim);

        firestore = FirebaseFirestore.getInstance();

        ilanlarContainer =
                findViewById(R.id.ilanlarContainer);
    }

    @Override
    protected void onStart() {

        super.onStart();

        ekranAcik = true;

        ilanlarimiGetir();
    }

    @Override
    protected void onStop() {

        ekranAcik = false;

        dinlemeyiKapat();

        super.onStop();
    }

    private void dinlemeyiKapat() {

        dinlemeSurumu++;
        yuklemeSurumu++;

        if (ilanDinleyici != null) {

            ilanDinleyici.remove();
            ilanDinleyici = null;
        }
    }

    private int dp(int n) {

        return (int) (
                n * getResources()
                        .getDisplayMetrics().density + 0.5f);
    }

    private String alan(DocumentSnapshot d, String key) {

        if (d == null || !d.exists()) return "";

        Object s = d.get(key);

        return s instanceof String
                ? ((String) s).trim() : "";
    }

    private String goster(DocumentSnapshot d, String key) {

        String s = alan(d, key);

        return s.isEmpty() ? "Belirtilmemiş" : s;
    }

    private boolean dogru(DocumentSnapshot d, String key) {

        return d != null && Boolean.TRUE.equals(d.get(key));
    }

    private String normalize(String s) {

        if (s == null) return "";

        String n = Normalizer.normalize(

                s.toLowerCase(new Locale("tr", "TR"))
                        .replace('ı', 'i'),

                Normalizer.Form.NFD

        ).replaceAll("\\p{M}", "");

        return n.replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    private boolean kapali(String durum) {

        String s = normalize(durum);

        return s.equals("silindi")
                || s.equals("silinmis")
                || s.equals("kaldirildi")
                || s.equals("arsivlendi")
                || s.equals("pasif")
                || s.equals("kapali")
                || s.equals("tamamlandi")
                || s.equals("teslim_edildi")
                || s.equals("teslim_alindi")
                || s.equals("onaylandi");
    }

    private boolean aktifIlan(DocumentSnapshot d) {

        return IlanDetayActivity.aktifMi(d);
    }

    private boolean tamamlanmis(DocumentSnapshot d) {

        if (dogru(d, "tamamlandi")
                || dogru(d, "teslimEdildi")
                || dogru(d, "teslimAlindi")) {

            return true;
        }

        for (String k : new String[]{

                "durum",
                "ilanDurumu",
                "teslimDurumu",
                "teslimatDurumu"

        }) {

            String v = normalize(alan(d, k));

            if (v.equals("teslim_edildi")
                    || v.equals("teslim_alindi")
                    || v.equals("onaylandi")
                    || v.equals("tamamlandi")) {

                return true;
            }
        }

        return false;
    }

    private boolean gecerli(int surum) {

        return ekranAcik
                && surum == yuklemeSurumu
                && !isFinishing()
                && !isDestroyed();
    }

    private void mesajGoster(String mesaj) {

        ilanlarContainer.removeAllViews();

        TextView t = new TextView(this);

        t.setText(mesaj);
        t.setTextSize(15);
        t.setTextColor(GRI);

        t.setPadding(dp(12), dp(22), dp(12), dp(22));

        ilanlarContainer.addView(t);
    }

    // ILANLARI CANLI DINLE

    private void ilanlarimiGetir() {

        dinlemeyiKapat();

        if (!ekranAcik) return;

        FirebaseUser u =
                FirebaseAuth.getInstance().getCurrentUser();

        if (u == null) {

            mesajGoster(
                    "İlanlarını görmek için giriş yapmalısın.");

            return;
        }

        String uid = u.getUid();

        int nesil = dinlemeSurumu;

        mesajGoster("İlanların yükleniyor...");

        ilanDinleyici = firestore.collection("ilanlar")

                .whereEqualTo("kullaniciId", uid)

                .addSnapshotListener(
                        MetadataChanges.INCLUDE,
                        (sonuc, e) -> {

                            if (!ekranAcik
                                    || nesil != dinlemeSurumu
                                    || isFinishing()
                                    || isDestroyed()) {

                                return;
                            }

                            FirebaseUser aktif =
                                    FirebaseAuth.getInstance()
                                            .getCurrentUser();

                            if (aktif == null
                                    || !uid.equals(aktif.getUid())) {

                                mesajGoster("Oturum değişti.");
                                return;
                            }

                            int surum = ++yuklemeSurumu;

                            if (e != null || sonuc == null) {

                                mesajGoster(
                                        "İlanlar yüklenemedi."
                                                + (e == null
                                                ? ""
                                                : " " + e.getMessage()));

                                return;
                            }

                            if (sonuc.getMetadata().isFromCache()
                                    || sonuc.getMetadata()
                                    .hasPendingWrites()) {

                                mesajGoster(
                                        "Sunucudan güncel ilanlar bekleniyor...");

                                return;
                            }

                            List<DocumentSnapshot> aktifler =
                                    new ArrayList<>();

                            List<DocumentSnapshot> gecmis =
                                    new ArrayList<>();

                            for (DocumentSnapshot d :
                                    sonuc.getDocuments()) {

                                if (tamamlanmis(d)) {

                                    gecmis.add(d);

                                } else if (aktifIlan(d)) {

                                    aktifler.add(d);
                                }
                            }

                            if (aktifler.isEmpty()) {

                                aktifleriGoster(
                                        aktifler,
                                        new HashSet<>(),
                                        gecmis,
                                        surum,
                                        false);

                            } else {

                                teslimatlariKontrolEt(
                                        uid, aktifler,
                                        gecmis, surum);
                            }
                        });
    }

    // ESKI TESLIMAT KAYITLARINI KONTROL ET

    private void teslimatlariKontrolEt(
            String uid,
            List<DocumentSnapshot> aktifler,
            List<DocumentSnapshot> gecmis,
            int surum) {

        Set<String> adayIdleri = new HashSet<>();

        for (DocumentSnapshot ilan : aktifler) {

            adayIdleri.add(ilan.getId());
        }

        firestore.collection("sohbetler")

                .whereArrayContains("katilimcilar", uid)

                .get(Source.SERVER)

                .addOnSuccessListener(sonuc -> {

                    if (!gecerli(surum)) return;

                    List<DocumentSnapshot> ilgili =
                            new ArrayList<>();

                    for (DocumentSnapshot s :
                            sonuc.getDocuments()) {

                        if (adayIdleri.contains(alan(s, "ilanId"))
                                || adayIdleri.contains(
                                alan(s, "kayipIlanId"))
                                || adayIdleri.contains(
                                alan(s, "bulunanIlanId"))) {

                            ilgili.add(s);
                        }
                    }

                    if (ilgili.isEmpty()) {

                        aktifleriGoster(
                                aktifler,
                                new HashSet<>(),
                                gecmis,
                                surum,
                                false);

                        return;
                    }

                    Set<String> tamamlananlar =
                            new HashSet<>();

                    final int[] kalan = {ilgili.size()};
                    final boolean[] hata = {false};

                    for (DocumentSnapshot sohbet : ilgili) {

                        firestore.collection("sohbetler")

                                .document(sohbet.getId())

                                .collection("teslimat")

                                .document("durum")

                                .get(Source.SERVER)

                                .addOnCompleteListener(task -> {

                                    if (!gecerli(surum)) return;

                                    if (!task.isSuccessful()) {

                                        hata[0] = true;

                                    } else {

                                        DocumentSnapshot teslim =
                                                task.getResult();

                                        if (teslim != null
                                                && teslim.exists()
                                                && "onaylandi".equals(
                                                alan(teslim, "durum"))) {

                                            tamamlananEkle(
                                                    tamamlananlar,
                                                    alan(sohbet, "ilanId"));

                                            tamamlananEkle(
                                                    tamamlananlar,
                                                    alan(sohbet, "kayipIlanId"));

                                            tamamlananEkle(
                                                    tamamlananlar,
                                                    alan(sohbet, "bulunanIlanId"));
                                        }
                                    }

                                    kalan[0]--;

                                    if (kalan[0] == 0) {

                                        if (hata[0]) {

                                            aktifleriGoster(
                                                    aktifler,
                                                    tamamlananlar,
                                                    gecmis,
                                                    surum,
                                                    true);

                                        } else {

                                            aktifleriGoster(
                                                    aktifler,
                                                    tamamlananlar,
                                                    gecmis,
                                                    surum,
                                                    false);
                                        }
                                    }
                                });
                    }
                })

                .addOnFailureListener(e -> {

                    if (gecerli(surum)) {

                        aktifleriGoster(
                                aktifler,
                                new HashSet<>(),
                                gecmis,
                                surum,
                                true);
                    }
                });
    }

    private void tamamlananEkle(
            Set<String> liste, String id) {

        if (!id.isEmpty()) liste.add(id);
    }

    // AKTIF ILANLAR VE TESLIM GECMISI

    private void aktifleriGoster(
            List<DocumentSnapshot> aktifler,
            Set<String> tamamlananlar,
            List<DocumentSnapshot> gecmis,
            int surum,
            boolean hata) {

        if (!gecerli(surum)) return;

        ilanlarContainer.removeAllViews();

        List<DocumentSnapshot> teslimler =
                new ArrayList<>(gecmis);

        ilanlarContainer.addView(
                metin("Aktif İlanlarım", 20, KOYU, true));

        int sayi = 0;

        for (DocumentSnapshot d : aktifler) {

            if (tamamlananlar.contains(d.getId())) {

                teslimler.add(d);

            } else if (!hata) {

                ilanKartiEkle(d, false);
                sayi++;
            }
        }

        if (hata) {

            ilanlarContainer.addView(metin(
                    "Eski teslimatlar kontrol edilemedi. "
                            + "Aktif ilanlar gizlendi.",
                    14, GRI, false));

        } else if (sayi == 0) {

            ilanlarContainer.addView(metin(
                    "Aktif ilanın bulunmuyor.",
                    14, GRI, false));
        }

        TextView baslik =
                metin("Teslim Geçmişim", 20, KOYU, true);

        baslik.setPadding(0, dp(20), 0, dp(12));

        ilanlarContainer.addView(baslik);

        if (teslimler.isEmpty()) {

            ilanlarContainer.addView(metin(
                    "Henüz tamamlanan teslimat yok.",
                    14, GRI, false));
        }

        teslimler.sort((x, y) ->
                Long.compare(
                        teslimSaniye(y),
                        teslimSaniye(x)));

        for (DocumentSnapshot d : teslimler) {

            ilanKartiEkle(d, true);
        }
    }

    private long teslimSaniye(DocumentSnapshot d) {

        Object x = d.get("teslimZamani");

        return x instanceof com.google.firebase.Timestamp

                ? ((com.google.firebase.Timestamp) x)
                .getSeconds()

                : 0L;
    }

    private TextView metin(
            String s, int boyut,
            int renk, boolean kalin) {

        TextView t = new TextView(this);

        t.setText(s);
        t.setTextSize(boyut);
        t.setTextColor(renk);

        if (kalin) {

            t.setTypeface(
                    Typeface.DEFAULT, Typeface.BOLD);
        }

        return t;
    }

    // ILAN KARTI

    private void ilanKartiEkle(
            DocumentSnapshot belge,
            boolean teslimEdildi) {

        String tur = normalize(alan(belge, "tur"));

        String turYazisi =
                "kayip".equals(tur)
                        ? "🔎 Kayıp Eşya"
                        : "bulunan".equals(tur)
                          ? "📦 Bulunan Eşya"
                          : "📋 İlan";

        LinearLayout kart = new LinearLayout(this);

        kart.setOrientation(LinearLayout.VERTICAL);

        kart.setPadding(
                dp(17), dp(17), dp(17), dp(17));

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(17));
        bg.setStroke(dp(1), 0xFFE8E1F5);

        kart.setBackground(bg);
        kart.setElevation(dp(2));

        LinearLayout.LayoutParams kp =
                new LinearLayout.LayoutParams(-1, -2);

        kp.bottomMargin = dp(14);

        ilanlarContainer.addView(kart, kp);

        kart.addView(metin(
                turYazisi, 14, MOR, true));

        TextView esya = metin(
                goster(belge, "esyaAdi"),
                20, KOYU, true);

        esya.setPadding(0, dp(9), 0, dp(8));

        kart.addView(esya);

        TextView bilgi = metin(

                "Kategori: " + goster(belge, "kategori")

                        + "\nRenk: "
                        + goster(belge, "renk")

                        + "\nÜniversite: "
                        + goster(belge, "universite")

                        + "\nKampüs/Yerleşke: "
                        + goster(belge, "kampus")

                        + "\nFakülte: "
                        + goster(belge, "fakulte")

                        + "\nTarih: "
                        + goster(belge, "tarih"),

                13, GRI, false);

        kart.addView(bilgi);

        // TESLIM EDILEN ILANLAR

        if (teslimEdildi) {

            TextView durum = metin(
                    "✓ Teslim Edildi",
                    16, 0xFF16803C, true);

            durum.setPadding(
                    0, dp(10), 0, dp(6));

            kart.addView(durum);

            Object zaman = belge.get("teslimZamani");

            if (zaman instanceof com.google.firebase.Timestamp) {

                kart.addView(metin(

                        new java.text.SimpleDateFormat(
                                "dd.MM.yyyy HH:mm",
                                new Locale("tr", "TR"))

                                .format(
                                        ((com.google.firebase.Timestamp)
                                                zaman).toDate()),

                        13, GRI, false));
            }

            // QR SONRASI YILDIZ VE YORUM

            if ("teslim_edildi".equals(alan(belge, "durum"))
                    && !alan(belge, "teslimId").isEmpty()) {

                Button puan = new Button(this);

                puan.setAllCaps(false);
                puan.setTextColor(Color.WHITE);

                puan.setBackgroundTintList(
                        ColorStateList.valueOf(MOR));

                kart.addView(puan);

                QrDegerlendirme.bagla(
                        this, puan, belge, "");

            } else {

                kart.addView(metin(
                        "Klasik teslimatın değerlendirmesine "
                                + "sohbetten ulaşabilirsin.",
                        13, GRI, false));
            }

            return;
        }

        // ILAN DETAYI

        Button detay = new Button(this);

        detay.setText("İlan Detayını Gör");
        detay.setAllCaps(false);

        kart.addView(detay);

        detay.setOnClickListener(v -> {

            Intent i = new Intent(
                    this, IlanDetayActivity.class);

            i.putExtra("ilanId", belge.getId());

            startActivity(i);
        });

        // ILAN SILME

        Button sil = new Button(this);

        sil.setText("🗑 İlanı Sil");
        sil.setAllCaps(false);
        sil.setTextColor(Color.WHITE);

        sil.setBackgroundTintList(
                ColorStateList.valueOf(KIRMIZI));

        kart.addView(sil);

        sil.setOnClickListener(v ->
                silmeOnayi(belge, sil));
    }

    private void silmeOnayi(
            DocumentSnapshot ilan, Button silButonu) {

        new AlertDialog.Builder(this)

                .setTitle("İlanı Sil")

                .setMessage(
                        "\"" + goster(ilan, "esyaAdi")
                                + "\" ilanını kalıcı olarak silmek "
                                + "istiyor musun? Bu işlem geri alınamaz.")

                .setNegativeButton("Vazgeç", null)

                .setPositiveButton("Evet, Sil",
                        (dialog, which) -> {

                            FirebaseUser user =
                                    FirebaseAuth.getInstance()
                                            .getCurrentUser();

                            if (user == null) {

                                Toast.makeText(
                                        this,
                                        "Önce giriş yap.",
                                        Toast.LENGTH_LONG).show();

                                return;
                            }

                            silButonu.setEnabled(false);

                            final String uid = user.getUid();

                            DocumentReference ref =
                                    firestore.collection("ilanlar")
                                            .document(ilan.getId());

                            firestore.runTransaction(tx -> {

                                DocumentSnapshot d = tx.get(ref);

                                if (!d.exists()
                                        || !uid.equals(alan(d, "kullaniciId"))
                                        || !aktifIlan(d)) {

                                    throw new FirebaseFirestoreException(
                                            "İlan artık aktif değil veya sana ait değil.",
                                            FirebaseFirestoreException.Code
                                                    .FAILED_PRECONDITION);
                                }

                                tx.delete(ref);

                                return null;

                            }).addOnSuccessListener(v -> {

                                Toast.makeText(
                                        this,
                                        "İlan silindi.",
                                        Toast.LENGTH_LONG).show();

                                if (ekranAcik) {
                                    ilanlarimiGetir();
                                }

                            }).addOnFailureListener(e -> {

                                silButonu.setEnabled(true);

                                Toast.makeText(
                                        this,
                                        "Silinemedi: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                        })

                .show();
    }
}