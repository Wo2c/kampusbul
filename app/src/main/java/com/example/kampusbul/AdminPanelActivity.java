package com.example.kampusbul;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AdminPanelActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;
    private static final int KIRMIZI = 0xFFB42336;

    private FirebaseFirestore db;
    private String adminUid;

    private LinearLayout liste;
    private Button sekmeSikayet;
    private Button sekmeDestek;
    private Button sekmeItiraz;

    private ListenerRegistration dinleyici;
    private String acikSekme = "sikayet";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        adminUid = user.getUid();
        db = FirebaseFirestore.getInstance();

        ekranOlustur();

        db.collection("yoneticiler")
                .document(adminUid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!Boolean.TRUE.equals(doc.getBoolean("aktif"))) {
                        bildir("Yönetici yetkin bulunmuyor.");
                        finish();
                    } else {
                        listeyiDinle();
                    }
                })
                .addOnFailureListener(e -> {
                    bildir("Yetki doğrulanamadı: " + e.getMessage());
                    finish();
                });
    }

    private int dp(int n) {
        return (int) (
                n * getResources().getDisplayMetrics().density + 0.5f
        );
    }

    private String alan(DocumentSnapshot doc, String key) {
        if (doc == null || !doc.exists()) return "";
        String s = doc.getString(key);
        return s == null ? "" : s.trim();
    }

    private long tamSayi(DocumentSnapshot doc, String key) {
        Object value = doc == null ? null : doc.get(key);
        return value instanceof Number
                ? ((Number) value).longValue()
                : 0L;
    }

    private void bildir(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    private FirebaseFirestoreException hata(String msg) {
        return new FirebaseFirestoreException(
                msg,
                FirebaseFirestoreException.Code.ABORTED
        );
    }

    private TextView yazi(
            String msg,
            int size,
            int color,
            boolean bold
    ) {
        TextView t = new TextView(this);
        t.setText(msg);
        t.setTextSize(size);
        t.setTextColor(color);

        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return t;
    }

    private Button buton(String msg, int color) {
        Button b = new Button(this);
        b.setText(msg);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(ColorStateList.valueOf(color));
        return b;
    }

    private String tarih(DocumentSnapshot doc, String field) {
        Date date = doc == null ? null : doc.getDate(field);

        return date == null
                ? ""
                : new SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                new Locale("tr", "TR")
        ).format(date);
    }

    private void ekranOlustur() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF8F7FC);
        setContentView(root);

        ScrollView scroll = new ScrollView(this);
        root.addView(
                scroll,
                new LinearLayout.LayoutParams(-1, 0, 1)
        );

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(15), dp(20), dp(15), dp(18));
        scroll.addView(body);

        body.addView(
                yazi("🛡 Yönetici Paneli", 25, KOYU, true)
        );

        TextView alt = yazi(
                "Şikâyetler, destek talepleri ve ceza itirazları",
                13, GRI, false
        );

        alt.setPadding(0, dp(7), 0, dp(14));
        body.addView(alt);

        Button cezalilar = buton(
                "⛔ Cezalı Kullanıcılar / Cezayı Kaldır",
                KIRMIZI
        );

        body.addView(
                cezalilar,
                new LinearLayout.LayoutParams(-1, dp(53))
        );

        cezalilar.setOnClickListener(v ->
                startActivity(
                        new Intent(
                                this,
                                CezaliKullanicilarActivity.class
                        )
                )
        );

        LinearLayout sekmeler = new LinearLayout(this);
        sekmeler.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(sekmeler);

        sekmeSikayet = buton("Şikâyet", MOR);
        sekmeDestek = buton("Sorunlar", GRI);
        sekmeItiraz = buton("İtirazlar", GRI);

        sekmeler.addView(
                sekmeSikayet,
                new LinearLayout.LayoutParams(0, dp(48), 1)
        );

        sekmeler.addView(
                sekmeDestek,
                new LinearLayout.LayoutParams(0, dp(48), 1)
        );

        sekmeler.addView(
                sekmeItiraz,
                new LinearLayout.LayoutParams(0, dp(48), 1)
        );

        sekmeSikayet.setOnClickListener(v -> sekmeDegistir("sikayet"));
        sekmeDestek.setOnClickListener(v -> sekmeDegistir("destek"));
        sekmeItiraz.setOnClickListener(v -> sekmeDegistir("itiraz"));

        liste = new LinearLayout(this);
        liste.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(15);

        body.addView(liste, lp);

        durum("Yönetici yetkisi doğrulanıyor...");

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(Color.WHITE);

        root.addView(
                nav,
                new LinearLayout.LayoutParams(-1, dp(70))
        );

        navEkle(nav, "⌂\nAna Sayfa", MainActivity.class, false);
        navEkle(nav, "▤\nİlanlar", MainActivity.class, true);
        navEkle(nav, "💬\nMesajlar", SohbetlerActivity.class, false);
        navEkle(nav, "♙\nProfilim", ProfilActivity.class, false);
        navEkle(nav, "🛡\nYönetim", null, false);
    }

    private void navEkle(
            LinearLayout nav,
            String baslik,
            Class<?> hedef,
            boolean ilanlar
    ) {
        TextView t = yazi(
                baslik,
                11,
                hedef == null ? MOR : GRI,
                hedef == null
        );

        t.setGravity(Gravity.CENTER);

        nav.addView(
                t,
                new LinearLayout.LayoutParams(0, -1, 1)
        );

        if (hedef != null) {
            t.setOnClickListener(v -> {
                Intent i = new Intent(this, hedef);

                if (ilanlar) {
                    i.putExtra("acilisSekmesi", "ilanlar");
                }

                startActivity(i);
                finish();
            });
        }
    }

    private void sekmeDegistir(String secim) {
        acikSekme = secim;

        sekmeSikayet.setBackgroundTintList(
                ColorStateList.valueOf(
                        "sikayet".equals(secim) ? MOR : GRI
                )
        );

        sekmeDestek.setBackgroundTintList(
                ColorStateList.valueOf(
                        "destek".equals(secim) ? MOR : GRI
                )
        );

        sekmeItiraz.setBackgroundTintList(
                ColorStateList.valueOf(
                        "itiraz".equals(secim) ? MOR : GRI
                )
        );

        listeyiDinle();
    }

    private void durum(String msg) {
        liste.removeAllViews();

        TextView t = yazi(msg, 14, GRI, false);
        t.setPadding(dp(7), dp(20), dp(7), dp(20));

        liste.addView(t);
    }

    private void listeyiDinle() {
        if (dinleyici != null) {
            dinleyici.remove();
            dinleyici = null;
        }

        durum("Bekleyen kayıtlar yükleniyor...");

        String koleksiyon = "sikayet".equals(acikSekme)
                ? "sikayetler"
                : "destek".equals(acikSekme)
                  ? "destekTalepleri"
                  : "cezaItirazlari";

        final String secili = acikSekme;

        dinleyici = db.collection(koleksiyon)
                .whereEqualTo("durum", "beklemede")
                .limit(100)
                .addSnapshotListener((sonuc, e) -> {
                    if (!secili.equals(acikSekme)
                            || isFinishing()
                            || isDestroyed()) {
                        return;
                    }

                    if (e != null) {
                        durum("Liste okunamadı: " + e.getMessage());
                        return;
                    }

                    if (sonuc == null || sonuc.isEmpty()) {
                        durum("✅ Bekleyen kayıt bulunmuyor.");
                        return;
                    }

                    liste.removeAllViews();

                    for (DocumentSnapshot doc : sonuc.getDocuments()) {
                        if ("sikayet".equals(secili)) {
                            sikayetKarti(doc);

                        } else if ("destek".equals(secili)) {
                            destekKarti(doc);

                        } else {
                            itirazKarti(doc);
                        }
                    }
                });
    }

    private LinearLayout kart() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(15), dp(15), dp(15), dp(15));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), 0xFFE5DDF2);
        c.setBackground(bg);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(12);

        liste.addView(c, p);
        return c;
    }

    private EditText gerekceKutusu(String ipucu) {
        EditText e = new EditText(this);
        e.setHint(ipucu);
        e.setMinLines(3);
        e.setMaxLines(6);
        return e;
    }

    // =========================================
    // DESTEK TALEPLERI
    // =========================================

    private void destekKarti(DocumentSnapshot doc) {
        LinearLayout c = kart();

        c.addView(
                yazi(
                        "💬 " + alan(doc, "kategori"),
                        18, KOYU, true
                )
        );

        TextView aciklama = yazi(
                "Gönderen: " + alan(doc, "gonderenUid")
                        + "\nTarih: " + tarih(doc, "olusturmaZamani")
                        + "\n\n" + alan(doc, "aciklama"),
                13, KOYU, false
        );

        aciklama.setPadding(0, dp(8), 0, dp(12));
        c.addView(aciklama);

        Button coz = buton("✅ Çözüldü / Yanıtla", MOR);
        Button ret = buton("Talebi Reddet", GRI);

        c.addView(coz);
        c.addView(ret);

        coz.setOnClickListener(v -> destekKarari(doc, "cozuldu"));
        ret.setOnClickListener(v -> destekKarari(doc, "reddedildi"));
    }

    private void destekKarari(DocumentSnapshot doc, String karar) {
        EditText cevap = gerekceKutusu(
                "Kullanıcıya gösterilecek yanıt (10–1000 karakter)"
        );

        LinearLayout holder = new LinearLayout(this);
        holder.setPadding(dp(16), 0, dp(16), 0);
        holder.addView(
                cevap,
                new LinearLayout.LayoutParams(-1, -2)
        );

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(
                        "cozuldu".equals(karar)
                                ? "Talebi Çöz"
                                : "Talebi Reddet"
                )
                .setView(holder)
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Kararı Kaydet", null)
                .create();

        d.setOnShowListener(v ->
                d.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(x -> {
                            String metin = cevap.getText().toString().trim();

                            if (metin.length() < 10 || metin.length() > 1000) {
                                cevap.setError("10–1000 karakter gerekli.");
                                return;
                            }

                            Button save = d.getButton(
                                    AlertDialog.BUTTON_POSITIVE
                            );

                            save.setEnabled(false);

                            DocumentReference ref = db
                                    .collection("destekTalepleri")
                                    .document(doc.getId());

                            db.runTransaction(tx -> {
                                DocumentSnapshot old = tx.get(ref);

                                if (!"beklemede".equals(alan(old, "durum"))) {
                                    throw hata(
                                            "Talep zaten sonuçlandırılmış."
                                    );
                                }

                                Map<String, Object> upd = new HashMap<>();
                                upd.put("durum", karar);
                                upd.put("cevap", metin);
                                upd.put("adminUid", adminUid);
                                upd.put(
                                        "kararZamani",
                                        FieldValue.serverTimestamp()
                                );

                                tx.update(ref, upd);
                                return null;

                            }).addOnSuccessListener(z -> {
                                d.dismiss();
                                bildir("Yanıt kaydedildi.");

                            }).addOnFailureListener(e -> {
                                save.setEnabled(true);
                                bildir(e.getMessage());
                            });
                        })
        );

        d.show();
    }

    // =========================================
    // SIKAYETLER
    // =========================================

    private void sikayetKarti(DocumentSnapshot doc) {
        LinearLayout c = kart();

        c.addView(
                yazi(
                        "⚠ " + alan(doc, "neden"),
                        18, KOYU, true
                )
        );

        TextView detay = yazi(
                "Şikâyet edilen: " + alan(doc, "hedefUid")
                        + "\nŞikâyet eden: " + alan(doc, "sikayetEdenUid")
                        + "\nSohbet: " + alan(doc, "sohbetId")
                        + "\nTarih: " + tarih(doc, "zaman")
                        + "\n\nAçıklama:\n" + alan(doc, "aciklama"),
                13, KOYU, false
        );

        detay.setPadding(0, dp(8), 0, dp(10));
        c.addView(detay);

        Button kanitlar = buton(
                "📷 Ekran Görüntülerini Aç",
                MOR
        );

        c.addView(kanitlar);

        kanitlar.setOnClickListener(v ->
                sikayetKanitlariniAc(doc.getId())
        );

        TextView gecmis = yazi(
                "Geçmiş ceza sayısı yükleniyor...",
                13, KIRMIZI, true
        );

        c.addView(gecmis);

        db.collection("cezalar")
                .document(alan(doc, "hedefUid"))
                .get()
                .addOnSuccessListener(ban ->
                        gecmis.setText(
                                "Önceki net ceza: "
                                        + tamSayi(ban, "cezaSayisi")
                                        + " • Yeni süreyi yönetici seçecek."
                        )
                );

        Button profil = buton("Kullanıcı Profilini Gör", MOR);
        c.addView(profil);

        profil.setOnClickListener(v -> {
            Intent i = new Intent(
                    this,
                    KullaniciProfilActivity.class
            );

            i.putExtra(
                    "kullaniciId",
                    alan(doc, "hedefUid")
            );

            startActivity(i);
        });

        Button reddet = buton("Şikâyeti Reddet", GRI);
        Button ceza = buton("Ceza Ver • Süre Seç", KIRMIZI);

        c.addView(reddet);
        c.addView(ceza);

        reddet.setOnClickListener(v ->
                sikayetKarariPenceresi(doc, false)
        );

        ceza.setOnClickListener(v ->
                sikayetKarariPenceresi(doc, true)
        );
    }

    private void sikayetKanitlariniAc(String sikayetId) {
        db.collection("sikayetler")
                .document(sikayetId)
                .collection("ekler")
                .orderBy("sira")
                .limit(3)
                .get()
                .addOnSuccessListener(sonuc -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (sonuc.isEmpty()) {
                        bildir(
                                "Bu şikâyete ekran görüntüsü eklenmemiş."
                        );
                        return;
                    }

                    ScrollView scroll = new ScrollView(this);
                    LinearLayout kutu = new LinearLayout(this);

                    kutu.setOrientation(LinearLayout.VERTICAL);
                    kutu.setPadding(
                            dp(10), dp(10), dp(10), dp(10)
                    );

                    scroll.addView(kutu);

                    int sayac = 0;

                    for (DocumentSnapshot ek : sonuc.getDocuments()) {
                        Blob blob = ek.getBlob("gorsel");

                        if (blob == null) {
                            continue;
                        }

                        byte[] veri = blob.toBytes();

                        Bitmap bmp = BitmapFactory.decodeByteArray(
                                veri,
                                0,
                                veri.length
                        );

                        if (bmp == null) {
                            continue;
                        }

                        sayac++;
                        final int numara = sayac;

                        TextView baslik = yazi(
                                "Kanıt " + numara,
                                14, KOYU, true
                        );

                        kutu.addView(baslik);

                        ImageView foto = new ImageView(this);
                        foto.setImageBitmap(bmp);
                        foto.setAdjustViewBounds(true);
                        foto.setScaleType(
                                ImageView.ScaleType.FIT_CENTER
                        );
                        foto.setBackgroundColor(0xFFF5F5F5);

                        LinearLayout.LayoutParams p =
                                new LinearLayout.LayoutParams(
                                        -1, dp(290)
                                );

                        p.bottomMargin = dp(12);
                        kutu.addView(foto, p);

                        foto.setOnClickListener(v -> {
                            ImageView buyuk = new ImageView(this);
                            buyuk.setImageBitmap(bmp);
                            buyuk.setAdjustViewBounds(true);
                            buyuk.setScaleType(
                                    ImageView.ScaleType.FIT_CENTER
                            );

                            ScrollView tekFoto = new ScrollView(this);
                            tekFoto.addView(buyuk);

                            new AlertDialog.Builder(this)
                                    .setTitle("Kanıt " + numara)
                                    .setView(tekFoto)
                                    .setPositiveButton(
                                            "Kapat",
                                            null
                                    )
                                    .show();
                        });
                    }

                    if (sayac == 0) {
                        bildir("Görseller okunamadı.");
                        return;
                    }

                    new AlertDialog.Builder(this)
                            .setTitle("📷 Şikâyet Kanıtları")
                            .setView(scroll)
                            .setPositiveButton("Kapat", null)
                            .show();
                })
                .addOnFailureListener(e ->
                        bildir(
                                "Görseller yüklenemedi: "
                                        + e.getMessage()
                        )
                );
    }

    private void sikayetKarariPenceresi(
            DocumentSnapshot sikayet,
            boolean cezaVer
    ) {
        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        holder.setPadding(dp(18), dp(5), dp(18), dp(5));

        RadioGroup radio = new RadioGroup(this);
        final int[] radioId = new int[4];

        final String[] secenek = {
                "30 gün",
                "60 gün",
                "90 gün",
                "Kalıcı ban"
        };

        if (cezaVer) {
            holder.addView(
                    yazi(
                            "Uygulanacak cezayı seç:",
                            15, KOYU, true
                    )
            );

            for (int i = 0; i < secenek.length; i++) {
                RadioButton b = new RadioButton(this);

                radioId[i] = android.view.View.generateViewId();
                b.setId(radioId[i]);
                b.setText(secenek[i]);

                radio.addView(b);
            }

            holder.addView(radio);
        }

        EditText gerekce = gerekceKutusu(
                "Karar gerekçesi (10–1000 karakter)"
        );

        holder.addView(
                gerekce,
                new LinearLayout.LayoutParams(-1, -2)
        );

        ScrollView scroll = new ScrollView(this);
        scroll.addView(holder);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(
                        cezaVer ? "Ceza Ver" : "Şikâyeti Reddet"
                )
                .setView(scroll)
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Kararı Kaydet", null)
                .create();

        dialog.setOnShowListener(v ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(x -> {
                            String neden = gerekce.getText()
                                    .toString()
                                    .trim();

                            if (neden.length() < 10 || neden.length() > 1000) {
                                gerekce.setError("10–1000 karakter yaz.");
                                return;
                            }

                            int gun = 0;

                            if (cezaVer) {
                                int id = radio.getCheckedRadioButtonId();
                                int idx = -1;

                                for (int i = 0; i < radioId.length; i++) {
                                    if (radioId[i] == id) {
                                        idx = i;
                                        break;
                                    }
                                }

                                if (idx < 0) {
                                    bildir("Ceza süresini seç.");
                                    return;
                                }

                                gun = idx == 0
                                        ? 30
                                        : idx == 1
                                          ? 60
                                          : idx == 2
                                            ? 90
                                            : 0;
                            }

                            final int secilenGun = gun;

                            String uyari = cezaVer
                                    ? (gun == 0
                                       ? "Kalıcı ban uygulanacak."
                                       : gun + " gün süreli ceza uygulanacak.")
                                    : "Şikâyet ceza verilmeden kapatılacak.";

                            new AlertDialog.Builder(this)
                                    .setTitle("Son Onay")
                                    .setMessage(
                                            uyari
                                                    + "\n\nKarar gerekçesi:\n"
                                                    + neden
                                    )
                                    .setNegativeButton("Geri", null)
                                    .setPositiveButton("Onayla", (d, w) -> {
                                        Button save = dialog.getButton(
                                                AlertDialog.BUTTON_POSITIVE
                                        );

                                        save.setEnabled(false);

                                        sikayetKarariniKaydet(
                                                sikayet,
                                                cezaVer,
                                                secilenGun,
                                                neden,
                                                dialog,
                                                save
                                        );
                                    })
                                    .show();
                        })
        );

        dialog.show();
    }

    private void sikayetKarariniKaydet(
            DocumentSnapshot sikayet,
            boolean cezaVer,
            int gun,
            String gerekce,
            AlertDialog dialog,
            Button save
    ) {
        String hedefUid = alan(sikayet, "hedefUid");

        DocumentReference reportRef = db.collection("sikayetler")
                .document(sikayet.getId());

        DocumentReference banRef = db.collection("cezalar")
                .document(hedefUid);

        db.runTransaction(tx -> {
            DocumentSnapshot report = tx.get(reportRef);

            DocumentSnapshot eskiBan = cezaVer
                    ? tx.get(banRef)
                    : null;

            if (!"beklemede".equals(alan(report, "durum"))) {
                throw hata(
                        "Bu şikâyet daha önce sonuçlandırılmış."
                );
            }

            Map<String, Object> karar = new HashMap<>();
            karar.put(
                    "durum",
                    cezaVer ? "ceza" : "reddedildi"
            );
            karar.put("kararGerekcesi", gerekce);
            karar.put("kararVerenUid", adminUid);
            karar.put(
                    "kararZamani",
                    FieldValue.serverTimestamp()
            );

            if (cezaVer) {
                long sayi = tamSayi(eskiBan, "cezaSayisi") + 1;

                if (sayi > 100000) {
                    throw hata("Ceza sayısı geçersiz.");
                }

                Map<String, Object> ban = new HashMap<>();
                ban.put("cezaSayisi", sayi);
                ban.put("kaliciBan", gun == 0);
                ban.put("cezaGun", gun);

                ban.put(
                        "bitis",
                        gun == 0
                                ? null
                                : new Timestamp(
                                new Date(
                                        System.currentTimeMillis()
                                        + gun * 86400000L
                                )
                        )
                );

                ban.put("sonSikayetId", sikayet.getId());
                ban.put("sonGerekce", gerekce);
                ban.put(
                        "sonKararZamani",
                        FieldValue.serverTimestamp()
                );

                tx.set(banRef, ban);

                karar.put("cezaSirasi", sayi);
                karar.put("cezaGun", gun);
            }

            tx.update(reportRef, karar);
            return null;

        }).addOnSuccessListener(z -> {
            dialog.dismiss();

            bildir(
                    cezaVer
                            ? "Ceza uygulandı."
                            : "Şikâyet reddedildi."
            );

        }).addOnFailureListener(e -> {
            save.setEnabled(true);
            bildir(
                    "Karar kaydedilemedi: " + e.getMessage()
            );
        });
    }

    // =========================================
    // CEZA ITIRAZLARI
    // =========================================

    private void itirazKarti(DocumentSnapshot doc) {
        LinearLayout c = kart();

        c.addView(
                yazi("⚖ Ceza İtirazı", 18, KOYU, true)
        );

        TextView detay = yazi(
                "İtiraz eden: " + alan(doc, "uid")
                        + "\nŞikâyet ID: " + alan(doc, "sikayetId")
                        + "\nTarih: " + tarih(doc, "zaman")
                        + "\n\nİtiraz:\n" + alan(doc, "aciklama"),
                13, KOYU, false
        );

        detay.setPadding(0, dp(8), 0, dp(10));
        c.addView(detay);

        TextView banInfo = yazi(
                "Ceza bilgisi yükleniyor...",
                13, KIRMIZI, true
        );

        c.addView(banInfo);

        db.collection("cezalar")
                .document(alan(doc, "uid"))
                .get()
                .addOnSuccessListener(ban -> {
                    if (!ban.exists()) {
                        banInfo.setText(
                                "Ceza kaydı bulunamadı."
                        );
                        return;
                    }

                    int gun = (int) tamSayi(ban, "cezaGun");

                    banInfo.setText(
                            "Ceza: "
                                    + (Boolean.TRUE.equals(
                                    ban.getBoolean("kaliciBan")
                            )
                                    ? "Kalıcı ban"
                                    : gun + " gün")
                                    + "\nGerekçe: "
                                    + alan(ban, "sonGerekce")
                                    + "\nBitiş: "
                                    + tarih(ban, "bitis")
                    );
                });

        Button kabul = buton(
                "✅ İtirazı Kabul Et • Cezayı Kaldır",
                MOR
        );

        Button ret = buton(
                "❌ İtirazı Reddet",
                GRI
        );

        c.addView(kabul);
        c.addView(ret);

        kabul.setOnClickListener(v ->
                itirazKarariPenceresi(doc, true)
        );

        ret.setOnClickListener(v ->
                itirazKarariPenceresi(doc, false)
        );
    }

    private void itirazKarariPenceresi(
            DocumentSnapshot doc,
            boolean kabul
    ) {
        EditText cevap = gerekceKutusu(
                "İtiraz kararı ve açıklama (10–1000 karakter)"
        );

        LinearLayout holder = new LinearLayout(this);
        holder.setPadding(dp(16), 0, dp(16), 0);

        holder.addView(
                cevap,
                new LinearLayout.LayoutParams(-1, -2)
        );

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(
                        kabul
                                ? "İtirazı Kabul Et"
                                : "İtirazı Reddet"
                )
                .setMessage(
                        kabul
                                ? "Kabul edersen bu itiraza ait mevcut ceza kaldırılacak."
                                : "İtiraz reddedilecek ve mevcut ceza devam edecek."
                )
                .setView(holder)
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Kararı Kaydet", null)
                .create();

        dialog.setOnShowListener(v ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(x -> {
                            String gerekce = cevap.getText()
                                    .toString()
                                    .trim();

                            if (gerekce.length() < 10 || gerekce.length() > 1000) {
                                cevap.setError("10–1000 karakter yaz.");
                                return;
                            }

                            Button save = dialog.getButton(
                                    AlertDialog.BUTTON_POSITIVE
                            );

                            save.setEnabled(false);

                            itirazKarariniKaydet(
                                    doc,
                                    kabul,
                                    gerekce,
                                    dialog,
                                    save
                            );
                        })
        );

        dialog.show();
    }

    private void itirazKarariniKaydet(
            DocumentSnapshot itiraz,
            boolean kabul,
            String gerekce,
            AlertDialog dialog,
            Button save
    ) {
        DocumentReference itirazRef = db
                .collection("cezaItirazlari")
                .document(itiraz.getId());

        DocumentReference banRef = db
                .collection("cezalar")
                .document(alan(itiraz, "uid"));

        db.runTransaction(tx -> {
            DocumentSnapshot old = tx.get(itirazRef);

            DocumentSnapshot ban = kabul
                    ? tx.get(banRef)
                    : null;

            if (!"beklemede".equals(alan(old, "durum"))) {
                throw hata(
                        "Bu itiraz zaten sonuçlandırılmış."
                );
            }

            if (kabul) {
                if (!ban.exists()
                        || !alan(ban, "sonSikayetId")
                        .equals(alan(old, "sikayetId"))) {

                    throw hata(
                            "Ceza değişmiş; eski itirazla yeni ceza kaldırılamaz."
                    );
                }

                long sayi = tamSayi(ban, "cezaSayisi");

                if (sayi < 1) {
                    throw hata("Ceza kaydı tutarsız.");
                }

                Map<String, Object> updateBan = new HashMap<>();

                updateBan.put(
                        "cezaSayisi",
                        sayi - 1
                );

                updateBan.put("kaliciBan", false);

                updateBan.put(
                        "bitis",
                        FieldValue.serverTimestamp()
                );

                updateBan.put("cezaGun", 0);
                updateBan.put("itirazlaKaldirildi", true);
                updateBan.put("itirazId", itiraz.getId());

                updateBan.put(
                        "itirazKararZamani",
                        FieldValue.serverTimestamp()
                );

                tx.update(banRef, updateBan);
            }

            Map<String, Object> update = new HashMap<>();

            update.put(
                    "durum",
                    kabul ? "kabul" : "red"
            );

            update.put("cevap", gerekce);
            update.put("adminUid", adminUid);

            update.put(
                    "kararZamani",
                    FieldValue.serverTimestamp()
            );

            tx.update(itirazRef, update);
            return null;

        }).addOnSuccessListener(v -> {
            dialog.dismiss();

            bildir(
                    kabul
                            ? "İtiraz kabul edildi, ceza kaldırıldı."
                            : "İtiraz reddedildi."
            );

        }).addOnFailureListener(e -> {
            save.setEnabled(true);

            bildir(
                    "İtiraz kararı kaydedilemedi: "
                            + e.getMessage()
            );
        });
    }

    @Override
    protected void onDestroy() {
        if (dinleyici != null) {
            dinleyici.remove();
        }

        super.onDestroy();
    }
}