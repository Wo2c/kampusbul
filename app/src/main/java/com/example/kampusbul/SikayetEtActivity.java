package com.example.kampusbul;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SikayetEtActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int MAKS_GORSEL = 3;
    private static final int MAKS_BYTE = 175000;

    private final String[] nedenler = {
            "Hakaret / taciz",
            "Dolandırıcılık şüphesi",
            "Sahte veya yanıltıcı ilan",
            "Teslimatta sorun",
            "Uygunsuz davranış",
            "Diğer"
    };

    private FirebaseFirestore db;
    private String uid;
    private String hedefUid;
    private String sohbetId;

    private boolean teslimatSorunu;

    private Spinner nedenSecimi;
    private EditText aciklama;
    private Button btnSec;
    private Button btnGonder;
    private TextView tvGorselBilgi;
    private LinearLayout gorselOnizlemeler;

    private final List<byte[]> gorseller =
            new ArrayList<>();

    private final ExecutorService arkaplan =
            Executors.newSingleThreadExecutor();

    private boolean isleniyor = false;
    private boolean gonderiliyor = false;

    private final ActivityResultLauncher<String> galeriAc =
            registerForActivityResult(
                    new ActivityResultContracts.GetMultipleContents(),
                    this::gorselleriIsle
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        uid = user.getUid();

        hedefUid = getIntent().getStringExtra("hedefUid");
        sohbetId = getIntent().getStringExtra("sohbetId");

        if (sohbetId == null) {
            sohbetId = "";
        }

        teslimatSorunu = getIntent().getBooleanExtra(
                "teslimatSorunu",
                false
        );

        if (hedefUid == null
                || hedefUid.isEmpty()
                || uid.equals(hedefUid)
                || (teslimatSorunu && sohbetId.isEmpty())) {

            mesaj("Şikâyet bilgileri eksik.");
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        ekranOlustur();
    }

    private int dp(int n) {
        return (int) (
                n * getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
        );
    }

    private void mesaj(String s) {
        Toast.makeText(
                this,
                s,
                Toast.LENGTH_LONG
        ).show();
    }

    private TextView metin(
            String s,
            int size,
            int color,
            boolean bold
    ) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);

        if (bold) {
            t.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return t;
    }

    private void ekranOlustur() {

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF8F7FC);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(25));

        scroll.addView(root);
        setContentView(scroll);

        root.addView(
                metin(
                        teslimatSorunu
                                ? "⚠ Teslimatı Onaylama / Şikâyet Et"
                                : "⚠ Kullanıcıyı Şikâyet Et",
                        23,
                        0xFF1F2350,
                        true
                )
        );

        TextView bilgi = metin(
                teslimatSorunu
                        ? "Teslimat onaylanmayacak. "
                          + "Şikâyetin ve kanıtların yöneticilere "
                          + "gönderilecek. Karşı tarafa şikâyet "
                          + "mesajı gönderilmeyecek."
                        : "Şikâyetin yöneticiler tarafından "
                          + "incelenecek. Ekran görüntüleri "
                          + "yalnızca sen ve yöneticiler "
                          + "tarafından görülebilir.",
                13,
                0xFF6E7191,
                false
        );

        bilgi.setPadding(0, dp(12), 0, dp(18));
        root.addView(bilgi);

        root.addView(
                metin(
                        "Şikâyet nedeni",
                        16,
                        0xFF1F2350,
                        true
                )
        );

        nedenSecimi = new Spinner(this);
        nedenSecimi.setAdapter(
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_dropdown_item,
                        nedenler
                )
        );

        root.addView(nedenSecimi);

        if (teslimatSorunu) {
            nedenSecimi.setSelection(3);
        }

        TextView aciklamaBaslik = metin(
                "Açıklama (15–1000 karakter)",
                15,
                0xFF1F2350,
                true
        );

        aciklamaBaslik.setPadding(0, dp(16), 0, dp(5));
        root.addView(aciklamaBaslik);

        aciklama = new EditText(this);
        aciklama.setHint(
                "Yaşadığın sorunu ve varsa mesaj tacizini açıkla..."
        );

        aciklama.setMinLines(4);
        aciklama.setMaxLines(7);
        aciklama.setGravity(Gravity.TOP);

        aciklama.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE
        );

        aciklama.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(1000)
        });

        root.addView(aciklama);

        TextView gorselBaslik = metin(
                "📷 Ekran Görüntüsü / Kanıt Ekle",
                17,
                0xFF1F2350,
                true
        );

        gorselBaslik.setPadding(0, dp(20), 0, dp(6));
        root.addView(gorselBaslik);

        root.addView(
                metin(
                        "En fazla 3 görsel ekleyebilirsin. "
                                + "SS'ler sıkıştırılarak kaydedilir.",
                        12,
                        0xFF6E7191,
                        false
                )
        );

        btnSec = new Button(this);
        btnSec.setText("📎 Galeriden Görsel Seç");
        btnSec.setAllCaps(false);

        root.addView(btnSec);

        btnSec.setOnClickListener(v -> {
            if (!isleniyor && !gonderiliyor) {
                galeriAc.launch("image/*");
            }
        });

        tvGorselBilgi = metin(
                "Görsel seçilmedi.",
                13,
                0xFF6E7191,
                false
        );

        root.addView(tvGorselBilgi);

        gorselOnizlemeler = new LinearLayout(this);
        gorselOnizlemeler.setOrientation(
                LinearLayout.HORIZONTAL
        );

        root.addView(gorselOnizlemeler);

        Button temizle = new Button(this);
        temizle.setText("Görselleri Kaldır");
        temizle.setAllCaps(false);

        root.addView(temizle);

        temizle.setOnClickListener(v -> {
            if (isleniyor || gonderiliyor) return;

            gorseller.clear();
            onizlemeleriGuncelle();
        });

        btnGonder = new Button(this);
        btnGonder.setAllCaps(false);

        btnGonder.setText(
                teslimatSorunu
                        ? "Teslimatı Onaylama ve Şikâyeti Gönder"
                        : "Şikâyeti Gönder"
        );

        btnGonder.setTextColor(0xFFFFFFFF);

        btnGonder.setBackgroundTintList(
                android.content.res.ColorStateList
                        .valueOf(MOR)
        );

        LinearLayout.LayoutParams bp =
                new LinearLayout.LayoutParams(-1, dp(52));

        bp.topMargin = dp(18);

        root.addView(btnGonder, bp);

        btnGonder.setOnClickListener(
                v -> onayGoster()
        );

        Button geri = new Button(this);
        geri.setText("Vazgeç");
        geri.setAllCaps(false);

        root.addView(geri);
        geri.setOnClickListener(v -> finish());
    }

    private void gorselleriIsle(List<Uri> uriler) {

        if (uriler == null
                || uriler.isEmpty()
                || isleniyor
                || gonderiliyor) {
            return;
        }

        List<Uri> secilen = new ArrayList<>();

        for (Uri uri : uriler) {
            if (secilen.size() >= MAKS_GORSEL) break;
            if (uri != null) secilen.add(uri);
        }

        isleniyor = true;
        btnSec.setEnabled(false);
        btnGonder.setEnabled(false);

        tvGorselBilgi.setText("Görseller hazırlanıyor...");

        arkaplan.execute(() -> {

            List<byte[]> sonuc = new ArrayList<>();
            int hatali = 0;

            for (Uri uri : secilen) {
                try {
                    byte[] veri = kucult(uri);

                    if (veri != null
                            && veri.length <= MAKS_BYTE) {
                        sonuc.add(veri);
                    } else {
                        hatali++;
                    }

                } catch (Exception | OutOfMemoryError e) {
                    hatali++;
                }
            }

            final int hataSayisi = hatali;

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                gorseller.clear();
                gorseller.addAll(sonuc);

                isleniyor = false;
                btnSec.setEnabled(true);
                btnGonder.setEnabled(true);

                onizlemeleriGuncelle();

                if (hataSayisi > 0) {
                    mesaj(
                            hataSayisi
                                    + " görsel hazırlanamadı. "
                                    + "Başka bir SS seçebilirsin."
                    );
                }
            });
        });
    }

    private byte[] kucult(Uri uri) throws Exception {

        BitmapFactory.Options boyut =
                new BitmapFactory.Options();

        boyut.inJustDecodeBounds = true;

        try (InputStream in = getContentResolver()
                .openInputStream(uri)) {

            if (in == null) return null;

            BitmapFactory.decodeStream(
                    in,
                    null,
                    boyut
            );
        }

        if (boyut.outWidth <= 0
                || boyut.outHeight <= 0) {
            return null;
        }

        int ornek = 1;

        while (boyut.outWidth / ornek > 1400
                || boyut.outHeight / ornek > 1400) {
            ornek *= 2;
        }

        BitmapFactory.Options ayar =
                new BitmapFactory.Options();

        ayar.inSampleSize = ornek;

        Bitmap kaynak;

        try (InputStream in = getContentResolver()
                .openInputStream(uri)) {

            if (in == null) return null;

            kaynak = BitmapFactory.decodeStream(
                    in,
                    null,
                    ayar
            );
        }

        if (kaynak == null) return null;

        Bitmap bitmap = kaynak;

        try {
            for (int deneme = 0; deneme < 5; deneme++) {

                for (int kalite = 82;
                     kalite >= 42;
                     kalite -= 10) {

                    ByteArrayOutputStream out =
                            new ByteArrayOutputStream();

                    bitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            kalite,
                            out
                    );

                    byte[] jpeg = out.toByteArray();

                    if (jpeg.length <= MAKS_BYTE) {
                        return jpeg;
                    }
                }

                int en = (int) (bitmap.getWidth() * 0.8);
                int boy = (int) (bitmap.getHeight() * 0.8);

                if (en < 320 || boy < 320) {
                    break;
                }

                Bitmap kucuk = Bitmap.createScaledBitmap(
                        bitmap,
                        en,
                        boy,
                        true
                );

                if (bitmap != kaynak) {
                    bitmap.recycle();
                }

                bitmap = kucuk;
            }

            return null;

        } finally {

            if (bitmap != kaynak) {
                bitmap.recycle();
            }

            kaynak.recycle();
        }
    }

    private void onizlemeleriGuncelle() {

        gorselOnizlemeler.removeAllViews();

        tvGorselBilgi.setText(
                gorseller.isEmpty()
                        ? "Görsel seçilmedi."
                        : gorseller.size() + " görsel hazır."
        );

        for (byte[] veri : gorseller) {

            Bitmap bitmap = BitmapFactory.decodeByteArray(
                    veri,
                    0,
                    veri.length
            );

            if (bitmap == null) continue;

            ImageView img = new ImageView(this);
            img.setImageBitmap(bitmap);

            img.setScaleType(
                    ImageView.ScaleType.CENTER_CROP
            );

            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(
                            0,
                            dp(100),
                            1
                    );

            p.rightMargin = dp(5);
            gorselOnizlemeler.addView(img, p);

            img.setOnClickListener(v -> {

                ImageView buyuk = new ImageView(this);
                buyuk.setImageBitmap(bitmap);
                buyuk.setAdjustViewBounds(true);

                new AlertDialog.Builder(this)
                        .setTitle("Ekran Görüntüsü")
                        .setView(buyuk)
                        .setPositiveButton("Kapat", null)
                        .show();
            });
        }
    }

    private void onayGoster() {

        if (isleniyor || gonderiliyor) {
            return;
        }

        String metin = aciklama.getText()
                .toString()
                .trim();

        if (metin.length() < 15
                || metin.length() > 1000) {

            aciklama.setError(
                    "15–1000 karakter arasında yaz."
            );

            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Şikâyeti gönder?")
                .setMessage(
                        teslimatSorunu
                                ? "Teslimat onaylanmayacak. "
                                  + "Şikâyetin yöneticilere iletilecek. "
                                  + "Karşı tarafa şikâyet mesajı gitmeyecek."
                                : "Şikâyet yöneticilere iletilecek."
                )
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton(
                        "Gönder",
                        (d, w) -> kaydet(metin)
                )
                .show();
    }

    private void kaydet(String metin) {

        if (teslimatSorunu) {
            teslimatiKontrolEt(metin);
        } else {
            topluKaydet(metin, null);
        }
    }

    private void teslimatiKontrolEt(String metin) {

        gonderiliyor = true;
        btnGonder.setEnabled(false);
        btnSec.setEnabled(false);

        DocumentReference sohbetRef =
                db.collection("sohbetler")
                        .document(sohbetId);

        DocumentReference teslimRef =
                sohbetRef.collection("teslimat")
                        .document("durum");

        sohbetRef.get().addOnSuccessListener(sohbet -> {

            Object kisiler = sohbet.get("katilimcilar");

            if (!sohbet.exists()
                    || !(kisiler instanceof List)
                    || !((List<?>) kisiler).contains(uid)
                    || !((List<?>) kisiler).contains(hedefUid)) {

                hataGoster("Sohbet katılımcıları doğrulanamadı.");
                return;
            }

            teslimRef.get().addOnSuccessListener(teslim -> {

                if (!teslim.exists()
                        || !"bekliyor".equals(
                        teslim.getString("durum")
                )) {

                    hataGoster("Teslimat artık onay beklemiyor.");
                    return;
                }

                if (uid.equals(
                        teslim.getString("bildirenUid")
                )) {

                    hataGoster(
                            "Teslimatı başlatan kişi "
                                    + "kendi onayını reddedemez."
                    );

                    return;
                }

                topluKaydet(metin, teslimRef);

            }).addOnFailureListener(e ->
                    hataGoster(e.getMessage()));

        }).addOnFailureListener(e ->
                hataGoster(e.getMessage()));
    }

    private void topluKaydet(
            String metin,
            DocumentReference teslimRef
    ) {

        gonderiliyor = true;

        btnGonder.setEnabled(false);
        btnSec.setEnabled(false);

        DocumentReference sikayetRef =
                db.collection("sikayetler")
                        .document();

        Map<String, Object> sikayet = new HashMap<>();

        sikayet.put("sikayetEdenUid", uid);
        sikayet.put("hedefUid", hedefUid);
        sikayet.put("sohbetId", sohbetId);

        sikayet.put(
                "neden",
                nedenler[nedenSecimi.getSelectedItemPosition()]
        );

        sikayet.put("aciklama", metin);
        sikayet.put("durum", "beklemede");

        sikayet.put(
                "zaman",
                FieldValue.serverTimestamp()
        );

        WriteBatch batch = db.batch();

        // ADMININ OKUDUGU KAYIT

        batch.set(sikayetRef, sikayet);

        // EKRAN GORUNTULERI

        for (int i = 0; i < gorseller.size(); i++) {

            Map<String, Object> ek = new HashMap<>();

            ek.put(
                    "gorsel",
                    Blob.fromBytes(gorseller.get(i))
            );

            ek.put("tur", "image/jpeg");
            ek.put("sira", i);

            batch.set(
                    sikayetRef.collection("ekler")
                            .document(String.valueOf(i)),
                    ek
            );
        }

        // SADECE SOHBETTEKI TESLIMAT
        // SORUNU BILDIRILDIGINDE CALISIR.

        if (teslimRef != null) {

            Map<String, Object> sorun = new HashMap<>();

            sorun.put("durum", "sorun");
            sorun.put("sorunBildirenUid", uid);
            sorun.put("sorunAciklamasi", metin);

            sorun.put(
                    "sorunZamani",
                    FieldValue.serverTimestamp()
            );

            batch.update(teslimRef, sorun);
        }

        // NOT: mesajlar koleksiyonuna
        // HICBIR SISTEM MESAJI YAZILMIYOR.

        batch.commit()
                .addOnSuccessListener(v -> {

                    mesaj(
                            teslimRef == null
                                    ? "Şikâyet yöneticilere gönderildi."
                                    : "Teslimat onaylanmadı. "
                                      + "Şikâyet yöneticilere gönderildi."
                    );

                    finish();
                })
                .addOnFailureListener(e ->
                        hataGoster(e.getMessage()));
    }

    private void hataGoster(String hata) {

        gonderiliyor = false;
        btnGonder.setEnabled(true);
        btnSec.setEnabled(true);

        mesaj("İşlem tamamlanamadı: " + hata);
    }

    @Override
    protected void onDestroy() {
        arkaplan.shutdown();
        super.onDestroy();
    }
}