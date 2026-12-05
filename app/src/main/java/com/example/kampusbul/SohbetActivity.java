package com.example.kampusbul;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SohbetActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;
    private static final int KIRMIZI = 0xFFB42336;

    private FirebaseFirestore db;
    private DocumentReference sohbetRef;
    private DocumentReference teslimRef;

    private String sohbetId = "";
    private String benimUid = "";
    private String digerUid = "";
    private String esyaAdi = "Eşya İlanı";

    private boolean sohbetHazir = false;
    private boolean ekranAktif = false;
    private boolean qrTamamlandi = false;
    private boolean ilanKapali = false;
    private boolean qrAciliyor = false;
    private boolean mesajGonderiliyor = false;

    private int ekranSurumu = 0;
    private int qrSurumu = 0;

    private String ilanId = "";
    private String kayipIlanId = "";
    private String bulunanIlanId = "";

    private Button btnQrDegerlendir;
    private Button btnProfil;

    private ListenerRegistration qrIlanDinleyici;

    private DocumentSnapshot benimAramaIstegim;
    private DocumentSnapshot qrIlan;

    private TextView tvSohbetBaslik;
    private TextView tvAramaDurumu;
    private TextView tvTeslimatDurumu;

    private EditText etMesaj;

    private Button btnMesajGonder;
    private Button btnAramaIstegi;
    private Button btnAramaKabul;
    private Button btnAramaReddet;
    private Button btnTelefonlaAra;
    private Button btnIzniGeriCek;

    private Button btnTeslimat;
    private Button btnSikayet;
    private Button btnQr;
    private Button btnDegerlendir;

    private LinearLayout layoutMesajlar;
    private LinearLayout panelArama;

    private ScrollView scrollMesajlar;

    private ListenerRegistration mesajDinleyici;
    private ListenerRegistration aramaDinleyici;
    private ListenerRegistration teslimDinleyici;

    private DocumentSnapshot aktifAramaIstegi;
    private DocumentSnapshot teslimDurumu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_sohbet);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            bilgi("Sohbet için giriş yapmalısın.");
            finish();
            return;
        }

        benimUid = user.getUid();

        // BILDIRIM GUVENLIGI
        // Baska hesaba ait eski bildirimlerden sohbet acilmasin.

        String bildirimAliciUid =
                getIntent().getStringExtra("bildirimAliciUid");

        if (bildirimAliciUid != null
                && !benimUid.equals(bildirimAliciUid)) {

            bilgi("Bu bildirim mevcut hesabına ait değil.");
            finish();
            return;
        }

        sohbetId = getIntent().getStringExtra("sohbetId");

        if (!gecerliId(sohbetId)) {
            bilgi("Sohbet kimliği bulunamadı.");
            finish();
            return;
        }

        String gelenAdi =
                getIntent().getStringExtra("esyaAdi");

        if (gelenAdi != null
                && !gelenAdi.trim().isEmpty()) {

            esyaAdi = gelenAdi.trim();
        }

        db = FirebaseFirestore.getInstance();

        sohbetRef = db.collection("sohbetler")
                .document(sohbetId);

        teslimRef = sohbetRef.collection("teslimat")
                .document("durum");

        // XML BILESENLERI

        tvSohbetBaslik = findViewById(R.id.tvSohbetBaslik);
        tvAramaDurumu = findViewById(R.id.tvAramaDurumu);

        etMesaj = findViewById(R.id.etMesaj);

        btnMesajGonder = findViewById(R.id.btnMesajGonder);
        btnAramaIstegi = findViewById(R.id.btnAramaIstegi);
        btnAramaKabul = findViewById(R.id.btnAramaKabul);
        btnAramaReddet = findViewById(R.id.btnAramaReddet);
        btnTelefonlaAra = findViewById(R.id.btnTelefonlaAra);
        btnIzniGeriCek = findViewById(R.id.btnIzniGeriCek);

        layoutMesajlar = findViewById(R.id.layoutMesajlar);
        panelArama = findViewById(R.id.panelArama);
        scrollMesajlar = findViewById(R.id.scrollMesajlar);

        tvSohbetBaslik.setText(
                "💬 " + esyaAdi + "  ›");

        tvSohbetBaslik.setOnClickListener(
                v -> profiliAc());

        ekButonlariOlustur();

        btnMesajGonder.setEnabled(false);
        btnAramaIstegi.setEnabled(false);
        btnTeslimat.setEnabled(false);
        btnSikayet.setEnabled(false);
        btnQr.setEnabled(false);

        btnMesajGonder.setOnClickListener(
                v -> mesajGonder());

        btnAramaIstegi.setOnClickListener(
                v -> aramaIstegiGonder());

        btnAramaKabul.setOnClickListener(
                v -> aramaIstegiKabulEt());

        btnAramaReddet.setOnClickListener(
                v -> aramaIstegiReddet());

        btnTelefonlaAra.setOnClickListener(
                v -> telefonlaAra());

        btnIzniGeriCek.setOnClickListener(
                v -> aramaIzniGeriCek());

        aramaEkraniniGuncelle(null, null);
    }

    @Override
    protected void onStart() {

        super.onStart();

        ekranAktif = true;

        if (sohbetRef != null) {
            sohbetiDogrula();
        }
    }

    @Override
    protected void onStop() {

        ekranAktif = false;
        sohbetHazir = false;

        ekranSurumu++;
        qrSurumu++;

        dinleyicileriTemizle();

        super.onStop();
    }

    // =====================================
    // YARDIMCI METOTLAR
    // =====================================

    private boolean oturumGecerli() {

        FirebaseUser u =
                FirebaseAuth.getInstance().getCurrentUser();

        return ekranAktif
                && !isFinishing()
                && !isDestroyed()
                && u != null
                && benimUid.equals(u.getUid());
    }

    private boolean islemGecerli() {
        return sohbetHazir && oturumGecerli();
    }

    private boolean gecerliId(String s) {

        return s != null
                && !s.trim().isEmpty()
                && !s.contains("/");
    }

    private int dp(int n) {

        return (int) (
                n * getResources()
                        .getDisplayMetrics().density + 0.5f);
    }

    private void bilgi(String msg) {

        if (isFinishing() || isDestroyed()) return;

        Toast.makeText(
                this, msg, Toast.LENGTH_LONG).show();
    }

    private String alan(
            DocumentSnapshot doc, String field) {

        if (doc == null || !doc.exists()) {
            return "";
        }

        Object s = doc.get(field);

        return s instanceof String
                ? ((String) s).trim() : "";
    }

    private TextView metin(
            String s, int size,
            int color, boolean bold) {

        TextView t = new TextView(this);

        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);

        if (bold) {
            t.setTypeface(
                    Typeface.DEFAULT, Typeface.BOLD);
        }

        return t;
    }

    private Button buton(String s, int color) {

        Button b = new Button(this);

        b.setAllCaps(false);
        b.setText(s);
        b.setTextColor(Color.WHITE);

        b.setBackgroundTintList(
                ColorStateList.valueOf(color));

        return b;
    }

    private FirebaseFirestoreException hata(String s) {

        return new FirebaseFirestoreException(
                s,
                FirebaseFirestoreException.Code.ABORTED);
    }

    // =====================================
    // PROFIL, TESLIMAT VE SIKAYET BUTONLARI
    // =====================================

    private void ekButonlariOlustur() {

        View rootView =
                ((android.view.ViewGroup)
                        findViewById(android.R.id.content))
                        .getChildAt(0);

        LinearLayout root;

        if (rootView instanceof LinearLayout) {

            root = (LinearLayout) rootView;

        } else {

            android.view.ViewGroup content =
                    findViewById(android.R.id.content);

            if (rootView == null) {

                throw new IllegalStateException(
                        "Sohbet ekranı bulunamadı.");
            }

            content.removeView(rootView);

            root = new LinearLayout(this);

            root.setOrientation(LinearLayout.VERTICAL);

            content.addView(root,
                    new android.view.ViewGroup.LayoutParams(
                            -1, -1));

            root.addView(rootView,
                    new LinearLayout.LayoutParams(
                            -1, 0, 1f));
        }

        LinearLayout alan = new LinearLayout(this);

        alan.setOrientation(LinearLayout.VERTICAL);

        alan.setPadding(dp(10), dp(8), dp(10), dp(8));

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(12));

        alan.setBackground(bg);

        LinearLayout.LayoutParams alanParams =
                new LinearLayout.LayoutParams(-1, -2);

        alanParams.topMargin = dp(7);

        root.addView(
                alan,
                Math.min(1, root.getChildCount()),
                alanParams);

        // KULLANICI PROFILI

        btnProfil = buton(
                "👤 Kullanıcının Profilini Gör", MOR);

        alan.addView(btnProfil,
                new LinearLayout.LayoutParams(-1, -2));

        btnProfil.setOnClickListener(v -> profiliAc());

        btnProfil.setEnabled(false);

        // TESLIMAT DURUMU

        tvTeslimatDurumu = metin(
                "📦 Teslimat: Henüz bildirilmedi",
                13, KOYU, true);

        alan.addView(tvTeslimatDurumu);

        LinearLayout satir = new LinearLayout(this);

        satir.setOrientation(LinearLayout.HORIZONTAL);

        alan.addView(satir);


        btnTeslimat = buton("📦 Teslimat", MOR);
        btnSikayet = buton("⚠ Şikâyet Et", KIRMIZI);
        btnQr = buton("QR Teslim", 0xFF16803C);

        for (Button b : new Button[]{
                btnTeslimat, btnSikayet, btnQr}) {

            b.setTextSize(12);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setPadding(dp(4), 0, dp(4), 0);
            b.setGravity(Gravity.CENTER);
            b.setMaxLines(2);
        }

        satir.addView(btnTeslimat,
                new LinearLayout.LayoutParams(
                        0, dp(48), 1f));

        satir.addView(btnSikayet,
                new LinearLayout.LayoutParams(
                        0, dp(48), 1f));

        satir.addView(btnQr,
                new LinearLayout.LayoutParams(
                        0, dp(48), 1f));


        btnDegerlendir = buton(
                "⭐ Teslimatı Değerlendir", MOR);

        btnDegerlendir.setVisibility(View.GONE);

        alan.addView(btnDegerlendir,
                new LinearLayout.LayoutParams(-1, dp(45)));

        btnTeslimat.setOnClickListener(
                v -> teslimatSecenekleri());

        btnSikayet.setOnClickListener(
                v -> sikayetFormunuAc(false));

        btnQr.setOnClickListener(
                v -> qrTesliminiAc());

        // QR SONRASI DEGERLENDIRME

        btnQrDegerlendir = buton(
                "⭐ QR Teslimini Değerlendir", MOR);

        btnQrDegerlendir.setVisibility(View.GONE);

        alan.addView(btnQrDegerlendir,
                new LinearLayout.LayoutParams(-1, -2));

        btnDegerlendir.setOnClickListener(
                v -> puanlamaPenceresi());
    }

    // =====================================
    // SOHBET KATILIMCILARINI DOGRULA
    // =====================================

    private void sohbetiDogrula() {

        final int surum = ++ekranSurumu;

        sohbetHazir = false;

        btnMesajGonder.setEnabled(false);
        btnAramaIstegi.setEnabled(false);
        btnTeslimat.setEnabled(false);
        btnQr.setEnabled(false);
        btnSikayet.setEnabled(false);
        btnProfil.setEnabled(false);

        btnDegerlendir.setVisibility(View.GONE);
        btnQrDegerlendir.setVisibility(View.GONE);

        aramaEkraniniGuncelle(null, null);

        sohbetRef.get(Source.SERVER)

                .addOnSuccessListener(doc -> {

                    if (!oturumGecerli()
                            || surum != ekranSurumu) {
                        return;
                    }

                    if (!doc.exists()) {
                        bilgi("Sohbet bulunamadı.");
                        finish();
                        return;
                    }

                    Object obj = doc.get("katilimcilar");

                    if (!(obj instanceof List)) {
                        bilgi("Sohbet katılımcıları eksik.");
                        finish();
                        return;
                    }

                    List<?> kisiler = (List<?>) obj;

                    if (kisiler.size() != 2
                            || !kisiler.contains(benimUid)
                            || !(kisiler.get(0) instanceof String)
                            || !(kisiler.get(1) instanceof String)
                            || kisiler.get(0).equals(kisiler.get(1))) {

                        bilgi("Bu sohbete erişim iznin yok.");
                        finish();
                        return;
                    }

                    digerUid =
                            benimUid.equals(kisiler.get(0))
                                    ? (String) kisiler.get(1)
                                    : (String) kisiler.get(0);

                    String kayitAdi = alan(doc, "esyaAdi");

                    if (!kayitAdi.isEmpty()) {
                        esyaAdi = kayitAdi;
                    }

                    tvSohbetBaslik.setText(
                            "💬 " + esyaAdi + "  • Profil ›");

                    ilanId = alan(doc, "ilanId");

                    kayipIlanId =
                            alan(doc, "kayipIlanId");

                    bulunanIlanId =
                            alan(doc, "bulunanIlanId");

                    sohbetHazir = true;

                    btnMesajGonder.setEnabled(
                            !mesajGonderiliyor);

                    btnAramaIstegi.setEnabled(true);
                    btnTeslimat.setEnabled(true);
                    btnSikayet.setEnabled(true);
                    btnQr.setEnabled(true);
                    btnProfil.setEnabled(true);

                    mesajlariDinle();
                    aramaIstekleriniDinle();
                    teslimatiDinle();
                    qrIlaniniDinle();
                })

                .addOnFailureListener(e -> {

                    if (!oturumGecerli()
                            || surum != ekranSurumu) {
                        return;
                    }

                    bilgi("Sohbet açılamadı: "
                            + e.getMessage());

                    finish();
                });
    }

    // KARSIDAKI KULLANICININ PROFILI

    private void profiliAc() {

        if (!islemGecerli()) {
            return;
        }

        Intent i = new Intent(
                this, KullaniciProfilActivity.class);

        i.putExtra("kullaniciId", digerUid);
        i.putExtra("hedefUid", digerUid);
        i.putExtra("sohbetId", sohbetId);

        startActivity(i);
    }

    // =====================================
    // MESAJLASMA
    // =====================================

    private boolean gizliSikayetMesaji(
            DocumentSnapshot doc) {

        String olay = alan(doc, "olay");

        if ("teslim_sorun".equals(olay)) {
            return true;
        }

        if (!"sistem".equals(alan(doc, "tip"))) {
            return false;
        }

        String s = alan(doc, "metin")
                .toLowerCase(new Locale("tr", "TR"));

        return s.contains("şikâyet bildirildi")
                || s.contains("şikayet bildirildi")
                || s.contains("teslimat sorunu bildirildi");
    }

    private void mesajlariDinle() {

        if (mesajDinleyici != null) {
            mesajDinleyici.remove();
        }

        mesajDinleyici = sohbetRef

                .collection("mesajlar")

                .orderBy(
                        "olusturmaZamani",
                        Query.Direction.ASCENDING)

                .limitToLast(150)

                .addSnapshotListener((sonuc, e) -> {

                    if (!islemGecerli()) return;

                    if (e != null) {

                        bilgi("Mesajlar yüklenemedi: "
                                + e.getMessage());

                        return;
                    }

                    if (sonuc == null) return;

                    layoutMesajlar.removeAllViews();

                    int gorunen = 0;
                    String sonId = "";

                    for (DocumentSnapshot doc :
                            sonuc.getDocuments()) {

                        if (gizliSikayetMesaji(doc)) {
                            continue;
                        }

                        if (alan(doc, "metin").isEmpty()) {
                            continue;
                        }

                        mesajBalonuEkle(doc);

                        sonId = doc.getId();

                        gorunen++;
                    }

                    if (gorunen == 0) {

                        TextView bos = metin(
                                "Henüz mesaj yok. "
                                        + "İlk mesajı sen gönder! ",
                                14, GRI, false);

                        bos.setGravity(Gravity.CENTER);

                        bos.setPadding(
                                dp(12), dp(35),
                                dp(12), dp(35));

                        layoutMesajlar.addView(bos);
                    }

                    // MESAJ BILDIRIMLERINI OKUNDU YAP

                    if (!sonId.isEmpty()) {

                        getSharedPreferences(
                                "KampusBulOkunanMesajlar",
                                MODE_PRIVATE)

                                .edit()

                                .putString(
                                        "okundu_"
                                                + benimUid
                                                + "_"
                                                + sohbetId,
                                        sonId)

                                .apply();
                    }

                    scrollMesajlar.post(() ->

                            scrollMesajlar.fullScroll(
                                    View.FOCUS_DOWN));
                });
    }

    private void mesajBalonuEkle(
            DocumentSnapshot doc) {

        String gonderen = alan(doc, "gonderenId");

        String yazi = alan(doc, "metin");

        boolean benim = benimUid.equals(gonderen);

        boolean sistem =
                "sistem".equals(alan(doc, "tip"));

        LinearLayout dis = new LinearLayout(this);

        dis.setOrientation(LinearLayout.VERTICAL);

        dis.setGravity(
                sistem
                        ? Gravity.CENTER
                        : benim ? Gravity.END : Gravity.START);

        LinearLayout.LayoutParams disP =
                new LinearLayout.LayoutParams(-1, -2);

        disP.bottomMargin = dp(11);

        layoutMesajlar.addView(dis, disP);

        TextView balon = metin(
                yazi,
                14,
                benim && !sistem ? Color.WHITE : KOYU,
                false);

        balon.setPadding(
                dp(14), dp(11), dp(14), dp(11));

        balon.setMaxWidth(
                getResources()
                        .getDisplayMetrics().widthPixels
                        - dp(92));

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(
                sistem
                        ? 0xFFEEEAF7
                        : benim ? MOR : 0xFFEFE8FF);

        bg.setCornerRadius(dp(15));

        balon.setBackground(bg);

        dis.addView(balon);

        Date tarih = doc.getDate("olusturmaZamani");

        if (tarih != null) {

            TextView saat = metin(
                    new SimpleDateFormat(
                            "HH:mm",
                            new Locale("tr", "TR"))
                            .format(tarih),
                    11, GRI, false);

            saat.setPadding(
                    dp(4), dp(3), dp(4), 0);

            dis.addView(saat);
        }
    }

    // =====================================
    // MESAJ GONDER VE OTOMATIK BILDIRIM
    // =====================================

    private void mesajGonder() {

        if (!islemGecerli() || mesajGonderiliyor) {
            return;
        }

        String s = etMesaj.getText()
                .toString().trim();

        if (s.isEmpty()) return;

        if (s.length() > 1000) {

            etMesaj.setError(
                    "Mesaj en fazla 1000 karakter olabilir.");

            return;
        }

        mesajGonderiliyor = true;

        btnMesajGonder.setEnabled(false);

        final String gonderenUid = benimUid;
        final String aktifSohbetId = sohbetId;

        Map<String, Object> veri = new HashMap<>();

        veri.put("gonderenId", benimUid);
        veri.put("metin", s);

        veri.put(
                "olusturmaZamani",
                FieldValue.serverTimestamp());

        sohbetRef.collection("mesajlar")

                .add(veri)

                .addOnSuccessListener(ref -> {

                    mesajGonderiliyor = false;

                    // KAMPUSBUL OTOMATIK BILDIRIM
                    // Mesaj basariyla kaydedildikten sonra
                    // Cloudflare sunucusuna bildirim istegi gonder.

                    try {

                        KampusBildirimApi.mesajBildir(
                                gonderenUid,
                                aktifSohbetId,
                                ref.getId()
                        );

                    } catch (Exception ignored) {

                        // Bildirim hatasi normal
                        // mesajlasmayi etkilemesin.
                    }

                    if (etMesaj.getText()
                            .toString().trim().equals(s)) {

                        etMesaj.setText("");
                    }

                    btnMesajGonder.setEnabled(sohbetHazir);
                })

                .addOnFailureListener(e -> {

                    mesajGonderiliyor = false;

                    btnMesajGonder.setEnabled(sohbetHazir);

                    bilgi("Mesaj gönderilemedi: "
                            + e.getMessage());
                });
    }

    // =====================================
    // TESLIMAT DURUMU
    // =====================================

    private void teslimatiDinle() {

        if (teslimDinleyici != null) {
            teslimDinleyici.remove();
        }

        teslimDinleyici = teslimRef.addSnapshotListener(

                MetadataChanges.INCLUDE,

                (doc, e) -> {

                    if (!islemGecerli()) return;

                    if (e != null) {

                        if (!qrTamamlandi) {

                            tvTeslimatDurumu.setText(
                                    "Teslimat durumu okunamadı.");
                        }

                        return;
                    }

                    if (doc == null
                            || doc.getMetadata().isFromCache()
                            || doc.getMetadata()
                            .hasPendingWrites()) {

                        return;
                    }

                    teslimDurumu = doc;

                    teslimatEkraniniGuncelle();
                });
    }

    private void teslimatEkraniniGuncelle() {

        if (!islemGecerli()) return;

        String durum = alan(teslimDurumu, "durum");

        btnQr.setEnabled(
                !qrTamamlandi
                        && !ilanKapali
                        && !qrAciliyor);

        btnTeslimat.setEnabled(
                !qrTamamlandi && !ilanKapali);

        btnQr.setText(
                qrTamamlandi
                        ? "✓ Teslim Edildi"
                        : "QR Teslim");

        tvTeslimatDurumu.setTextColor(KOYU);

        if (qrTamamlandi) {

            tvTeslimatDurumu.setText(
                    "✅ QR ile güvenli teslim tamamlandı. "
                            + "İki ilan kapatıldı.");

            tvTeslimatDurumu.setTextColor(0xFF16803C);

        } else if (ilanKapali) {

            tvTeslimatDurumu.setText(
                    "Bu ilan artık aktif değil.");

        } else if ("bekliyor".equals(durum)) {

            tvTeslimatDurumu.setText(
                    benimUid.equals(
                            alan(teslimDurumu, "bildirenUid"))

                            ? "📦 Karşı tarafın onayı bekleniyor."

                            : "📦 Karşı taraf teslimat bildirdi. "
                              + "Onayla veya sorun bildir.");

        } else if ("onaylandi".equals(durum)) {

            tvTeslimatDurumu.setText(
                    "✅ Teslimat iki tarafın onayıyla tamamlandı.");

        } else if ("sorun".equals(durum)) {

            tvTeslimatDurumu.setText(
                    "⚠ Teslimat onaylanmadı. "
                            + "Sorun yöneticilere bildirildi.");

        } else {

            tvTeslimatDurumu.setText(
                    "📦 Teslimat henüz gerçekleşmedi.");
        }

        if (!qrTamamlandi && "onaylandi".equals(durum)) {

            puanDurumunuKontrolEt();

        } else {

            btnDegerlendir.setVisibility(View.GONE);
        }
    }

    private String referansIlanId() {

        if (gecerliId(ilanId)) return ilanId;

        if (gecerliId(kayipIlanId)) return kayipIlanId;

        return gecerliId(bulunanIlanId)
                ? bulunanIlanId : "";
    }

    private boolean katilimci(String uid) {

        return benimUid.equals(uid)
                || digerUid.equals(uid);
    }

    // =====================================
    // QR TESLIM VE DEGERLENDIRME
    // =====================================

    private void qrIlaniniDinle() {

        if (qrIlanDinleyici != null) {
            qrIlanDinleyici.remove();
        }

        qrTamamlandi = false;
        ilanKapali = false;
        qrIlan = null;

        btnQrDegerlendir.setTag(new Object());

        btnQrDegerlendir.setVisibility(View.GONE);

        String id = referansIlanId();

        if (!gecerliId(id)) {

            teslimatEkraniniGuncelle();
            return;
        }

        qrIlanDinleyici = db.collection("ilanlar")

                .document(id)

                .addSnapshotListener(

                        MetadataChanges.INCLUDE,

                        (doc, e) -> {

                            if (!islemGecerli()
                                    || e != null
                                    || doc == null
                                    || doc.getMetadata().isFromCache()
                                    || doc.getMetadata()
                                    .hasPendingWrites()) {

                                return;
                            }

                            int surum = ++qrSurumu;

                            qrTamamlandi = false;

                            ilanKapali =
                                    !IlanDetayActivity.aktifMi(doc);

                            qrIlan = null;

                            btnQrDegerlendir.setTag(new Object());

                            btnQrDegerlendir.setVisibility(View.GONE);

                            teslimatEkraniniGuncelle();

                            String tid = alan(doc, "teslimId");

                            if (!"teslim_edildi".equals(
                                    alan(doc, "durum"))
                                    || !gecerliId(tid)) {

                                return;
                            }

                            db.collection("teslimler")

                                    .document(tid)

                                    .get(Source.SERVER)

                                    .addOnSuccessListener(t -> {

                                        if (!islemGecerli()
                                                || surum != qrSurumu) {

                                            return;
                                        }

                                        String k = alan(t, "kayipUid");
                                        String b = alan(t, "bulunanUid");

                                        String ki =
                                                alan(t, "kayipIlanId");

                                        String bi =
                                                alan(t, "bulunanIlanId");

                                        qrTamamlandi =

                                                t.exists()

                                                        && Boolean.TRUE.equals(
                                                        t.get("kullanildi"))

                                                        && katilimci(k)

                                                        && katilimci(b)

                                                        && !k.equals(b)

                                                        && (id.equals(ki)
                                                        || id.equals(bi))

                                                        && (kayipIlanId.isEmpty()
                                                        || kayipIlanId.equals(ki))

                                                        && (bulunanIlanId.isEmpty()
                                                        || bulunanIlanId.equals(bi));

                                        if (qrTamamlandi) {

                                            qrIlan = doc;

                                            QrDegerlendirme.bagla(
                                                    this,
                                                    btnQrDegerlendir,
                                                    doc,
                                                    digerUid);
                                        }

                                        teslimatEkraniniGuncelle();
                                    });
                        });
    }

    private static class QrEslesme {

        final DocumentSnapshot kayip;
        final DocumentSnapshot bulunan;
        final int puan;

        QrEslesme(
                DocumentSnapshot k,
                DocumentSnapshot b,
                int p) {

            kayip = k;
            bulunan = b;
            puan = p;
        }
    }

    private int eslesmePuani(
            DocumentSnapshot k,
            DocumentSnapshot b) {

        return EslesmeMotoru.puan(

                alan(k, "esyaAdi"),
                alan(k, "kategori"),
                alan(k, "renk"),
                alan(k, "konum"),
                alan(k, "tarih"),
                alan(k, "aciklama"),

                alan(b, "esyaAdi"),
                alan(b, "kategori"),
                alan(b, "renk"),
                alan(b, "konum"),
                alan(b, "tarih"),
                alan(b, "aciklama"),

                alan(k, "universite"),
                alan(k, "universiteId"),
                alan(k, "kampus"),

                alan(b, "universite"),
                alan(b, "universiteId"),
                alan(b, "kampus"));
    }

    // SOHBETTEN QR TESLIM EKRANINA GEC

    private void qrTesliminiAc() {

        if (!islemGecerli()
                || qrAciliyor
                || qrTamamlandi
                || ilanKapali) {

            return;
        }

        String id = referansIlanId();

        if (!gecerliId(id)) {

            bilgi(
                    "Teslim için Akıllı Eşleşmeler ekranını kullan.");

            startActivity(new Intent(
                    this, EslesmelerActivity.class));

            return;
        }

        qrAciliyor = true;

        btnQr.setEnabled(false);

        db.collection("ilanlar")

                .document(id)

                .get(Source.SERVER)

                .addOnSuccessListener(ana -> {

                    if (!islemGecerli()) {

                        qrIslemiBitti();
                        return;
                    }

                    String sahip =
                            alan(ana, "kullaniciId");

                    String tur = alan(ana, "tur");

                    if (!IlanDetayActivity.aktifMi(ana)
                            || !katilimci(sahip)
                            || (!"kayip".equals(tur)
                            && !"bulunan".equals(tur))) {

                        qrIslemiBitti();

                        bilgi("İlan QR teslimiyle uyumlu değil.");

                        return;
                    }

                    String karsi =
                            benimUid.equals(sahip)
                                    ? digerUid
                                    : benimUid;

                    db.collection("ilanlar")

                            .whereEqualTo("kullaniciId", karsi)

                            .get(Source.SERVER)

                            .addOnSuccessListener(sonuc -> {

                                qrIslemiBitti();

                                if (!islemGecerli()) return;

                                List<QrEslesme> adaylar =
                                        new ArrayList<>();

                                for (DocumentSnapshot d :
                                        sonuc.getDocuments()) {

                                    if (!IlanDetayActivity.aktifMi(d)) {
                                        continue;
                                    }

                                    DocumentSnapshot k;
                                    DocumentSnapshot b;

                                    if ("kayip".equals(tur)

                                            && "bulunan".equals(
                                            alan(d, "tur"))) {

                                        k = ana;
                                        b = d;

                                    } else if ("bulunan".equals(tur)

                                            && "kayip".equals(
                                            alan(d, "tur"))) {

                                        k = d;
                                        b = ana;

                                    } else {

                                        continue;
                                    }

                                    if (!kayipIlanId.isEmpty()

                                            && !kayipIlanId.equals(
                                            k.getId())) {

                                        continue;
                                    }

                                    if (!bulunanIlanId.isEmpty()

                                            && !bulunanIlanId.equals(
                                            b.getId())) {

                                        continue;
                                    }

                                    int p = eslesmePuani(k, b);

                                    if (p >= EslesmeMotoru.MIN_PUAN) {

                                        adaylar.add(
                                                new QrEslesme(k, b, p));
                                    }
                                }

                                adaylar.sort((a, b) ->
                                        Integer.compare(
                                                b.puan, a.puan));

                                if (adaylar.isEmpty()) {

                                    new AlertDialog.Builder(this)

                                            .setTitle("QR Teslim")

                                            .setMessage(
                                                    "Uygun iki aktif ilan bulunamadı.")

                                            .setPositiveButton(
                                                    "Akıllı Eşleşmeler",
                                                    (d, w) -> startActivity(
                                                            new Intent(
                                                                    this,
                                                                    EslesmelerActivity.class)))

                                            .setNegativeButton(
                                                    "Kapat", null)

                                            .show();

                                    return;
                                }

                                if (adaylar.size() == 1) {

                                    qrEkraninaGit(adaylar.get(0));

                                    return;
                                }

                                String[] secenek =
                                        new String[adaylar.size()];

                                for (int i = 0;
                                     i < adaylar.size(); i++) {

                                    QrEslesme e = adaylar.get(i);

                                    secenek[i] =
                                            "%" + e.puan
                                                    + " "
                                                    + alan(e.kayip, "esyaAdi")
                                                    + " / "
                                                    + alan(e.bulunan, "esyaAdi")
                                                    + "\n"
                                                    + alan(e.kayip, "tarih")
                                                    + " / "
                                                    + alan(e.bulunan, "tarih");
                                }

                                new AlertDialog.Builder(this)

                                        .setTitle(
                                                "Teslim Edilecek Eşyayı Seç")

                                        .setItems(
                                                secenek,
                                                (d, w) -> qrEkraninaGit(
                                                        adaylar.get(w)))

                                        .setNegativeButton(
                                                "Vazgeç", null)

                                        .show();
                            })

                            .addOnFailureListener(e -> {

                                qrIslemiBitti();

                                bilgi("Eşleşmeler okunamadı: "
                                        + e.getMessage());
                            });
                })

                .addOnFailureListener(e -> {

                    qrIslemiBitti();

                    bilgi("İlan doğrulanamadı: "
                            + e.getMessage());
                });
    }

    private void qrIslemiBitti() {

        qrAciliyor = false;

        if (btnQr != null) {

            btnQr.setEnabled(
                    sohbetHazir
                            && !qrTamamlandi
                            && !ilanKapali);
        }
    }

    private void qrEkraninaGit(QrEslesme e) {

        if (!islemGecerli()) return;

        String k = alan(e.kayip, "kullaniciId");

        String b = alan(e.bulunan, "kullaniciId");

        if (!katilimci(k)
                || !katilimci(b)
                || k.equals(b)) {

            bilgi("Geçersiz eşleşme.");
            return;
        }

        Intent i = new Intent(this, QrActivity.class);

        i.putExtra(
                "kayipIlanId", e.kayip.getId());

        i.putExtra(
                "bulunanIlanId", e.bulunan.getId());

        i.putExtra(
                "bulanMi", benimUid.equals(b));

        startActivity(i);
    }

    // =====================================
    // TESLIMAT SECENEKLERI
    // =====================================

    private void teslimatSecenekleri() {

        if (!islemGecerli()
                || qrTamamlandi
                || ilanKapali) {

            return;
        }

        String durum = alan(teslimDurumu, "durum");

        if ("onaylandi".equals(durum)) {

            new AlertDialog.Builder(this)

                    .setTitle("Teslimat Tamamlandı")

                    .setMessage(
                            "Teslimat onaylandı. "
                                    + "Artık değerlendirme yapabilirsin.")

                    .setPositiveButton("Tamam", null)

                    .show();

            return;
        }

        if ("sorun".equals(durum)) {

            new AlertDialog.Builder(this)

                    .setTitle("Teslimat Onaylanmadı")

                    .setMessage(
                            "Teslimat hakkında sorun bildirildi. "
                                    + "Bu işlem tamamlanmış sayılmıyor.")

                    .setPositiveButton("Tamam", null)

                    .show();

            return;
        }

        if ("bekliyor".equals(durum)) {

            if (benimUid.equals(
                    alan(teslimDurumu, "bildirenUid"))) {

                bilgi("Karşı tarafın onayı bekleniyor.");

                return;
            }

            new AlertDialog.Builder(this)

                    .setTitle("Teslimat Bildirimi")

                    .setMessage(
                            "Eşyayı gerçekten teslim aldıysan "
                                    + "onayla. Sorun varsa yöneticilere "
                                    + "özel şikâyet gönder.")

                    .setPositiveButton(
                            "✅ Teslimatı Onayla",
                            (d, w) -> teslimatiOnayla())

                    .setNegativeButton(
                            "⚠ Sorun Bildir",
                            (d, w) -> sikayetFormunuAc(true))

                    .setNeutralButton(
                            "Vazgeç", null)

                    .show();

            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Teslimat Yöntemi")

                .setItems(
                        new String[]{
                                "🔒 QR ile Güvenli Teslim",
                                "📦 Klasik Teslimat Bildirimi"
                        },

                        (d, w) -> {

                            if (w == 0) {

                                qrTesliminiAc();

                            } else {

                                klasikTeslimOnayi();
                            }
                        })

                .setNegativeButton("Vazgeç", null)

                .show();
    }

    private void klasikTeslimOnayi() {

        new AlertDialog.Builder(this)

                .setTitle("Teslimat Bildir")

                .setMessage(
                        "Eşyayı gerçekten teslim ettiğinde "
                                + "bildirim gönder. Karşı taraf "
                                + "onaylayana kadar tamamlanmaz. "
                                + "QR ile otomatik ilan kapatma "
                                + "ayrı yöntemdir.")

                .setPositiveButton(
                        "Teslimatı Bildir",
                        (d, w) -> teslimatBildir())

                .setNegativeButton("Vazgeç", null)

                .show();
    }

    private void teslimatBildir() {

        if (!islemGecerli()
                || qrTamamlandi
                || ilanKapali) {

            return;
        }

        teslimRef.get(Source.SERVER)

                .addOnSuccessListener(onceki -> {

                    if (!islemGecerli()
                            || qrTamamlandi
                            || ilanKapali) {

                        return;
                    }

                    String eskiDurum =
                            alan(onceki, "durum");

                    if ("bekliyor".equals(eskiDurum)
                            || "onaylandi".equals(eskiDurum)) {

                        bilgi(
                                "Bu sohbet için zaten açık "
                                        + "veya tamamlanmış teslimat var.");

                        return;
                    }

                    if ("sorun".equals(eskiDurum)) {

                        bilgi(
                                "Bu teslimatta sorun bildirildi. "
                                        + "Yeniden başlatmak için "
                                        + "önce sorun çözülmeli.");

                        return;
                    }

                    Map<String, Object> t = new HashMap<>();

                    t.put("durum", "bekliyor");

                    t.put("bildirenUid", benimUid);

                    t.put("onaylayanUid", "");

                    t.put(
                            "baslatmaZamani",
                            FieldValue.serverTimestamp());

                    t.put("sorunAciklamasi", "");

                    teslimRef.set(t)

                            .addOnSuccessListener(v ->

                                    bilgi(
                                            "Teslimat bildirildi; "
                                                    + "karşı tarafın onayı bekleniyor."))

                            .addOnFailureListener(e ->

                                    bilgi("Teslimat bildirilemedi: "
                                            + e.getMessage()));
                })

                .addOnFailureListener(e ->

                        bilgi("Teslimat durumu okunamadı: "
                                + e.getMessage()));
    }

    // KLASIK TESLIMAT ONAYI

    private void teslimatiOnayla() {

        if (!islemGecerli()
                || qrTamamlandi
                || ilanKapali) {

            return;
        }

        db.runTransaction(tx -> {

            DocumentSnapshot old = tx.get(teslimRef);

            if (!old.exists()

                    || !"bekliyor".equals(
                    alan(old, "durum"))) {

                throw hata(
                        "Teslimat artık onay beklemiyor.");
            }

            if (benimUid.equals(
                    alan(old, "bildirenUid"))) {

                throw hata(
                        "Kendi teslimat bildiriminizi "
                                + "onaylayamazsınız.");
            }

            Map<String, Object> upd = new HashMap<>();

            upd.put("durum", "onaylandi");

            upd.put("onaylayanUid", benimUid);

            upd.put(
                    "onayZamani",
                    FieldValue.serverTimestamp());

            tx.update(teslimRef, upd);

            return null;

        }).addOnSuccessListener(v ->

                bilgi(
                        "Teslimat iki tarafın "
                                + "onayıyla tamamlandı.")

        ).addOnFailureListener(e ->

                bilgi("Onaylanamadı: " + e.getMessage()));
    }

    // =====================================
    // SIKAYET SISTEMI
    // =====================================

    private void sikayetFormunuAc(
            boolean teslimatSorunu) {

        if (!islemGecerli()) return;

        Intent i = new Intent(
                this, SikayetEtActivity.class);

        i.putExtra("hedefUid", digerUid);

        i.putExtra("sohbetId", sohbetId);

        i.putExtra("teslimatSorunu", teslimatSorunu);

        startActivity(i);
    }

    // =====================================
    // KLASIK PUANLAMA SISTEMI
    // =====================================

    private void puanDurumunuKontrolEt() {

        sohbetRef.collection("degerlendirmeler")

                .document(benimUid)

                .get()

                .addOnSuccessListener(doc -> {

                    if (!islemGecerli()
                            || qrTamamlandi
                            || !"onaylandi".equals(
                            alan(teslimDurumu, "durum"))) {

                        return;
                    }

                    btnDegerlendir.setVisibility(View.VISIBLE);

                    btnDegerlendir.setEnabled(!doc.exists());

                    btnDegerlendir.setText(

                            doc.exists()

                                    ? "⭐ Değerlendirmen kaydedildi"

                                    : "⭐ Teslimatı Değerlendir");
                })

                .addOnFailureListener(e ->

                        bilgi("Puan durumu okunamadı: "
                                + e.getMessage()));
    }

    // YILDIZ VE YORUM PENCERESI

    private void puanlamaPenceresi() {

        if (!islemGecerli()
                || qrTamamlandi
                || !"onaylandi".equals(
                alan(teslimDurumu, "durum"))) {

            bilgi("Önce teslimat onaylanmalı.");

            return;
        }

        LinearLayout holder = new LinearLayout(this);

        holder.setOrientation(LinearLayout.VERTICAL);

        holder.setPadding(dp(18), dp(8), dp(18), dp(8));

        holder.addView(metin(
                "Karşı tarafı 1–5 yıldızla değerlendir:",
                15, KOYU, true));

        RadioGroup grup = new RadioGroup(this);

        grup.setOrientation(RadioGroup.VERTICAL);

        final int[] ids = new int[5];

        for (int i = 0; i < 5; i++) {

            RadioButton b = new RadioButton(this);

            ids[i] = View.generateViewId();

            b.setId(ids[i]);

            b.setText((i + 1) + " ⭐");

            grup.addView(b);
        }

        holder.addView(grup);

        EditText yorum = new EditText(this);

        yorum.setHint(
                "Yorum (isteğe bağlı, en fazla 500 karakter)");

        yorum.setMaxLines(5);
        yorum.setMinLines(2);

        yorum.setFilters(
                new android.text.InputFilter[]{
                        new android.text.InputFilter
                                .LengthFilter(500)
                });

        holder.addView(yorum);

        ScrollView sc = new ScrollView(this);

        sc.addView(holder);

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle("Teslimatı Değerlendir")

                        .setView(sc)

                        .setPositiveButton(
                                "Puanı Kaydet", null)

                        .setNeutralButton(
                                "Atla", null)

                        .setNegativeButton(
                                "Vazgeç", null)

                        .create();

        dialog.setOnShowListener(v -> {

            Button save = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE);

            Button skip = dialog.getButton(
                    AlertDialog.BUTTON_NEUTRAL);

            save.setOnClickListener(x -> {

                int secilen =
                        grup.getCheckedRadioButtonId();

                int puan = 0;

                for (int i = 0; i < ids.length; i++) {

                    if (ids[i] == secilen) {

                        puan = i + 1;
                    }
                }

                if (puan == 0) {

                    bilgi(
                            "Önce 1–5 yıldız seç "
                                    + "veya Atla'ya bas.");

                    return;
                }

                save.setEnabled(false);
                skip.setEnabled(false);

                puaniKaydet(
                        puan,
                        yorum.getText().toString().trim(),
                        false,
                        dialog,
                        save,
                        skip);
            });

            skip.setOnClickListener(x -> {

                save.setEnabled(false);
                skip.setEnabled(false);

                puaniKaydet(
                        0, "", true,
                        dialog, save, skip);
            });
        });

        dialog.show();
    }

    // KLASIK PUANLAMAYI FIREBASE'E KAYDET

    private void puaniKaydet(
            int puan,
            String yorum,
            boolean atlandi,
            AlertDialog dialog,
            Button save,
            Button skip) {

        if (!islemGecerli() || qrTamamlandi) {

            save.setEnabled(true);
            skip.setEnabled(true);

            return;
        }

        DocumentReference ratingRef =
                sohbetRef.collection("degerlendirmeler")
                        .document(benimUid);

        DocumentReference hedefRef =
                db.collection("kullanicilar")
                        .document(digerUid);

        DocumentReference yorumRef =
                hedefRef.collection("yorumlar")
                        .document(
                                sohbetId + "_" + benimUid);

        db.runTransaction(tx -> {

            DocumentSnapshot teslim = tx.get(teslimRef);

            DocumentSnapshot onceki = tx.get(ratingRef);

            DocumentSnapshot hedef =
                    atlandi ? null : tx.get(hedefRef);

            if (!"onaylandi".equals(
                    alan(teslim, "durum"))) {

                throw hata("Teslimat onaylanmamış.");
            }

            if (onceki.exists()) {

                throw hata(
                        "Bu sohbeti zaten değerlendirdin.");
            }

            if (!atlandi
                    && (hedef == null || !hedef.exists())) {

                throw hata(
                        "Değerlendirilecek profil bulunamadı.");
            }

            Map<String, Object> veri = new HashMap<>();

            veri.put("verenUid", benimUid);

            veri.put("alanUid", digerUid);

            veri.put("atlandi", atlandi);

            veri.put("puan", atlandi ? 0 : puan);

            veri.put("yorum", atlandi ? "" : yorum);

            veri.put(
                    "zaman",
                    FieldValue.serverTimestamp());

            tx.set(ratingRef, veri);

            if (!atlandi) {

                Long eskiSayi =
                        hedef.getLong("degerlendirmeSayisi");

                Double eskiOrtalama =
                        hedef.getDouble("ortalamaPuan");

                long n = eskiSayi == null
                        ? 0L : eskiSayi;

                double ort = eskiOrtalama == null
                        ? 0.0 : eskiOrtalama;

                double yeniOrtalama =
                        (ort * n + puan) / (n + 1);

                Map<String, Object> oz = new HashMap<>();

                oz.put("ortalamaPuan", yeniOrtalama);

                oz.put("degerlendirmeSayisi", n + 1);

                oz.put("sonPuanlamaSohbeti", sohbetId);

                tx.update(hedefRef, oz);

                Map<String, Object> comment = new HashMap<>();

                comment.put("sohbetId", sohbetId);

                comment.put("verenUid", benimUid);

                comment.put("alanUid", digerUid);

                comment.put("puan", puan);

                comment.put("yorum", yorum);

                comment.put(
                        "zaman",
                        FieldValue.serverTimestamp());

                tx.set(yorumRef, comment);
            }

            return null;

        }).addOnSuccessListener(v -> {

            dialog.dismiss();

            bilgi(
                    atlandi
                            ? "Değerlendirme atlandı."
                            : "Puan ve yorum kaydedildi.");

            puanDurumunuKontrolEt();

        }).addOnFailureListener(e -> {

            save.setEnabled(true);
            skip.setEnabled(true);

            bilgi("Değerlendirme kaydedilemedi: "
                    + e.getMessage());
        });
    }

    // =====================================
    // TELEFONLA ARAMA IZNI
    // =====================================

    private void aramaIstekleriniDinle() {

        if (aramaDinleyici != null) {
            aramaDinleyici.remove();
        }

        aramaDinleyici = sohbetRef

                .collection("aramaIstekleri")

                .addSnapshotListener(

                        MetadataChanges.INCLUDE,

                        (sonuc, e) -> {

                            if (!islemGecerli()) return;

                            if (e != null
                                    || sonuc == null
                                    || sonuc.getMetadata().isFromCache()
                                    || sonuc.getMetadata()
                                    .hasPendingWrites()) {

                                aramaEkraniniGuncelle(null, null);

                                btnAramaIstegi.setEnabled(false);

                                tvAramaDurumu.setText(

                                        e != null

                                                ? "Arama istekleri okunamadı."

                                                : "Arama izinleri doğrulanıyor...");

                                return;
                            }

                            DocumentSnapshot benim = null;
                            DocumentSnapshot gelen = null;

                            for (DocumentSnapshot d :
                                    sonuc.getDocuments()) {

                                String isteyen = alan(d, "isteyenId");

                                String hedef = alan(d, "hedefId");

                                if (benimUid.equals(isteyen)
                                        && digerUid.equals(hedef)) {

                                    benim = d;
                                }

                                if (digerUid.equals(isteyen)
                                        && benimUid.equals(hedef)) {

                                    gelen = d;
                                }
                            }

                            aramaEkraniniGuncelle(benim, gelen);
                        });
    }

    private void aramaEkraniniGuncelle(
            DocumentSnapshot benim,
            DocumentSnapshot gelen) {

        benimAramaIstegim = benim;

        aktifAramaIstegi = gelen;

        String bd = alan(benim, "durum");
        String gd = alan(gelen, "durum");

        boolean bb = "bekliyor".equals(bd);
        boolean bk = "kabul".equals(bd);
        boolean gb = "bekliyor".equals(gd);
        boolean gk = "kabul".equals(gd);

        btnAramaIstegi.setVisibility(
                !bb && !bk ? View.VISIBLE : View.GONE);

        btnAramaIstegi.setEnabled(sohbetHazir);

        btnAramaKabul.setVisibility(
                gb ? View.VISIBLE : View.GONE);

        btnAramaReddet.setVisibility(
                gb ? View.VISIBLE : View.GONE);

        btnTelefonlaAra.setVisibility(
                bk ? View.VISIBLE : View.GONE);

        btnIzniGeriCek.setVisibility(
                gk ? View.VISIBLE : View.GONE);

        panelArama.setVisibility(
                gb || gk || bk ? View.VISIBLE : View.GONE);

        StringBuilder m = new StringBuilder();

        if (bb) {

            m.append("📞 Arama isteğin onay bekliyor.");

        } else if (bk) {

            m.append("✅ Arama isteğin kabul edildi.");

        } else if ("reddedildi".equals(bd)) {

            m.append("Arama isteğin reddedildi.");

        } else if ("geriCekildi".equals(bd)) {

            m.append("Arama iznin geri çekildi.");
        }

        if (gb || gk) {

            if (m.length() > 0) {

                m.append("\n");
            }

            m.append(

                    gb

                            ? "📞 Karşı taraf arama izni istiyor."

                            : "✅ Numaran paylaşıldı. "
                              + "İstersen izni geri çek.");
        }

        if (m.length() == 0) {

            m.append("Telefonla aramak için izin iste.");
        }

        tvAramaDurumu.setText(m.toString());
    }

    // ARAMA ISTEGI GONDER

    private void aramaIstegiGonder() {

        if (!islemGecerli()) return;

        new AlertDialog.Builder(this)

                .setTitle("📞 Arama İsteği")

                .setMessage(
                        "Karşı tarafın numarası yalnızca "
                                + "kendisi izin verirse "
                                + "seninle paylaşılır.")

                .setNegativeButton("Vazgeç", null)

                .setPositiveButton(
                        "İstek Gönder",
                        (d, w) -> aramaIsteginiKaydet())

                .show();
    }

    // ARAMA ISTEGINI FIREBASE'E KAYDET

    private void aramaIsteginiKaydet() {

        if (!islemGecerli()) return;

        DocumentReference ref =
                sohbetRef.collection("aramaIstekleri")
                        .document(benimUid);

        ref.get(Source.SERVER)

                .addOnSuccessListener(old -> {

                    if (!islemGecerli()) return;

                    String durum = alan(old, "durum");

                    if (old.exists()

                            && !("reddedildi".equals(durum)
                            || "geriCekildi".equals(durum))) {

                        bilgi("Bu arama isteği hâlâ aktif.");

                        return;
                    }

                    Map<String, Object> veri = new HashMap<>();

                    veri.put("isteyenId", benimUid);

                    veri.put("hedefId", digerUid);

                    veri.put("durum", "bekliyor");

                    veri.put("telefon", "");

                    veri.put(
                            "zaman",
                            FieldValue.serverTimestamp());

                    btnAramaIstegi.setEnabled(false);

                    ref.set(veri)

                            .addOnSuccessListener(v -> {

                                btnAramaIstegi.setEnabled(true);

                                bilgi("Arama isteği gönderildi.");
                            })

                            .addOnFailureListener(e -> {

                                btnAramaIstegi.setEnabled(true);

                                bilgi("Arama isteği gönderilemedi: "
                                        + e.getMessage());
                            });
                })

                .addOnFailureListener(e ->

                        bilgi("Arama isteği okunamadı: "
                                + e.getMessage()));
    }

    // ARAMA ISTEGINI KABUL ET

    private void aramaIstegiKabulEt() {

        if (!islemGecerli()) return;

        DocumentSnapshot d = aktifAramaIstegi;

        if (d == null

                || !benimUid.equals(
                alan(d, "hedefId"))

                || !"bekliyor".equals(
                alan(d, "durum"))) {

            return;
        }

        db.collection("kullaniciOzel")

                .document(benimUid)

                .get(Source.SERVER)

                .addOnSuccessListener(p -> {

                    if (!islemGecerli()) return;

                    String tel = alan(p, "telefon");

                    if (!tel.matches("\\+[1-9][0-9]{7,14}")) {

                        bilgi(
                                "Önce Profilim bölümünden "
                                        + "geçerli telefon numarası ekle.");

                        return;
                    }

                    new AlertDialog.Builder(this)

                            .setTitle("Telefon Numaranı Paylaş")

                            .setMessage(
                                    "Numaranı diğer kullanıcıyla "
                                            + "paylaşmak istiyor musun?\n"
                                            + tel)

                            .setNegativeButton(
                                    "Vazgeç", null)

                            .setPositiveButton(
                                    "İzin Ver",

                                    (x, y) -> aramaDurumuDegistir(
                                            d.getId(),
                                            "kabul",
                                            tel))

                            .show();
                })

                .addOnFailureListener(e ->

                        bilgi("Telefon okunamadı: "
                                + e.getMessage()));
    }

    // ARAMA ISTEGINI REDDET

    private void aramaIstegiReddet() {

        if (!islemGecerli()) return;

        DocumentSnapshot d = aktifAramaIstegi;

        if (d != null

                && benimUid.equals(
                alan(d, "hedefId"))) {

            aramaDurumuDegistir(
                    d.getId(),
                    "reddedildi",
                    "");
        }
    }

    // ARAMA IZNINI GERI CEK

    private void aramaIzniGeriCek() {

        if (!islemGecerli()) return;

        DocumentSnapshot d = aktifAramaIstegi;

        if (d == null

                || !benimUid.equals(
                alan(d, "hedefId"))) {

            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Arama İznini Geri Çek")

                .setMessage(
                        "Numaran kayıt üzerinden kaldırılır. "
                                + "Ancak diğer kişi önceden "
                                + "kaydetmiş olabilir.")

                .setNegativeButton("Vazgeç", null)

                .setPositiveButton(
                        "Geri Çek",

                        (x, y) -> aramaDurumuDegistir(
                                d.getId(),
                                "geriCekildi",
                                ""))

                .show();
    }

    // ARAMA DURUMUNU GUNCELLE

    private void aramaDurumuDegistir(
            String id,
            String durum,
            String telefon) {

        if (!islemGecerli() || !gecerliId(id)) {
            return;
        }

        Map<String, Object> v = new HashMap<>();

        v.put("durum", durum);

        v.put("telefon", telefon);

        sohbetRef.collection("aramaIstekleri")

                .document(id)

                .update(v)

                .addOnSuccessListener(x ->

                        bilgi("Arama durumu güncellendi."))

                .addOnFailureListener(e ->

                        bilgi("İşlem yapılamadı: "
                                + e.getMessage()));
    }

    // TELEFONLA ARA

    private void telefonlaAra() {

        if (!islemGecerli()
                || benimAramaIstegim == null) {

            return;
        }

        btnTelefonlaAra.setEnabled(false);

        sohbetRef.collection("aramaIstekleri")

                .document(benimUid)

                .get(Source.SERVER)

                .addOnSuccessListener(d -> {

                    btnTelefonlaAra.setEnabled(true);

                    if (!islemGecerli()) return;

                    String tel = alan(d, "telefon");

                    if (!"kabul".equals(alan(d, "durum"))

                            || !benimUid.equals(
                            alan(d, "isteyenId"))

                            || !digerUid.equals(
                            alan(d, "hedefId"))

                            || !tel.matches(
                            "\\+[1-9][0-9]{7,14}")) {

                        bilgi("Geçerli arama izni bulunmuyor.");

                        return;
                    }

                    try {

                        startActivity(

                                new Intent(
                                        Intent.ACTION_DIAL,
                                        Uri.parse("tel:" + tel)));

                    } catch (Exception e) {

                        bilgi("Telefon uygulaması açılamadı.");
                    }
                })

                .addOnFailureListener(e -> {

                    btnTelefonlaAra.setEnabled(true);

                    bilgi("Arama izni doğrulanamadı: "
                            + e.getMessage());
                });
    }

    // =====================================
    // FIREBASE DINLEYICILERINI TEMIZLE
    // =====================================

    private void dinleyicileriTemizle() {

        if (mesajDinleyici != null) {

            mesajDinleyici.remove();
            mesajDinleyici = null;
        }

        if (aramaDinleyici != null) {

            aramaDinleyici.remove();
            aramaDinleyici = null;
        }

        if (teslimDinleyici != null) {

            teslimDinleyici.remove();
            teslimDinleyici = null;
        }

        if (qrIlanDinleyici != null) {

            qrIlanDinleyici.remove();
            qrIlanDinleyici = null;
        }
    }

    @Override
    protected void onDestroy() {

        dinleyicileriTemizle();

        super.onDestroy();
    }
}
