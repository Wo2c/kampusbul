
package com.example.kampusbul;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int GRI = 0xFF6E7191;

    private FirebaseFirestore db;

    private LinearLayout ana;
    private LinearLayout ilanlar;
    private LinearLayout ilanListesi;

    private ScrollView scroll;
    private EditText arama;

    private TextView navAna;
    private TextView navIlan;
    private TextView navMesaj;
    private TextView navProfil;

    private boolean ilanlarAcik = false;
    private boolean yazmaYasagi = false;
    private boolean ekranAktif = false;
    private boolean ilanlarYukleniyor = false;

    private String ilanHatasi = "";
    private String cezaAciklamasi = "";

    private final List<DocumentSnapshot> tumIlanlar =
            new ArrayList<>();

    private SharedPreferences okunan;
    private View kirmiziNokta;

    private ListenerRegistration sohbetDinleyici;
    private ListenerRegistration cezaDinleyici;
    private ListenerRegistration ilanDinleyici;

    private final List<ListenerRegistration>
            mesajDinleyicileri = new ArrayList<>();

    private final Map<String, Boolean>
            okunmayanlar = new HashMap<>();

    private int rozetSurumu = 0;
    private int ilanSurumu = 0;

    private String uid = "";

    private LinearLayout yoneticiSekmesi;

    // ILAN FILTRELERI

    private LinearLayout filtrePaneli;
    private RadioGroup turGrubu;
    private RadioButton tumuSecenegi;
    private CheckBox kendiKampusum;
    private TextView filtreBilgisi;
    private TextView sonucSayisi;

    private String seciliTur = "";
    private boolean kampusFiltresi = false;
    private boolean filtreSifirlaniyor = false;

    private ListenerRegistration filtreProfilDinleyici;

    private String profilUniversite = "";
    private String profilUniversiteId = "";
    private String profilKampus = "";

    private boolean profilHazir = false;
    private String profilFiltreHatasi = "";

    // =====================================
    // KAMPUSBUL BILDIRIM IZNI
    // =====================================

    private final ActivityResultLauncher<String>
            bildirimIzinIstegi =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    izinVerildi -> {

                        if (izinVerildi
                                && FirebaseAuth.getInstance()
                                .getCurrentUser() != null) {

                            KampusBildirimApi.cihazKaydet(this);
                        }
                    });

    @Override
    protected void onCreate(Bundle saved) {

        super.onCreate(saved);

        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();

        okunan = getSharedPreferences(
                "KampusBulOkunanMesajlar",
                Context.MODE_PRIVATE
        );

        ana = findViewById(R.id.layoutAnaSayfa);
        ilanlar = findViewById(R.id.layoutIlanlar);
        ilanListesi = findViewById(R.id.ilanListesi);
        scroll = findViewById(R.id.scrollAna);
        arama = findViewById(R.id.etIlanAra);

        filtrePaneliniOlustur();

        navAna = findViewById(R.id.navYaziAnaSayfa);
        navIlan = findViewById(R.id.navYaziIlanlar);
        navMesaj = findViewById(R.id.navYaziMesajlar);
        navProfil = findViewById(R.id.navYaziProfil);

        // KIRMIZI MESAJ BILDIRIM NOKTASI

        rozetOlustur();

        // ILAN OLUSTURMA BUTONLARI

        findViewById(R.id.btnKaybettim)
                .setOnClickListener(v ->
                        ilanOlustur(KayipEsyaActivity.class)
                );

        findViewById(R.id.btnBuldum)
                .setOnClickListener(v ->
                        ilanOlustur(BulunanEsyaActivity.class)
                );

        findViewById(R.id.btnEslesmeler)
                .setOnClickListener(v ->
                        startActivity(
                                new Intent(
                                        this,
                                        EslesmelerActivity.class
                                )
                        )
                );

        findViewById(R.id.btnIlanAra)
                .setOnClickListener(v -> ilanlariAc());

        // ALT MENU

        findViewById(R.id.btnAnaSayfa)
                .setOnClickListener(v -> anaSayfayiAc());

        findViewById(R.id.btnIlanlar)
                .setOnClickListener(v -> ilanlariAc());

        findViewById(R.id.btnMesajlar)
                .setOnClickListener(v ->
                        startActivity(
                                new Intent(
                                        this,
                                        SohbetlerActivity.class
                                )
                        )
                );

        findViewById(R.id.btnProfil)
                .setOnClickListener(v ->
                        startActivity(
                                new Intent(
                                        this,
                                        ProfilActivity.class
                                )
                        )
                );

        // CANLI ILAN ARAMASI

        arama.addTextChangedListener(new TextWatcher() {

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

                if (!filtreSifirlaniyor) {
                    ilanlariListele();
                }
            }

            @Override
            public void afterTextChanged(
                    Editable editable) {
            }
        });

        // ANDROID GERI TUSU

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {

                        if (ilanlarAcik) {

                            anaSayfayiAc();

                        } else {

                            setEnabled(false);

                            getOnBackPressedDispatcher()
                                    .onBackPressed();
                        }
                    }
                }
        );

        // ADMIN PANELINDEN ILANLARA DONUS

        if ("ilanlar".equals(
                getIntent().getStringExtra("acilisSekmesi"))) {

            ilanlariAc();

        } else {

            anaSayfayiAc();
        }
    }

    // =====================================
    // OTOMATIK BILDIRIM SISTEMI
    // =====================================

    @Override
    protected void onResume() {

        super.onResume();

        bildirimleriHazirla();
    }

    private void bildirimleriHazirla() {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null
                || isFinishing()
                || isDestroyed()) {

            return;
        }

        // Bildirim kanalini olustur.

        KampusBildirimService.kanalOlustur(this);

        // Izin varsa telefonu sunucuya kaydet.

        if (KampusBildirimApi.bildirimIzniVar(this)) {

            KampusBildirimApi.cihazKaydet(this);

            return;
        }

        // Android 13 ve uzeri bildirim izni.

        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {

            SharedPreferences tercihler =
                    getSharedPreferences(
                            "KampusBulBildirimAyarlari",
                            Context.MODE_PRIVATE
                    );

            // Her acilista tekrar tekrar izin sorma.

            if (!tercihler.getBoolean(
                    "bildirim_izni_soruldu", false)) {

                tercihler.edit()
                        .putBoolean(
                                "bildirim_izni_soruldu",
                                true
                        )
                        .apply();

                bildirimIzinIstegi.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                );
            }
        }
    }

    private int dp(int value) {

        return (int) (
                value
                        * getResources()
                        .getDisplayMetrics().density
                        + 0.5f
        );
    }

    // =====================================
    // CEZALI KULLANICININ ILAN BUTONU
    // =====================================

    private void ilanOlustur(Class<?> target) {

        if (yazmaYasagi) {

            Toast.makeText(
                    this,
                    "Hesabında ilan oluşturma "
                            + "kısıtlaması var. "
                            + cezaAciklamasi,
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        startActivity(new Intent(this, target));
    }

    @Override
    protected void onStart() {

        super.onStart();

        ekranAktif = true;

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {

            uid = "";

            filtreleriSifirla();
            tumIlanlar.clear();

            if (ilanlarAcik) {

                bilgi(
                        "İlanları görmek için giriş yapmalısın."
                );
            }

            return;
        }

        if (!uid.isEmpty()
                && !uid.equals(user.getUid())) {

            filtreleriSifirla();
            tumIlanlar.clear();
        }

        uid = user.getUid();

        dinleyicileriBaslat();

        adminSekmesiniKontrolEt();

        cezaDurumunuDinle();

        // Ilan ekranina donuldugunde guncel listeyi al.

        if (ilanlarAcik) {

            ilanlariYukle();
        }
    }

    @Override
    protected void onStop() {

        ekranAktif = false;

        dinleyicileriTemizle();

        ilanDinleyicisiniKapat();

        if (cezaDinleyici != null) {

            cezaDinleyici.remove();

            cezaDinleyici = null;
        }

        super.onStop();
    }

    // =====================================
    // AKTIF CEZAYI FIRESTORE'DAN DINLE
    // =====================================

    private void cezaDurumunuDinle() {

        if (cezaDinleyici != null) {

            cezaDinleyici.remove();
        }

        cezaDinleyici =
                db.collection("cezalar")
                        .document(uid)
                        .addSnapshotListener((doc, e) -> {

                            if (e != null
                                    || doc == null
                                    || !doc.exists()) {

                                yazmaYasagi = false;

                                cezaAciklamasi = "";

                                return;
                            }

                            Boolean kalici =
                                    doc.getBoolean("kaliciBan");

                            Date bitis =
                                    doc.getDate("bitis");

                            yazmaYasagi =
                                    Boolean.TRUE.equals(kalici)
                                            || (bitis != null
                                            && bitis.after(new Date()));

                            cezaAciklamasi =
                                    Boolean.TRUE.equals(kalici)

                                            ? "Kalıcı yasak."

                                            : bitis == null

                                              ? ""

                                              : "Bitiş: "
                                                + new SimpleDateFormat(
                                            "dd.MM.yyyy HH:mm",
                                            new Locale("tr", "TR")
                                    ).format(bitis);
                        });
    }

    // =====================================
    // SADECE ADMINDE BESINCI SEKME
    // =====================================

    private void adminSekmesiniKontrolEt() {

        final String beklenenUid = uid;

        db.collection("yoneticiler")
                .document(beklenenUid)
                .get()

                .addOnSuccessListener(doc -> {

                    if (!beklenenUid.equals(uid)
                            || isFinishing()
                            || isDestroyed()) {

                        return;
                    }

                    if (doc.exists()
                            && Boolean.TRUE.equals(
                            doc.getBoolean("aktif"))) {

                        yoneticiSekmesiniEkle();

                    } else {

                        yoneticiSekmesiniKaldir();
                    }
                });
    }

    private void yoneticiSekmesiniKaldir() {

        if (yoneticiSekmesi == null) {
            return;
        }

        if (yoneticiSekmesi.getParent()
                instanceof LinearLayout) {

            LinearLayout menu =
                    (LinearLayout)
                            yoneticiSekmesi.getParent();

            menu.removeView(yoneticiSekmesi);
        }

        yoneticiSekmesi = null;
    }

    private void yoneticiSekmesiniEkle() {

        if (yoneticiSekmesi != null) {
            return;
        }

        LinearLayout mesaj =
                findViewById(R.id.btnMesajlar);

        if (!(mesaj.getParent()
                instanceof LinearLayout)) {

            return;
        }

        LinearLayout menu =
                (LinearLayout) mesaj.getParent();

        yoneticiSekmesi = new LinearLayout(this);

        yoneticiSekmesi.setOrientation(
                LinearLayout.VERTICAL
        );

        yoneticiSekmesi.setGravity(Gravity.CENTER);

        yoneticiSekmesi.setClickable(true);

        yoneticiSekmesi.setFocusable(true);

        TextView ikon = new TextView(this);

        ikon.setText("🛡");
        ikon.setTextSize(23);
        ikon.setGravity(Gravity.CENTER);

        yoneticiSekmesi.addView(ikon);

        TextView ad = new TextView(this);

        ad.setText("Şikâyetler");
        ad.setTextSize(10);
        ad.setTextColor(GRI);
        ad.setGravity(Gravity.CENTER);

        yoneticiSekmesi.addView(ad);

        menu.addView(
                yoneticiSekmesi,
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1
                )
        );

        yoneticiSekmesi.setOnClickListener(
                v -> startActivity(
                        new Intent(
                                this,
                                AdminPanelActivity.class
                        )
                )
        );
    }

    // =====================================
    // MESAJ ROZETI GORSEL ALANI
    // =====================================

    private void rozetOlustur() {

        LinearLayout tab =
                findViewById(R.id.btnMesajlar);

        if (tab == null
                || tab.getChildCount() == 0) {

            return;
        }

        View simge = tab.getChildAt(0);

        tab.removeViewAt(0);

        FrameLayout wrapper =
                new FrameLayout(this);

        tab.addView(
                wrapper,
                0,
                new LinearLayout.LayoutParams(
                        dp(44),
                        dp(34)
                )
        );

        wrapper.addView(
                simge,
                new FrameLayout.LayoutParams(
                        -1,
                        -1,
                        Gravity.CENTER
                )
        );

        if (simge instanceof TextView) {

            ((TextView) simge).setGravity(
                    Gravity.CENTER
            );
        }

        kirmiziNokta = new View(this);

        GradientDrawable d =
                new GradientDrawable();

        d.setShape(GradientDrawable.OVAL);

        d.setColor(0xFFD7253B);

        d.setStroke(dp(2), Color.WHITE);

        kirmiziNokta.setBackground(d);

        kirmiziNokta.setVisibility(View.GONE);

        FrameLayout.LayoutParams p =
                new FrameLayout.LayoutParams(
                        dp(14),
                        dp(14),
                        Gravity.TOP | Gravity.END
                );

        p.topMargin = dp(1);

        p.rightMargin = dp(1);

        wrapper.addView(kirmiziNokta, p);
    }

    // =====================================
    // SOHBET DINLEYICILERI
    // =====================================

    private void dinleyicileriTemizle() {

        rozetSurumu++;

        if (sohbetDinleyici != null) {

            sohbetDinleyici.remove();

            sohbetDinleyici = null;
        }

        for (ListenerRegistration l :
                mesajDinleyicileri) {

            l.remove();
        }

        mesajDinleyicileri.clear();

        okunmayanlar.clear();

        rozetGuncelle();
    }

    private void dinleyicileriBaslat() {

        dinleyicileriTemizle();

        final String aktifUid = uid;

        final int surum = rozetSurumu;

        sohbetDinleyici =
                db.collection("sohbetler")

                        .whereArrayContains(
                                "katilimcilar",
                                aktifUid
                        )

                        .addSnapshotListener((result, e) -> {

                            if (surum != rozetSurumu
                                    || !aktifUid.equals(uid)) {

                                return;
                            }

                            for (ListenerRegistration l :
                                    mesajDinleyicileri) {

                                l.remove();
                            }

                            mesajDinleyicileri.clear();

                            okunmayanlar.clear();

                            rozetGuncelle();

                            if (e != null || result == null) {

                                return;
                            }

                            for (DocumentSnapshot sohbet :
                                    result.getDocuments()) {

                                String id = sohbet.getId();

                                ListenerRegistration l =
                                        db.collection("sohbetler")

                                                .document(id)

                                                .collection("mesajlar")

                                                .orderBy(
                                                        "olusturmaZamani",
                                                        Query.Direction.DESCENDING
                                                )

                                                .limit(1)

                                                .addSnapshotListener(
                                                        (messages, error) -> {

                                                            if (surum != rozetSurumu
                                                                    || !aktifUid.equals(uid)) {

                                                                return;
                                                            }

                                                            if (error != null
                                                                    || messages == null
                                                                    || messages.isEmpty()) {

                                                                okunmayanlar.put(
                                                                        id,
                                                                        false
                                                                );

                                                                rozetGuncelle();

                                                                return;
                                                            }

                                                            DocumentSnapshot last =
                                                                    messages.getDocuments()
                                                                            .get(0);

                                                            String sender =
                                                                    last.getString(
                                                                            "gonderenId"
                                                                    );

                                                            String read =
                                                                    okunan.getString(
                                                                            "okundu_"
                                                                                    + aktifUid
                                                                                    + "_"
                                                                                    + id,
                                                                            ""
                                                                    );

                                                            okunmayanlar.put(
                                                                    id,
                                                                    sender != null
                                                                            && !sender.equals(aktifUid)
                                                                            && !last.getId().equals(read)
                                                            );

                                                            rozetGuncelle();
                                                        }
                                                );

                                mesajDinleyicileri.add(l);
                            }
                        });
    }

    private void rozetGuncelle() {

        if (kirmiziNokta == null) {
            return;
        }

        boolean unread = false;

        for (Boolean b : okunmayanlar.values()) {

            if (Boolean.TRUE.equals(b)) {

                unread = true;

                break;
            }
        }

        kirmiziNokta.setVisibility(
                unread ? View.VISIBLE : View.GONE
        );
    }

    // =====================================
    // ANA SAYFA VE ILANLAR
    // =====================================

    private void anaSayfayiAc() {

        ilanlarAcik = false;

        ilanDinleyicisiniKapat();

        ana.setVisibility(View.VISIBLE);

        ilanlar.setVisibility(View.GONE);

        menuyuRenklendir(true);

        scroll.post(() ->
                scroll.scrollTo(0, 0)
        );
    }

    private void ilanlariAc() {

        ilanlarAcik = true;

        ana.setVisibility(View.GONE);

        ilanlar.setVisibility(View.VISIBLE);

        menuyuRenklendir(false);

        scroll.post(() ->
                scroll.scrollTo(0, 0)
        );

        if (ekranAktif) {

            ilanlariYukle();
        }
    }

    private void menuyuRenklendir(boolean home) {

        navAna.setTextColor(
                home ? MOR : GRI
        );

        navIlan.setTextColor(
                home ? GRI : MOR
        );

        navMesaj.setTextColor(GRI);

        navProfil.setTextColor(GRI);

        navAna.setTypeface(
                null,
                home ? Typeface.BOLD : Typeface.NORMAL
        );

        navIlan.setTypeface(
                null,
                home ? Typeface.NORMAL : Typeface.BOLD
        );
    }

    // =====================================
    // ILAN DURUMU KONTROLLERI
    // =====================================

    private boolean dogru(
            DocumentSnapshot doc,
            String key) {

        return Boolean.TRUE.equals(
                doc.get(key)
        );
    }

    private boolean kapaliDurum(String durum) {

        String s = normalize(durum)
                .replace(" ", "_");

        return s.equals("teslim_edildi")

                || s.equals("teslim_alindi")

                || s.equals("tamamlandi")

                || s.equals("onaylandi")

                || s.equals("silindi")

                || s.equals("silinmis")

                || s.equals("kaldirildi")

                || s.equals("arsivlendi")

                || s.equals("pasif")

                || s.equals("kapali")

                || s.equals("iptal")

                || s.equals("iptal_edildi");
    }

    // SADECE AKTIF ILANLARI GOSTER

    private boolean aktifIlan(
            DocumentSnapshot doc) {

        if (doc == null || !doc.exists()) {

            return false;
        }

        // Eski sistemdeki durum alanlari.

        if (dogru(doc, "silindi")

                || dogru(doc, "silinmis")

                || dogru(doc, "kaldirildi")

                || dogru(doc, "arsivlendi")

                || dogru(doc, "teslimEdildi")

                || dogru(doc, "teslimAlindi")

                || dogru(doc, "tamamlandi")) {

            return false;
        }

        if (Boolean.FALSE.equals(doc.get("aktif"))

                || Boolean.FALSE.equals(doc.get("yayinda"))) {

            return false;
        }

        // Yeni QR sistemi durum alani.

        if (doc.contains("durum")
                && !"aktif".equals(
                deger(doc, "durum"))) {

            return false;
        }

        // Eski ilanlarla uyumluluk.

        return !kapaliDurum(
                deger(doc, "ilanDurumu"))

                && !kapaliDurum(
                deger(doc, "teslimDurumu"))

                && !kapaliDurum(
                deger(doc, "teslimatDurumu"));
    }

    // =====================================
    // FIREBASE ILAN DINLEYICISI
    // =====================================

    private void ilanDinleyicisiniKapat() {

        ilanSurumu++;

        if (filtreProfilDinleyici != null) {

            filtreProfilDinleyici.remove();

            filtreProfilDinleyici = null;
        }

        profilHazir = false;

        profilUniversite = "";
        profilUniversiteId = "";
        profilKampus = "";
        profilFiltreHatasi = "";

        filtreBilgisiniGuncelle();

        if (ilanDinleyici != null) {

            ilanDinleyici.remove();

            ilanDinleyici = null;
        }
    }

    private void ilanlariYukle() {

        ilanDinleyicisiniKapat();

        tumIlanlar.clear();

        ilanHatasi = "";

        ilanlarYukleniyor = true;

        FirebaseUser user =
                FirebaseAuth.getInstance()
                        .getCurrentUser();

        if (user == null) {

            ilanlarYukleniyor = false;

            ilanHatasi =
                    "İlanları görmek için giriş yapmalısın.";

            bilgi(ilanHatasi);

            return;
        }

        final String beklenenUid =
                user.getUid();

        final int surum = ilanSurumu;

        bilgi("İlanlar yükleniyor...");

        filtreProfiliniDinle(beklenenUid, surum);

        // Gercek zamanli ilan dinleyicisi.

        ilanDinleyici =
                db.collection("ilanlar")

                        .addSnapshotListener(

                                MetadataChanges.INCLUDE,

                                (result, e) -> {

                                    if (!ekranAktif

                                            || !ilanlarAcik

                                            || surum != ilanSurumu

                                            || isFinishing()

                                            || isDestroyed()) {

                                        return;
                                    }

                                    FirebaseUser aktif =
                                            FirebaseAuth.getInstance()
                                                    .getCurrentUser();

                                    if (aktif == null

                                            || !beklenenUid.equals(
                                            aktif.getUid())) {

                                        tumIlanlar.clear();

                                        ilanlarYukleniyor = false;

                                        ilanHatasi =
                                                "Kullanıcı oturumu değişti.";

                                        bilgi(ilanHatasi);

                                        return;
                                    }

                                    if (e != null) {

                                        tumIlanlar.clear();

                                        ilanlarYukleniyor = false;

                                        ilanHatasi =
                                                "İlanlar yüklenemedi: "
                                                        + e.getMessage();

                                        bilgi(ilanHatasi);

                                        return;
                                    }

                                    if (result == null) {

                                        tumIlanlar.clear();

                                        ilanlarYukleniyor = false;

                                        ilanHatasi =
                                                "İlan bilgileri alınamadı.";

                                        bilgi(ilanHatasi);

                                        return;
                                    }

                                    // Eski onbellekteki kapanmis
                                    // ilanlar tekrar gorunmesin.

                                    if (result.getMetadata()
                                            .isFromCache()

                                            || result.getMetadata()
                                            .hasPendingWrites()) {

                                        tumIlanlar.clear();

                                        ilanlarYukleniyor = true;

                                        bilgi(
                                                "Sunucudan güncel ilan "
                                                        + "bilgileri bekleniyor..."
                                        );

                                        return;
                                    }

                                    tumIlanlar.clear();

                                    // Teslim edilen ilanlari
                                    // listeye ekleme.

                                    for (DocumentSnapshot doc :
                                            result.getDocuments()) {

                                        if (aktifIlan(doc)) {

                                            tumIlanlar.add(doc);
                                        }
                                    }

                                    Collections.sort(
                                            tumIlanlar,
                                            (a, b) -> Long.compare(
                                                    zaman(b),
                                                    zaman(a)
                                            )
                                    );

                                    ilanlarYukleniyor = false;

                                    ilanHatasi = "";

                                    ilanlariListele();
                                }
                        );
    }

    // =====================================
    // ILAN OLUSTURMA ZAMANI
    // =====================================

    private long zaman(DocumentSnapshot doc) {

        Object z = doc.get("olusturmaZamani");

        if (z instanceof Timestamp) {

            return ((Timestamp) z)
                    .toDate()
                    .getTime();
        }

        if (z instanceof Date) {

            return ((Date) z).getTime();
        }

        if (z instanceof Number) {

            return ((Number) z).longValue();
        }

        return 0L;
    }

    // =====================================
    // ILAN FILTRELERI
    // =====================================

    private void filtrePaneliniOlustur() {

        filtrePaneli = new LinearLayout(this);

        filtrePaneli.setOrientation(
                LinearLayout.VERTICAL
        );

        filtrePaneli.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );

        GradientDrawable bg =
                new GradientDrawable();

        bg.setColor(Color.WHITE);

        bg.setCornerRadius(dp(16));

        bg.setStroke(dp(1), 0xFFE8E1F5);

        filtrePaneli.setBackground(bg);

        LinearLayout.LayoutParams panelParams =
                new LinearLayout.LayoutParams(-1, -2);

        panelParams.bottomMargin = dp(14);

        ilanListesi.addView(
                filtrePaneli, 0, panelParams
        );

        TextView baslik = new TextView(this);

        baslik.setText("İlanları Filtrele");

        baslik.setTextColor(0xFF1F2350);

        baslik.setTextSize(16);

        baslik.setTypeface(
                null,
                Typeface.BOLD
        );

        filtrePaneli.addView(baslik);

        turGrubu = new RadioGroup(this);

        turGrubu.setOrientation(
                LinearLayout.HORIZONTAL
        );

        filtrePaneli.addView(
                turGrubu,
                new LinearLayout.LayoutParams(-1, -2)
        );

        tumuSecenegi = turSecenegi("Tümü");

        RadioButton kayip =
                turSecenegi("Kayıp");

        RadioButton bulunan =
                turSecenegi("Bulunan");

        turGrubu.check(tumuSecenegi.getId());

        kendiKampusum = new CheckBox(this);

        kendiKampusum.setSaveEnabled(false);

        kendiKampusum.setText(
                "Sadece kendi kampüsümdeki ilanlar"
        );

        kendiKampusum.setTextColor(0xFF1F2350);

        kendiKampusum.setTextSize(14);

        kendiKampusum.setButtonTintList(
                filtreRenkleri()
        );

        filtrePaneli.addView(
                kendiKampusum,
                new LinearLayout.LayoutParams(-1, -2)
        );

        filtreBilgisi = new TextView(this);

        filtreBilgisi.setTextSize(12);

        filtreBilgisi.setTextColor(GRI);

        filtreBilgisi.setPadding(
                dp(6), 0, dp(6), dp(8)
        );

        filtreBilgisi.setVisibility(View.GONE);

        filtrePaneli.addView(filtreBilgisi);

        LinearLayout alt = new LinearLayout(this);

        alt.setOrientation(
                LinearLayout.HORIZONTAL
        );

        alt.setGravity(
                Gravity.CENTER_VERTICAL
        );

        filtrePaneli.addView(
                alt,
                new LinearLayout.LayoutParams(-1, -2)
        );

        sonucSayisi = new TextView(this);

        sonucSayisi.setTextSize(13);

        sonucSayisi.setTextColor(GRI);

        alt.addView(
                sonucSayisi,
                new LinearLayout.LayoutParams(
                        0, -2, 1f
                )
        );

        Button temizle = new Button(this);

        temizle.setAllCaps(false);

        temizle.setText("Temizle");

        temizle.setTextColor(MOR);

        temizle.setBackgroundTintList(
                ColorStateList.valueOf(0xFFF0EBFF)
        );

        alt.addView(
                temizle,
                new LinearLayout.LayoutParams(-2, -2)
        );

        turGrubu.setOnCheckedChangeListener(
                (group, id) -> {

                    seciliTur =
                            id == kayip.getId()
                                    ? "kayip"

                                    : id == bulunan.getId()
                                      ? "bulunan" : "";

                    if (!filtreSifirlaniyor) {

                        ilanlariListele();
                    }
                }
        );

        kendiKampusum.setOnCheckedChangeListener(
                (button, checked) -> {

                    kampusFiltresi = checked;

                    filtreBilgisiniGuncelle();

                    if (!filtreSifirlaniyor) {

                        ilanlariListele();
                    }
                }
        );

        temizle.setOnClickListener(
                v -> filtreleriSifirla()
        );
    }

    private ColorStateList filtreRenkleri() {

        return new ColorStateList(
                new int[][]{
                        new int[]{
                                android.R.attr.state_checked
                        },
                        new int[]{}
                },
                new int[]{MOR, GRI}
        );
    }

    private RadioButton turSecenegi(String ad) {

        RadioButton b = new RadioButton(this);

        b.setId(View.generateViewId());

        b.setSaveEnabled(false);

        b.setText(ad);

        b.setTextSize(13);

        b.setTextColor(0xFF1F2350);

        b.setButtonTintList(filtreRenkleri());

        turGrubu.addView(
                b,
                new RadioGroup.LayoutParams(
                        0, -2, 1f
                )
        );

        return b;
    }

    private void filtreleriSifirla() {

        filtreSifirlaniyor = true;

        seciliTur = "";

        kampusFiltresi = false;

        turGrubu.check(
                tumuSecenegi.getId()
        );

        kendiKampusum.setChecked(false);

        arama.setText("");

        filtreSifirlaniyor = false;

        filtreBilgisiniGuncelle();

        ilanlariListele();
    }

    // Ilanlar yenilenirken filtre paneli kalir.

    private void listeyiTemizle() {

        for (int i = ilanListesi.getChildCount() - 1;
             i >= 0;
             i--) {

            if (ilanListesi.getChildAt(i)
                    != filtrePaneli) {

                ilanListesi.removeViewAt(i);
            }
        }

        sonucSayisi.setText("");
    }

    private void filtreBilgisiniGuncelle() {

        if (filtreBilgisi == null) return;

        filtreBilgisi.setVisibility(
                kampusFiltresi
                        ? View.VISIBLE
                        : View.GONE
        );

        if (kampusFiltresi) {

            filtreBilgisi.setText(
                    profilHazir

                            ? profilUniversite
                              + " / "
                              + profilKampus

                            : profilFiltreHatasi.isEmpty()

                              ? "Kampüs bilgilerin doğrulanıyor..."

                              : profilFiltreHatasi
            );
        }
    }

    // Profil degisirse kampus filtresi guncellenir.

    private void filtreProfiliniDinle(
            String beklenenUid,
            int surum) {

        filtreProfilDinleyici =
                db.collection("kullanicilar")

                        .document(beklenenUid)

                        .addSnapshotListener(
                                MetadataChanges.INCLUDE,

                                (doc, e) -> {

                                    FirebaseUser user =
                                            FirebaseAuth.getInstance()
                                                    .getCurrentUser();

                                    if (!ekranAktif
                                            || !ilanlarAcik
                                            || surum != ilanSurumu
                                            || isFinishing()
                                            || isDestroyed()
                                            || user == null
                                            || !beklenenUid.equals(
                                            user.getUid())) {

                                        return;
                                    }

                                    profilHazir = false;

                                    profilUniversite = "";
                                    profilUniversiteId = "";
                                    profilKampus = "";
                                    profilFiltreHatasi = "";

                                    if (e != null || doc == null) {

                                        profilFiltreHatasi =
                                                "Kampüs bilgilerin okunamadı. "
                                                        + "İlanlar sekmesini yeniden açmayı dene.";

                                    } else if (
                                            doc.getMetadata().isFromCache()

                                                    || doc.getMetadata()
                                                    .hasPendingWrites()) {

                                        // Sunucudan dogrulanmis
                                        // profil bekleniyor.

                                    } else if (!doc.exists()) {

                                        profilFiltreHatasi =
                                                "Profil kaydın bulunamadı.";

                                    } else {

                                        profilUniversite =
                                                deger(doc, "universite");

                                        profilUniversiteId =
                                                deger(doc, "universiteId");

                                        profilKampus =
                                                deger(doc, "kampus");

                                        profilHazir =
                                                doluKonum(profilUniversite)
                                                        && doluKonum(
                                                        profilKampus);

                                        if (!profilHazir) {

                                            profilFiltreHatasi =
                                                    "Profilim bölümünden üniversite "
                                                            + "ve kampüs bilgilerini tamamla.";
                                        }
                                    }

                                    filtreBilgisiniGuncelle();

                                    if (kampusFiltresi) {

                                        ilanlariListele();
                                    }
                                }
                        );
    }

    private boolean doluKonum(String deger) {

        String n = normalize(deger);

        return !n.isEmpty()

                && !n.equals("belirtilmemis")

                && !n.equals("belirtilmedi")

                && !n.equals("bilinmiyor")

                && !n.equals("seciniz")

                && !n.equals("belirsiz");
    }

    private boolean katalogIdVar(String id) {

        return id != null

                && !id.trim().isEmpty()

                && !id.startsWith("manuel-");
    }

    private boolean kampusEslesiyor(
            DocumentSnapshot doc) {

        if (!profilHazir) return false;

        String ilanKampus =
                deger(doc, "kampus");

        if (!doluKonum(ilanKampus)) {

            ilanKampus =
                    deger(doc, "konum")
                            .split("/", 2)[0]
                            .trim();
        }

        if (!doluKonum(ilanKampus)

                || !normalize(profilKampus)
                .equals(normalize(ilanKampus))) {

            return false;
        }

        String ilanUniId =
                deger(doc, "universiteId");

        if (katalogIdVar(profilUniversiteId)
                && katalogIdVar(ilanUniId)) {

            return profilUniversiteId.equals(
                    ilanUniId
            );
        }

        String ilanUni =
                deger(doc, "universite");

        return doluKonum(ilanUni)

                && normalize(profilUniversite)
                .equals(normalize(ilanUni));
    }

    private String ilanTuru(
            DocumentSnapshot doc) {

        String t = normalize(
                deger(doc, "tur")
        );

        switch (t) {

            case "kayip":
            case "kaybettim":
            case "kayip ilan":
            case "kayip ilani":
            case "kayip esya":

                return "kayip";

            case "bulunan":
            case "buldum":
            case "bulunan ilan":
            case "bulunan ilani":
            case "bulunan esya":

                return "bulunan";

            default:

                return "";
        }
    }

    // =====================================
    // AKTIF ILANLARI LISTELE VE ARA
    // =====================================

    private void ilanlariListele() {

        if (!ilanlarAcik) {

            return;
        }

        if (ilanlarYukleniyor) {

            bilgi("Güncel ilanlar yükleniyor...");

            return;
        }

        if (!ilanHatasi.isEmpty()) {

            bilgi(ilanHatasi);

            return;
        }

        listeyiTemizle();

        if (kampusFiltresi && !profilHazir) {

            bilgi(
                    profilFiltreHatasi.isEmpty()

                            ? "Kampüs bilgilerin doğrulanıyor..."

                            : profilFiltreHatasi
            );

            return;
        }

        String q = normalize(
                arama.getText().toString()
        );

        int count = 0;

        for (DocumentSnapshot doc : tumIlanlar) {

            // Kapanan ilanlar aramada da gorunmesin.

            if (!aktifIlan(doc)) {

                continue;
            }

            if (!seciliTur.isEmpty()
                    && !seciliTur.equals(ilanTuru(doc))) {

                continue;
            }

            if (kampusFiltresi
                    && !kampusEslesiyor(doc)) {

                continue;
            }

            String search =

                    deger(doc, "esyaAdi") + " "

                            + deger(doc, "tur") + " "

                            + deger(doc, "kategori") + " "

                            + deger(doc, "renk") + " "

                            + deger(doc, "universite") + " "

                            + deger(doc, "kampus") + " "

                            + deger(doc, "fakulte") + " "

                            + deger(doc, "konum") + " "

                            + deger(doc, "tarih") + " "

                            + deger(doc, "aciklama");

            if (!q.isEmpty()

                    && !normalize(search).contains(q)) {

                continue;
            }

            kart(doc);

            count++;
        }

        if (count == 0) {

            bilgi(
                    q.isEmpty()
                            && seciliTur.isEmpty()
                            && !kampusFiltresi

                            ? "Şu anda aktif ilan bulunmuyor."

                            : "Aramana ve filtrelerine uygun aktif ilan bulunamadı."
            );
        }

        sonucSayisi.setText(
                count + " ilan bulundu"
        );
    }

    // =====================================
    // ILAN KARTI
    // =====================================

    private void kart(DocumentSnapshot doc) {

        LinearLayout card =
                new LinearLayout(this);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                dp(17),
                dp(17),
                dp(17),
                dp(17)
        );

        GradientDrawable bg =
                new GradientDrawable();

        bg.setColor(Color.WHITE);

        bg.setCornerRadius(dp(18));

        bg.setStroke(
                dp(1),
                0xFFE8E1F5
        );

        card.setBackground(bg);

        card.setElevation(dp(2));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);

        p.bottomMargin = dp(15);

        ilanListesi.addView(card, p);

        // ILAN TURU

        TextView tur = new TextView(this);

        String t = ilanTuru(doc);

        tur.setText(

                "kayip".equals(t)

                        ? "🔎 Kayıp Eşya"

                        : "bulunan".equals(t)

                          ? "📦 Bulunan Eşya"

                          : "📋 İlan"
        );

        tur.setTextColor(MOR);

        tur.setTextSize(13);

        tur.setTypeface(
                null,
                Typeface.BOLD
        );

        card.addView(tur);

        // ESYA ADI

        TextView name = new TextView(this);

        name.setText(
                gorunen(doc, "esyaAdi")
        );

        name.setTextColor(0xFF1F2350);

        name.setTextSize(21);

        name.setTypeface(
                null,
                Typeface.BOLD
        );

        name.setPadding(
                0,
                dp(11),
                0,
                dp(8)
        );

        card.addView(name);

        // ILAN BILGILERI

        TextView info = new TextView(this);

        info.setText(

                "Kategori: "
                        + gorunen(doc, "kategori")

                        + "\nRenk: "
                        + gorunen(doc, "renk")

                        + "\nÜniversite: "
                        + gorunen(doc, "universite")

                        + "\nKampüs: "
                        + gorunen(doc, "kampus")
        );

        info.setTextColor(GRI);

        info.setTextSize(13);

        card.addView(info);

        // ILAN ACIKLAMASI

        String desc =
                deger(doc, "aciklama");

        if (!desc.isEmpty()) {

            TextView d = new TextView(this);

            d.setText(

                    "\n"

                            + (desc.length() > 110

                            ? desc.substring(0, 107) + "..."

                            : desc)
            );

            d.setTextSize(13);

            d.setTextColor(0xFF485173);

            card.addView(d);
        }

        // ILAN DETAY BUTONU

        TextView detail = new TextView(this);

        detail.setText(
                "İlanın Detaylarını Gör  ›"
        );

        detail.setTextSize(15);

        detail.setTextColor(MOR);

        detail.setTypeface(
                null,
                Typeface.BOLD
        );

        detail.setPadding(
                0,
                dp(18),
                0,
                dp(6)
        );

        card.addView(detail);

        View.OnClickListener click = v -> {

            Intent intent = new Intent(
                    this,
                    IlanDetayActivity.class
            );

            intent.putExtra(
                    "ilanId",
                    doc.getId()
            );

            try {

                startActivity(intent);

            } catch (ActivityNotFoundException e) {

                Toast.makeText(
                        this,
                        "İlan detay ekranı açılamadı.",
                        Toast.LENGTH_LONG
                ).show();
            }
        };

        detail.setOnClickListener(click);

        card.setOnClickListener(click);
    }

    // =====================================
    // BILGILENDIRME MESAJI
    // =====================================

    private void bilgi(String message) {

        listeyiTemizle();

        TextView t = new TextView(this);

        t.setText(message);

        t.setTextSize(15);

        t.setTextColor(GRI);

        t.setPadding(
                dp(12),
                dp(22),
                dp(12),
                dp(22)
        );

        ilanListesi.addView(t);
    }

    // =====================================
    // FIREBASE ALANLARINI OKU
    // =====================================

    private String deger(
            DocumentSnapshot doc,
            String key) {

        Object veri = doc.get(key);

        return veri instanceof String

                ? ((String) veri).trim()

                : "";
    }

    private String gorunen(
            DocumentSnapshot doc,
            String key) {

        String s = deger(doc, key);

        return s.isEmpty()

                ? "Belirtilmemiş"

                : s;
    }

    // =====================================
    // TURKCE KARAKTER NORMALLESTIRME
    // =====================================

    private String normalize(String value) {

        if (value == null) {

            return "";
        }

        String s = value.trim()

                .toLowerCase(Locale.ROOT)

                .replace('ı', 'i');

        s = Normalizer.normalize(
                s,
                Normalizer.Form.NFD
        ).replaceAll(
                "\\p{M}",
                ""
        );

        return s.replaceAll(
                "[^a-z0-9]+",
                " "
        ).trim().replaceAll(
                "\\s+",
                " "
        );
    }
}
