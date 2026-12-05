package com.example.kampusbul;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Source;

import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QrActivity extends AppCompatActivity {

    private ImageView imgQrKod;
    private TextView tvQrBilgi;
    private Button btnIslem;

    private FirebaseFirestore firestore;

    private DocumentReference kayipRef;
    private DocumentReference bulunanRef;

    private String uid;
    private String kayipIlanId;
    private String bulunanIlanId;
    private String teslimId;

    private boolean bulanMi = false;
    private boolean ekranAktif = false;
    private boolean islemYapiliyor = false;
    private boolean teslimTamamlandi = false;

    private ListenerRegistration teslimDinleyici;

    private static final String QR_ON_EK =
            "KAMPUSBUL_TESLIM:";

    // QR KOD OKUYUCU

    private final ActivityResultLauncher<ScanOptions>
            qrOkuyucu = registerForActivityResult(
            new ScanContract(),
            sonuc -> {

                String veri = sonuc.getContents();

                if (veri != null) {

                    qrKontrolEt(veri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_qr);

        firestore = FirebaseFirestore.getInstance();

        imgQrKod = findViewById(R.id.imgQrKod);
        tvQrBilgi = findViewById(R.id.tvQrBilgi);

        imgQrKod.setVisibility(View.GONE);

        FirebaseUser kullanici =
                FirebaseAuth.getInstance()
                        .getCurrentUser();

        if (kullanici == null) {

            tvQrBilgi.setText(
                    "Önce giriş yapmalısınız."
            );

            return;
        }

        uid = kullanici.getUid();

        kayipIlanId =
                getIntent().getStringExtra(
                        "kayipIlanId"
                );

        bulunanIlanId =
                getIntent().getStringExtra(
                        "bulunanIlanId"
                );

        if (!gecerliId(kayipIlanId)
                || !gecerliId(bulunanIlanId)
                || kayipIlanId.equals(bulunanIlanId)) {

            tvQrBilgi.setText(
                    "Eşleşme bilgisi bulunamadı. "
                            + "Akıllı Eşleşmeler ekranından tekrar deneyin."
            );

            return;
        }

        kayipRef = firestore.collection("ilanlar")
                .document(kayipIlanId);

        bulunanRef = firestore.collection("ilanlar")
                .document(bulunanIlanId);

        if (savedInstanceState != null) {

            teslimId =
                    savedInstanceState.getString(
                            "teslimId"
                    );
        }

        // Mevcut XML'e işlem butonu ekle

        LinearLayout container =
                (LinearLayout) tvQrBilgi.getParent();

        btnIslem = new Button(this);

        btnIslem.setAllCaps(false);

        btnIslem.setTextSize(16);

        btnIslem.setText("Kontrol ediliyor...");

        btnIslem.setEnabled(false);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(12);

        btnIslem.setLayoutParams(params);

        container.addView(btnIslem);

        kullaniciRolunuKontrolEt();
    }

    @Override
    protected void onStart() {

        super.onStart();

        ekranAktif = true;

        if (bulanMi
                && teslimId != null
                && !teslimTamamlandi) {

            teslimiDinle();
        }
    }

    @Override
    protected void onStop() {

        ekranAktif = false;

        dinleyiciyiKapat();

        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(
            Bundle outState) {

        outState.putString(
                "teslimId",
                teslimId
        );

        super.onSaveInstanceState(outState);
    }

    // KULLANICININ İLAN SAHİBİ OLUP OLMADIĞINI KONTROL ET

    private void kullaniciRolunuKontrolEt() {

        tvQrBilgi.setText(
                "İlan sahipleri doğrulanıyor..."
        );

        kayipRef.get(Source.SERVER)

                .addOnSuccessListener(kayip -> {

                    bulunanRef.get(Source.SERVER)

                            .addOnSuccessListener(bulunan -> {

                                if (isFinishing()
                                        || isDestroyed()
                                        || teslimTamamlandi) {

                                    return;
                                }

                                if (!oturumGecerliMi()) {

                                    hataGoster(
                                            "Kullanıcı oturumu değişti."
                                    );

                                    return;
                                }

                                if (!kayip.exists()
                                        || !bulunan.exists()) {

                                    hataGoster(
                                            "İlanlardan biri bulunamadı."
                                    );

                                    return;
                                }

                                String kayipUid =
                                        kayip.getString(
                                                "kullaniciId"
                                        );

                                String bulunanUid =
                                        bulunan.getString(
                                                "kullaniciId"
                                        );

                                if (!ilanSahipleriGecerli(
                                        kayip, bulunan)) {

                                    hataGoster(
                                            "Geçersiz ilan eşleşmesi."
                                    );

                                    return;
                                }

                                if (!uid.equals(kayipUid)
                                        && !uid.equals(bulunanUid)) {

                                    hataGoster(
                                            "Bu teslim işlemi size ait değil."
                                    );

                                    return;
                                }

                                bulanMi =
                                        uid.equals(bulunanUid);

                                // Daha önce aynı teslim tamamlandı mı?

                                String kayipTeslimId =
                                        kayip.getString(
                                                "teslimId"
                                        );

                                String bulunanTeslimId =
                                        bulunan.getString(
                                                "teslimId"
                                        );

                                if ("teslim_edildi".equals(
                                        kayip.getString("durum"))

                                        && "teslim_edildi".equals(
                                        bulunan.getString("durum"))

                                        && kayipTeslimId != null

                                        && kayipTeslimId.equals(
                                        bulunanTeslimId)) {

                                    teslimBasarili();

                                    return;
                                }

                                if (!aktifMi(kayip)
                                        || !aktifMi(bulunan)) {

                                    hataGoster(
                                            "Bu ilanlardan biri artık aktif değil."
                                    );

                                    return;
                                }

                                if (!islemYapiliyor) {

                                    islemButonunuHazirla();
                                }

                            })

                            .addOnFailureListener(e ->

                                    hataGoster(
                                            "Bulunan ilan okunamadı: "
                                                    + e.getMessage()
                                    )
                            );

                })

                .addOnFailureListener(e ->

                        hataGoster(
                                "Kayıp ilan okunamadı: "
                                        + e.getMessage()
                        )
                );
    }

    // BULAN VE KAYBEDEN KİŞİYE FARKLI BUTON GÖSTER

    private void islemButonunuHazirla() {

        btnIslem.setEnabled(true);

        if (bulanMi) {

            tvQrBilgi.setText(
                    "Eşyayı sahibine teslim ederken "
                            + "tek kullanımlık QR kod oluşturun."
            );

            btnIslem.setText(
                    "Teslim QR Kodu Oluştur"
            );

            btnIslem.setOnClickListener(v ->
                    qrOlustur()
            );

            if (teslimId != null && ekranAktif) {

                teslimiDinle();
            }

        } else {

            imgQrKod.setVisibility(View.GONE);

            tvQrBilgi.setText(
                    "Eşyanızı teslim aldığınızda "
                            + "karşı tarafın QR kodunu okutun."
            );

            btnIslem.setText(
                    "Teslim QR Kodu Okut"
            );

            btnIslem.setOnClickListener(v ->
                    kamerayiAc()
            );
        }
    }

    // TEK KULLANIMLIK QR KOD OLUŞTUR

    private void qrOlustur() {

        if (islemYapiliyor
                || teslimTamamlandi
                || !oturumGecerliMi()) {

            return;
        }

        islemYapiliyor = true;

        btnIslem.setEnabled(false);

        imgQrKod.setVisibility(View.GONE);

        tvQrBilgi.setText(
                "Güvenli teslim kodu hazırlanıyor..."
        );

        dinleyiciyiKapat();

        String yeniId =
                UUID.randomUUID().toString();

        DocumentReference teslimRef =
                firestore.collection("teslimler")
                        .document(yeniId);

        firestore.runTransaction(transaction -> {

            DocumentSnapshot kayip =
                    transaction.get(kayipRef);

            DocumentSnapshot bulunan =
                    transaction.get(bulunanRef);

            if (!aktifMi(kayip)
                    || !aktifMi(bulunan)) {

                throw hata(
                        "İlanlardan biri artık aktif değil."
                );
            }

            if (!ilanSahipleriGecerli(
                    kayip, bulunan)) {

                throw hata(
                        "Geçersiz ilan eşleşmesi."
                );
            }

            String kayipUid =
                    kayip.getString("kullaniciId");

            String bulunanUid =
                    bulunan.getString("kullaniciId");

            if (!uid.equals(bulunanUid)) {

                throw hata(
                        "QR kodu yalnızca eşyayı bulan kişi oluşturabilir."
                );
            }

            Map<String, Object> teslim =
                    new HashMap<>();

            teslim.put(
                    "kayipIlanId",
                    kayipIlanId
            );

            teslim.put(
                    "bulunanIlanId",
                    bulunanIlanId
            );

            teslim.put(
                    "kayipUid",
                    kayipUid
            );

            teslim.put(
                    "bulunanUid",
                    bulunanUid
            );

            teslim.put(
                    "kullanildi",
                    false
            );

            // Telefon saati yerine Firebase sunucu zamanı

            teslim.put(
                    "olusturmaZamani",
                    FieldValue.serverTimestamp()
            );

            transaction.set(
                    teslimRef,
                    teslim
            );

            return yeniId;

        }).addOnSuccessListener(id -> {

            islemYapiliyor = false;

            teslimId = id;

            btnIslem.setEnabled(true);

            btnIslem.setText(
                    "Yeni QR Kodu Oluştur"
            );

            qrGoster(id);

            if (ekranAktif) {

                teslimiDinle();
            }

        }).addOnFailureListener(e -> {

            islemYapiliyor = false;

            btnIslem.setEnabled(true);

            tvQrBilgi.setText(
                    "QR kod oluşturulamadı.\n\n"
                            + e.getMessage()
            );
        });
    }

    // QR GÖRSELİNİ OLUŞTUR

    private void qrGoster(String id) {

        if (teslimTamamlandi) {
            return;
        }

        try {

            BarcodeEncoder encoder =
                    new BarcodeEncoder();

            imgQrKod.setImageBitmap(

                    encoder.encodeBitmap(

                            QR_ON_EK + id,

                            BarcodeFormat.QR_CODE,

                            800,

                            800
                    )
            );

            imgQrKod.setVisibility(
                    View.VISIBLE
            );

            tvQrBilgi.setTextColor(
                    0xFF1E3A5F
            );

            tvQrBilgi.setText(

                    "Güvenli teslim QR kodu hazır.\n\n"

                            + "Geçerlilik süresi: 10 dakika.\n"

                            + "Tek kullanımlıktır.\n\n"

                            + "Eşyanın sahibine bu kodu okutun."
            );

        } catch (Exception e) {

            tvQrBilgi.setText(
                    "QR görseli oluşturulamadı: "
                            + e.getMessage()
            );
        }
    }

    // TESLİM DURUMUNU GERÇEK ZAMANLI DİNLE

    private void teslimiDinle() {

        if (teslimId == null
                || teslimTamamlandi
                || !ekranAktif) {

            return;
        }

        dinleyiciyiKapat();

        teslimDinleyici =
                firestore.collection("teslimler")
                        .document(teslimId)

                        .addSnapshotListener(

                                MetadataChanges.INCLUDE,

                                (belge, hata) -> {

                                    if (teslimTamamlandi) {
                                        return;
                                    }

                                    if (hata != null) {

                                        tvQrBilgi.setText(
                                                "Teslim durumu alınamadı: "
                                                        + hata.getMessage()
                                        );

                                        return;
                                    }

                                    if (belge == null
                                            || !belge.exists()) {

                                        return;
                                    }

                                    // Yalnızca sunucudan onaylanan
                                    // işlemleri tamamlanmış kabul et

                                    if (belge.getMetadata()
                                            .isFromCache()

                                            || belge.getMetadata()
                                            .hasPendingWrites()) {

                                        return;
                                    }

                                    if (Boolean.TRUE.equals(
                                            belge.getBoolean(
                                                    "kullanildi"
                                            ))) {

                                        teslimBasarili();

                                    } else {

                                        qrGoster(teslimId);
                                    }
                                }
                        );
    }

    // TELEFON KAMERASINI AÇ

    private void kamerayiAc() {

        if (islemYapiliyor
                || teslimTamamlandi
                || !oturumGecerliMi()) {

            return;
        }

        ScanOptions options =
                new ScanOptions();

        options.setDesiredBarcodeFormats(
                ScanOptions.QR_CODE
        );

        options.setPrompt(
                "KampüsBul teslim QR kodunu kameraya gösterin."
        );

        options.setBeepEnabled(true);

        options.setOrientationLocked(false);

        qrOkuyucu.launch(options);
    }

    // OKUTULAN QR KODU KONTROL ET

    private void qrKontrolEt(String veri) {

        if (teslimTamamlandi
                || islemYapiliyor
                || kayipRef == null
                || bulunanRef == null
                || !oturumGecerliMi()) {

            return;
        }

        if (veri == null
                || !veri.startsWith(QR_ON_EK)) {

            tvQrBilgi.setText(
                    "Bu QR kod KampüsBul teslim kodu değil."
            );

            return;
        }

        String id =
                veri.substring(
                        QR_ON_EK.length()
                );

        if (!id.matches(

                "[0-9a-fA-F]{8}-"

                        + "[0-9a-fA-F]{4}-"

                        + "[0-9a-fA-F]{4}-"

                        + "[0-9a-fA-F]{4}-"

                        + "[0-9a-fA-F]{12}"

        )) {

            tvQrBilgi.setText(
                    "Geçersiz teslim kodu."
            );

            return;
        }

        // Kullanıcıdan fiziksel teslim onayı al

        new AlertDialog.Builder(this)

                .setTitle(
                        "Teslimi Onayla"
                )

                .setMessage(

                        "Eşyanızı gerçekten teslim aldınız mı?\n\n"

                                + "Onay verdiğinizde kayıp ve bulunan "
                                + "ilanları otomatik olarak kapatılacaktır.\n\n"

                                + "Bu işlem geri alınamaz."
                )

                .setNegativeButton(
                        "Vazgeç",
                        null
                )

                .setPositiveButton(

                        "Teslim Aldım",

                        (dialog, which) ->

                                teslimiTamamla(id)
                )

                .show();
    }

    // FIREBASE ÜZERİNDEN TESLİMİ TAMAMLA

    private void teslimiTamamla(String id) {

        if (islemYapiliyor
                || teslimTamamlandi
                || !oturumGecerliMi()) {

            return;
        }

        islemYapiliyor = true;

        btnIslem.setEnabled(false);

        tvQrBilgi.setText(
                "Teslim Firebase üzerinden doğrulanıyor..."
        );

        DocumentReference teslimRef =
                firestore.collection("teslimler")
                        .document(id);

        firestore.runTransaction(transaction -> {

            // Önce bütün belgeleri oku

            DocumentSnapshot teslim =
                    transaction.get(teslimRef);

            DocumentSnapshot kayip =
                    transaction.get(kayipRef);

            DocumentSnapshot bulunan =
                    transaction.get(bulunanRef);

            // QR kaydı mevcut mu?

            if (!teslim.exists()) {

                throw hata(
                        "Teslim kodu bulunamadı."
                );
            }

            // QR daha önce kullanılmış mı?

            if (!Boolean.FALSE.equals(
                    teslim.getBoolean("kullanildi"))) {

                throw hata(
                        "Bu QR kod daha önce kullanılmış "
                                + "veya geçersiz."
                );
            }

            // Okutan kişi gerçekten eşya sahibi mi?

            if (!uid.equals(
                    teslim.getString("kayipUid"))) {

                throw hata(
                        "Bu teslim kodu size ait değil."
                );
            }

            // QR doğru eşleşmeye mi ait?

            if (!kayipIlanId.equals(
                    teslim.getString("kayipIlanId"))

                    || !bulunanIlanId.equals(
                    teslim.getString("bulunanIlanId"))) {

                throw hata(
                        "QR kod başka bir eşleşmeye ait."
                );
            }

            // İlanlar halen aktif mi?

            if (!aktifMi(kayip)
                    || !aktifMi(bulunan)) {

                throw hata(
                        "İlanlardan biri daha önce kapatılmış."
                );
            }

            // İlan sahipleri geçerli mi?

            if (!ilanSahipleriGecerli(
                    kayip, bulunan)) {

                throw hata(
                        "İlan bilgileri doğrulanamadı."
                );
            }

            String kayipUid =
                    kayip.getString("kullaniciId");

            String bulunanUid =
                    bulunan.getString("kullaniciId");

            if (!uid.equals(kayipUid)

                    || !bulunanUid.equals(
                    teslim.getString("bulunanUid"))) {

                throw hata(
                        "İlan sahipleri doğrulanamadı."
                );
            }

            /*
             * QR kodunun 10 dakikalık süresi
             * Firebase Firestore Rules tarafından
             * sunucu saati kullanılarak denetlenecek.
             */

            // Her iki ilan için kapanış bilgileri

            Map<String, Object> kapanis =
                    new HashMap<>();

            kapanis.put(
                    "durum",
                    "teslim_edildi"
            );

            kapanis.put(
                    "teslimId",
                    id
            );

            kapanis.put(
                    "teslimZamani",
                    FieldValue.serverTimestamp()
            );

            // Kayıp ilanını kapat

            transaction.update(
                    kayipRef,
                    kapanis
            );

            // Bulunan ilanını kapat

            transaction.update(
                    bulunanRef,
                    kapanis
            );

            // QR kodunu kullanılmış olarak işaretle

            Map<String, Object> teslimGuncelle =
                    new HashMap<>();

            teslimGuncelle.put(
                    "kullanildi",
                    true
            );

            teslimGuncelle.put(
                    "teslimZamani",
                    FieldValue.serverTimestamp()
            );

            transaction.update(
                    teslimRef,
                    teslimGuncelle
            );

            return true;

        }).addOnSuccessListener(sonuc -> {

            islemYapiliyor = false;

            teslimId = id;

            teslimBasarili();

        }).addOnFailureListener(e -> {

            islemYapiliyor = false;

            btnIslem.setEnabled(true);

            tvQrBilgi.setTextColor(
                    0xFFB91C1C
            );

            tvQrBilgi.setText(

                    "Teslim tamamlanamadı.\n\n"

                            + "QR kodun süresi dolmuş, "
                            + "kullanılmış veya geçersiz olabilir.\n\n"

                            + e.getMessage()
            );
        });
    }

    // TESLİM BAŞARILI EKRANI

    private void teslimBasarili() {

        teslimTamamlandi = true;

        islemYapiliyor = false;

        dinleyiciyiKapat();

        imgQrKod.setVisibility(
                View.GONE
        );

        tvQrBilgi.setTextColor(
                0xFF16803C
        );

        tvQrBilgi.setTextSize(18);

        tvQrBilgi.setText(

                "✓ TESLİM BAŞARIYLA TAMAMLANDI\n\n"

                        + "Eşya sahibine teslim edildi.\n\n"

                        + "Kayıp ilanı kapatıldı.\n"

                        + "Bulunan ilanı kapatıldı.\n"

                        + "QR kod artık kullanılamaz.\n\n"

                        + "KampüsBul'u kullandığınız için teşekkürler."
        );

        btnIslem.setEnabled(true);

        btnIslem.setText("Tamam");

        btnIslem.setOnClickListener(v ->
                finish()
        );
    }

    // İLAN AKTİF Mİ?

    private static boolean aktifMi(
            DocumentSnapshot belge) {

        return belge.exists()

                && (!belge.contains("durum")

                || "aktif".equals(
                belge.getString("durum")));
    }

    // İLAN SAHİPLERİ VE TÜR KONTROLÜ

    private static boolean ilanSahipleriGecerli(
            DocumentSnapshot kayip,
            DocumentSnapshot bulunan) {

        if (!kayip.exists()
                || !bulunan.exists()) {

            return false;
        }

        String kayipUid =
                kayip.getString("kullaniciId");

        String bulunanUid =
                bulunan.getString("kullaniciId");

        return "kayip".equals(
                kayip.getString("tur"))

                && "bulunan".equals(
                bulunan.getString("tur"))

                && kayipUid != null

                && !kayipUid.trim().isEmpty()

                && bulunanUid != null

                && !bulunanUid.trim().isEmpty()

                && !kayipUid.equals(bulunanUid);
    }

    // KULLANICI OTURUM KONTROLÜ

    private boolean oturumGecerliMi() {

        FirebaseUser kullanici =
                FirebaseAuth.getInstance()
                        .getCurrentUser();

        return kullanici != null

                && uid != null

                && uid.equals(
                kullanici.getUid()
        );
    }

    // BELGE KİMLİĞİ KONTROLÜ

    private static boolean gecerliId(
            String id) {

        return id != null

                && !id.trim().isEmpty()

                && !id.contains("/");
    }

    // FIREBASE DİNLEYİCİSİNİ KAPAT

    private void dinleyiciyiKapat() {

        if (teslimDinleyici != null) {

            teslimDinleyici.remove();

            teslimDinleyici = null;
        }
    }

    // FIREBASE HATA MESAJI

    private static FirebaseFirestoreException hata(
            String mesaj) {

        return new FirebaseFirestoreException(

                mesaj,

                FirebaseFirestoreException.Code
                        .FAILED_PRECONDITION
        );
    }

    private void hataGoster(String mesaj) {

        tvQrBilgi.setTextColor(
                0xFFB91C1C
        );

        tvQrBilgi.setText(mesaj);

        if (btnIslem != null) {

            btnIslem.setEnabled(false);
        }
    }

    private int dp(int deger) {

        return Math.round(

                deger * getResources()
                        .getDisplayMetrics().density
        );
    }
}