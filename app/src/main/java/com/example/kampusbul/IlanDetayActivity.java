package com.example.kampusbul;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IlanDetayActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;

    private FirebaseFirestore firestore;

    private TextView tvDetayBaslik;
    private TextView tvDetayTur;
    private TextView tvDetayEsyaAdi;
    private TextView tvDetayKategori;
    private TextView tvDetayRenk;
    private TextView tvDetayTarih;
    private TextView tvDetayUniversite;
    private TextView tvDetayKampus;
    private TextView tvDetayFakulte;
    private TextView tvDetayAciklama;
    private TextView tvDetayDurum;

    private Button btnIlanSahibineMesaj;
    private Button btnProfilGor;

    private boolean otomatikSohbetBaslat = false;
    private boolean otomatikProfilGoster = false;
    private boolean sohbetAciliyor = false;

    private String ilanId;
    private String kayipIlanId;
    private String bulunanIlanId;

    private int yuklemeSurumu = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_ilan_detay);

        firestore = FirebaseFirestore.getInstance();

        tvDetayBaslik = findViewById(R.id.tvDetayBaslik);
        tvDetayTur = findViewById(R.id.tvDetayTur);
        tvDetayEsyaAdi = findViewById(R.id.tvDetayEsyaAdi);
        tvDetayKategori = findViewById(R.id.tvDetayKategori);
        tvDetayRenk = findViewById(R.id.tvDetayRenk);
        tvDetayTarih = findViewById(R.id.tvDetayTarih);
        tvDetayUniversite = findViewById(R.id.tvDetayUniversite);
        tvDetayKampus = findViewById(R.id.tvDetayKampus);
        tvDetayFakulte = findViewById(R.id.tvDetayFakulte);
        tvDetayAciklama = findViewById(R.id.tvDetayAciklama);
        tvDetayDurum = findViewById(R.id.tvDetayDurum);

        btnIlanSahibineMesaj =
                findViewById(R.id.btnIlanSahibineMesaj);

        findViewById(R.id.btnGeri)
                .setOnClickListener(v -> finish());

        btnIlanSahibineMesaj.setVisibility(View.GONE);

        profilButonuOlustur();

        ilanId =
                getIntent().getStringExtra("ilanId");

        kayipIlanId =
                getIntent().getStringExtra("kayipIlanId");

        bulunanIlanId =
                getIntent().getStringExtra("bulunanIlanId");

        if (savedInstanceState == null) {

            otomatikSohbetBaslat =
                    getIntent().getBooleanExtra(
                            "sohbetBaslat", false);

            otomatikProfilGoster =
                    getIntent().getBooleanExtra(
                            "profilGoster", false);
        }
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (!gecerliId(ilanId)) {

            tvDetayDurum.setText(
                    "İlan kimliği bulunamadı.");

            return;
        }

        ilanYukle(ilanId);
    }

    @Override
    protected void onDestroy() {

        yuklemeSurumu++;

        super.onDestroy();
    }

    // PROFIL BUTONU

    private void profilButonuOlustur() {

        if (!(btnIlanSahibineMesaj.getParent()
                instanceof ViewGroup)) {

            return;
        }

        ViewGroup parent =
                (ViewGroup) btnIlanSahibineMesaj.getParent();

        if (!(parent instanceof LinearLayout)) {
            return;
        }

        LinearLayout container =
                (LinearLayout) parent;

        btnProfilGor = new Button(this);

        btnProfilGor.setText(
                "👤 Kullanıcının Profilini Gör");

        btnProfilGor.setAllCaps(false);
        btnProfilGor.setTextColor(MOR);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);

        p.topMargin = dp(8);

        int index =
                container.indexOfChild(btnIlanSahibineMesaj);

        container.addView(
                btnProfilGor, index + 1, p);

        btnProfilGor.setVisibility(View.GONE);
    }

    // YARDIMCI METOTLAR

    private int dp(int n) {

        return Math.round(
                n * getResources()
                        .getDisplayMetrics().density);
    }

    private boolean gecerliId(String id) {

        return id != null
                && !id.trim().isEmpty()
                && !id.contains("/");
    }

    private String hamDeger(
            DocumentSnapshot belge,
            String alan) {

        Object veri = belge.get(alan);

        return veri instanceof String
                ? ((String) veri).trim()
                : "";
    }

    private String deger(
            DocumentSnapshot belge,
            String alan) {

        String veri = hamDeger(belge, alan);

        return veri.isEmpty()
                ? "Belirtilmemiş"
                : veri;
    }

    private void mesajGoster(String mesaj) {

        if (!ekranGecerli()) {
            return;
        }

        Toast.makeText(
                this,
                mesaj,
                Toast.LENGTH_LONG).show();
    }

    private boolean ekranGecerli() {

        return !isFinishing() && !isDestroyed();
    }

    private boolean oturumGecerli(String uid) {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        return ekranGecerli()
                && user != null
                && uid.equals(user.getUid());
    }

    // AKTIF ILAN KONTROLU
    // ESLESMELER VE SOHBET EKRANLARI DA KULLANIR

    static boolean aktifMi(DocumentSnapshot ilan) {

        if (ilan == null || !ilan.exists()) {
            return false;
        }

        if (ilan.contains("durum")
                && !"aktif".equals(ilan.get("durum"))) {

            return false;
        }

        if (Boolean.FALSE.equals(ilan.get("aktif"))
                || Boolean.FALSE.equals(ilan.get("yayinda"))) {

            return false;
        }

        String[] bayraklar = {

                "silindi",
                "silinmis",
                "kaldirildi",
                "arsivlendi",
                "tamamlandi",
                "teslimEdildi",
                "teslimAlindi"
        };

        for (String alan : bayraklar) {

            if (Boolean.TRUE.equals(ilan.get(alan))) {
                return false;
            }
        }

        String[] durumAlanlari = {

                "ilanDurumu",
                "teslimDurumu",
                "teslimatDurumu"
        };

        for (String alan : durumAlanlari) {

            Object veri = ilan.get(alan);

            if (veri instanceof String) {

                String durum =
                        EslesmeMotoru.temizle((String) veri);

                if (Arrays.asList(

                        "teslim edildi",
                        "teslim alindi",
                        "tamamlandi",
                        "onaylandi",
                        "silindi",
                        "silinmis",
                        "kaldirildi",
                        "arsivlendi",
                        "pasif",
                        "kapali",
                        "iptal",
                        "iptal edildi"

                ).contains(durum)) {

                    return false;
                }
            }
        }

        return true;
    }

    // ILANI FIREBASE'DEN GETIR

    private void ilanYukle(String id) {

        final int surum = ++yuklemeSurumu;

        btnIlanSahibineMesaj.setVisibility(View.GONE);

        if (btnProfilGor != null) {

            btnProfilGor.setVisibility(View.GONE);
        }

        tvDetayDurum.setText(
                "İlan bilgileri yükleniyor...");

        firestore.collection("ilanlar")
                .document(id)
                .get(Source.SERVER)

                .addOnSuccessListener(belge -> {

                    if (!ekranGecerli()
                            || surum != yuklemeSurumu) {

                        return;
                    }

                    if (!belge.exists()) {

                        tvDetayDurum.setText(
                                "Bu ilan bulunamadı veya silinmiş.");

                        return;
                    }

                    ilanBilgileriniGoster(belge);
                })

                .addOnFailureListener(e -> {

                    if (ekranGecerli()
                            && surum == yuklemeSurumu) {

                        tvDetayDurum.setText(
                                "İlan yüklenemedi: "
                                        + e.getMessage());
                    }
                });
    }

    // ILAN DETAY BILGILERI

    private void ilanBilgileriniGoster(
            DocumentSnapshot ilan) {

        String tur = hamDeger(ilan, "tur");

        String turYazisi =
                "kayip".equals(tur)
                        ? "🔎 Kayıp Eşya"
                        : "bulunan".equals(tur)
                          ? "📦 Bulunan Eşya"
                          : "📋 İlan";

        tvDetayBaslik.setText(deger(ilan, "esyaAdi"));
        tvDetayTur.setText(turYazisi);
        tvDetayEsyaAdi.setText(deger(ilan, "esyaAdi"));
        tvDetayKategori.setText(deger(ilan, "kategori"));
        tvDetayRenk.setText(deger(ilan, "renk"));
        tvDetayTarih.setText(deger(ilan, "tarih"));
        tvDetayUniversite.setText(deger(ilan, "universite"));
        tvDetayKampus.setText(deger(ilan, "kampus"));
        tvDetayFakulte.setText(deger(ilan, "fakulte"));
        tvDetayAciklama.setText(deger(ilan, "aciklama"));

        FirebaseUser kullanici =
                FirebaseAuth.getInstance().getCurrentUser();

        if (kullanici == null) {

            tvDetayDurum.setText(
                    "Önce hesabına giriş yapmalısın.");

            return;
        }

        String benimUid = kullanici.getUid();

        String ilanSahibiUid =
                hamDeger(ilan, "kullaniciId");

        if (!gecerliId(ilanSahibiUid)) {

            tvDetayDurum.setText(
                    "İlan sahibi bulunamadı.");

            return;
        }

        boolean aktif = aktifMi(ilan);

        if (benimUid.equals(ilanSahibiUid)) {

            tvDetayDurum.setText(

                    aktif
                            ? "Bu ilan sana ait."
                            : "Bu ilan artık aktif değil.");

            return;
        }

        // PROFIL GORUNTULEME

        if (btnProfilGor != null) {

            btnProfilGor.setVisibility(View.VISIBLE);

            btnProfilGor.setOnClickListener(v ->

                    profilAc(ilanSahibiUid, benimUid));
        }

        // MESAJLASMA

        if (aktif) {

            tvDetayDurum.setText(
                    "İlan sahibiyle iletişime geçebilirsin.");

            btnIlanSahibineMesaj.setText(
                    "💬 Kullanıcıyla İletişime Geç");

        } else {

            tvDetayDurum.setText(
                    "Bu ilan artık aktif değil.");

            btnIlanSahibineMesaj.setText(
                    "Mevcut Sohbeti Aç");
        }

        btnIlanSahibineMesaj.setEnabled(!sohbetAciliyor);
        btnIlanSahibineMesaj.setVisibility(View.VISIBLE);

        btnIlanSahibineMesaj.setOnClickListener(v -> {

            // XML yapısı profil butonuna uygun değilse
            // iki işlemi seçim penceresinde göster.

            if (btnProfilGor == null) {

                new AlertDialog.Builder(this)

                        .setTitle("İlan sahibi")

                        .setItems(
                                new String[]{
                                        "Kullanıcıyla İletişime Geç",
                                        "Kullanıcının Profilini Gör"
                                },

                                (dialog, which) -> {

                                    if (which == 0) {

                                        sohbetAc(ilan);

                                    } else {

                                        profilAc(
                                                ilanSahibiUid,
                                                benimUid);
                                    }
                                })
                        .show();

            } else {

                sohbetAc(ilan);
            }
        });

        // ESKI PROFIL BAGLANTILARIYLA UYUMLULUK

        if (otomatikProfilGoster) {

            otomatikProfilGoster = false;

            profilAc(ilanSahibiUid, benimUid);

        } else if (otomatikSohbetBaslat) {

            otomatikSohbetBaslat = false;

            sohbetAc(ilan);
        }
    }

    // GERCEK KULLANICI PROFILINI AC

    private void profilAc(
            String digerUid,
            String benimUid) {

        if (!oturumGecerli(benimUid)) {

            mesajGoster(
                    "Kullanıcı oturumu değişti.");

            return;
        }

        if (!gecerliId(digerUid)
                || benimUid.equals(digerUid)) {

            return;
        }

        Intent intent = new Intent(
                this,
                KullaniciProfilActivity.class);

        intent.putExtra("kullaniciId", digerUid);
        intent.putExtra("hedefUid", digerUid);

        startActivity(intent);
    }

    // MEVCUT SOHBETI BUL VEYA YENI SOHBET OLUSTUR

    private void sohbetAc(DocumentSnapshot ilan) {

        if (sohbetAciliyor) {
            return;
        }

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {

            mesajGoster("Önce giriş yapmalısın.");

            return;
        }

        String benimUid = user.getUid();

        String digerUid =
                hamDeger(ilan, "kullaniciId");

        if (!gecerliId(digerUid)
                || benimUid.equals(digerUid)) {

            mesajGoster("Geçersiz sohbet isteği.");

            return;
        }

        sohbetAciliyor = true;

        btnIlanSahibineMesaj.setEnabled(false);

        tvDetayDurum.setText(
                "Mevcut sohbet kontrol ediliyor...");

        firestore.collection("sohbetler")

                .whereArrayContains(
                        "katilimcilar", benimUid)

                .get(Source.SERVER)

                .addOnSuccessListener(sonuc -> {

                    if (!oturumGecerli(benimUid)) {

                        sohbetIslemiBitti();

                        return;
                    }

                    for (DocumentSnapshot sohbet :
                            sonuc.getDocuments()) {

                        if (!katilimcilarGecerli(
                                sohbet, benimUid, digerUid)) {

                            continue;
                        }

                        if (ilgiliSohbetMi(
                                sohbet, ilan.getId())) {

                            sohbetIslemiBitti();

                            sohbeteGit(
                                    sohbet.getId(),
                                    digerUid,
                                    hamDeger(ilan, "esyaAdi"));

                            return;
                        }
                    }

                    // Kapanan ilanlar için yeni sohbet açılmaz.

                    if (!aktifMi(ilan)) {

                        sohbetHatasi(
                                "Bu ilana ait mevcut sohbet bulunamadı.");

                        return;
                    }

                    firestore.collection("ilanlar")
                            .document(ilan.getId())
                            .get(Source.SERVER)

                            .addOnSuccessListener(guncel -> {

                                if (!oturumGecerli(benimUid)) {

                                    sohbetIslemiBitti();

                                    return;
                                }

                                if (!aktifMi(guncel)

                                        || !digerUid.equals(
                                        hamDeger(
                                                guncel,
                                                "kullaniciId"))) {

                                    sohbetHatasi(
                                            "Bu ilan artık aktif değil.");

                                    return;
                                }

                                yeniSohbetOlustur(
                                        guncel,
                                        benimUid,
                                        digerUid);
                            })

                            .addOnFailureListener(e ->

                                    sohbetHatasi(
                                            "İlan doğrulanamadı: "
                                                    + e.getMessage()));
                })

                .addOnFailureListener(e ->

                        sohbetHatasi(
                                "Sohbetler okunamadı: "
                                        + e.getMessage()));
    }

    // SOHBET KATILIMCILARI

    private boolean katilimcilarGecerli(
            DocumentSnapshot sohbet,
            String benimUid,
            String digerUid) {

        Object veri = sohbet.get("katilimcilar");

        if (!(veri instanceof List)) {
            return false;
        }

        List<?> liste = (List<?>) veri;

        return liste.size() == 2
                && liste.contains(benimUid)
                && liste.contains(digerUid);
    }

    private boolean ilgiliSohbetMi(
            DocumentSnapshot sohbet,
            String hedefIlanId) {

        String sohbetIlanId =
                hamDeger(sohbet, "ilanId");

        String sohbetKayip =
                hamDeger(sohbet, "kayipIlanId");

        String sohbetBulunan =
                hamDeger(sohbet, "bulunanIlanId");

        if (gecerliId(kayipIlanId)
                && gecerliId(bulunanIlanId)) {

            if (kayipIlanId.equals(sohbetKayip)
                    && bulunanIlanId.equals(sohbetBulunan)) {

                return true;
            }

            return kayipIlanId.equals(sohbetIlanId)
                    || bulunanIlanId.equals(sohbetIlanId);
        }

        return hedefIlanId.equals(sohbetIlanId)
                || hedefIlanId.equals(sohbetKayip)
                || hedefIlanId.equals(sohbetBulunan);
    }

    // FIREBASE SOHBET BELGESI

    private void yeniSohbetOlustur(
            DocumentSnapshot ilan,
            String benimUid,
            String digerUid) {

        String sohbetId =
                "ilan_" + ilan.getId()
                        + "_u_" + benimUid;

        DocumentReference sohbetRef =
                firestore.collection("sohbetler")
                        .document(sohbetId);

        Map<String, Object> yeniSohbet =
                new HashMap<>();

        yeniSohbet.put("ilanId", ilan.getId());

        yeniSohbet.put("ilanSahibiId", digerUid);

        yeniSohbet.put("baslatanId", benimUid);

        yeniSohbet.put(
                "katilimcilar",
                Arrays.asList(benimUid, digerUid));

        yeniSohbet.put(
                "esyaAdi",
                hamDeger(ilan, "esyaAdi"));

        yeniSohbet.put(
                "olusturmaZamani",
                FieldValue.serverTimestamp());

        sohbetRef.set(yeniSohbet)

                .addOnSuccessListener(bos -> {

                    sohbetIslemiBitti();

                    if (!oturumGecerli(benimUid)) {
                        return;
                    }

                    sohbeteGit(
                            sohbetId,
                            digerUid,
                            hamDeger(ilan, "esyaAdi"));
                })

                .addOnFailureListener(yazmaHatasi -> {

                    if (!oturumGecerli(benimUid)) {

                        sohbetIslemiBitti();

                        return;
                    }

                    // Bu sırada sohbet oluşturulmuş olabilir.

                    sohbetRef.get(Source.SERVER)

                            .addOnSuccessListener(mevcut -> {

                                if (!oturumGecerli(benimUid)) {

                                    sohbetIslemiBitti();

                                    return;
                                }

                                if (mevcut.exists()

                                        && katilimcilarGecerli(
                                        mevcut,
                                        benimUid,
                                        digerUid)

                                        && ilan.getId().equals(
                                        hamDeger(mevcut, "ilanId"))) {

                                    sohbetIslemiBitti();

                                    sohbeteGit(
                                            sohbetId,
                                            digerUid,
                                            hamDeger(ilan, "esyaAdi"));

                                } else {

                                    sohbetHatasi(
                                            "Sohbet oluşturulamadı: "
                                                    + yazmaHatasi.getMessage());
                                }
                            })

                            .addOnFailureListener(e ->

                                    sohbetHatasi(
                                            "Sohbet açılamadı: "
                                                    + yazmaHatasi.getMessage()));
                });
    }

    private void sohbetIslemiBitti() {

        sohbetAciliyor = false;

        btnIlanSahibineMesaj.setEnabled(true);
    }

    private void sohbetHatasi(String mesaj) {

        sohbetIslemiBitti();

        if (!ekranGecerli()) {
            return;
        }

        tvDetayDurum.setText(mesaj);

        mesajGoster(mesaj);
    }

    // SOHBET EKRANINI AC

    private void sohbeteGit(
            String sohbetId,
            String digerUid,
            String esyaAdi) {

        if (!ekranGecerli()) {
            return;
        }

        tvDetayDurum.setText(
                "Sohbet açılıyor...");

        Intent intent = new Intent(
                this, SohbetActivity.class);

        intent.putExtra("sohbetId", sohbetId);
        intent.putExtra("digerUid", digerUid);
        intent.putExtra("esyaAdi", esyaAdi);

        startActivity(intent);
    }
}