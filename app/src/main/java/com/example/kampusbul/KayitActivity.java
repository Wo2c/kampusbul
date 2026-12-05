
package com.example.kampusbul;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public class KayitActivity extends AppCompatActivity {

    private static final String KENDIM_YAZ =
            "Listede yok, kendim yazacağım";

    private static final Locale TR =
            new Locale("tr", "TR");

    private EditText etAdSoyad;
    private EditText etOgrenciNo;
    private EditText etKayitEmail;
    private EditText etKayitSifre;
    private EditText etSifreTekrar;
    private EditText etUniversiteDiger;

    private AutoCompleteTextView actUniversite;
    private AutoCompleteTextView actKampus;
    private AutoCompleteTextView actFakulte;
    private AutoCompleteTextView actBolum;

    private Button btnUniversitemYok;
    private Button btnHesapOlustur;
    private Button btnKampusDiger;
    private Button btnFakulteDiger;
    private Button btnBolumDiger;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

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

    private final Map<String, List<String>> kampusFakulteleri =
            new HashMap<>();

    private final Map<String, List<String>> fakulteBolumleri =
            new HashMap<>();

    private boolean universiteManuel = false;
    private boolean kampusManuel = false;
    private boolean fakulteManuel = false;
    private boolean bolumManuel = false;

    private int istekSurumu = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kayit);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etAdSoyad = findViewById(R.id.etAdSoyad);
        etOgrenciNo = findViewById(R.id.etOgrenciNo);
        etKayitEmail = findViewById(R.id.etKayitEmail);
        etKayitSifre = findViewById(R.id.etKayitSifre);
        etSifreTekrar = findViewById(R.id.etSifreTekrar);
        etUniversiteDiger =
                findViewById(R.id.etUniversiteDiger);

        actUniversite = findViewById(R.id.actUniversite);
        actKampus = findViewById(R.id.actKampus);
        actFakulte = findViewById(R.id.actFakulte);
        actBolum = findViewById(R.id.actBolum);

        btnUniversitemYok =
                findViewById(R.id.btnUniversitemYok);

        btnHesapOlustur =
                findViewById(R.id.btnHesapOlustur);

        Button btnGiris =
                findViewById(R.id.btnGirisSayfasinaDon);

        universiteleriOku();

        etUniversiteDiger.setVisibility(View.GONE);

        btnKampusDiger = butonEkle(actKampus);
        btnFakulteDiger = butonEkle(actFakulte);
        btnBolumDiger = butonEkle(actBolum);

        // Üniversiteye dokununca seçim penceresi açılır.
        secimAlani(actUniversite, () -> {
            secimPenceresi(
                    "Üniversite Seç",
                    universiteler,
                    secilen -> {
                        actUniversite.setText(secilen, false);
                        okulYukle(secilen);
                    },
                    () -> btnUniversitemYok.performClick()
            );
        });

        alanlariGuncelle();

        btnUniversitemYok.setOnClickListener(v -> {

            universiteManuel = !universiteManuel;

            actUniversite.setText("", false);
            etUniversiteDiger.setText("");

            actUniversite.setVisibility(
                    universiteManuel ? View.GONE : View.VISIBLE
            );

            etUniversiteDiger.setVisibility(
                    universiteManuel ? View.VISIBLE : View.GONE
            );

            btnUniversitemYok.setText(
                    universiteManuel
                            ? "Üniversite Listesinden Seçeceğim"
                            : "Üniversitem Yok!"
            );

            okulBilgileriniSifirla();
        });

        btnKampusDiger.setOnClickListener(v -> {

            kampusManuel = !kampusManuel;

            actKampus.setText("", false);

            fakulteVeBolumSifirla();
            fakulteleriYenile();
            alanlariGuncelle();
        });

        btnFakulteDiger.setOnClickListener(v -> {

            fakulteManuel = !fakulteManuel;

            actFakulte.setText("", false);

            bolumSifirla();
            alanlariGuncelle();
        });

        btnBolumDiger.setOnClickListener(v -> {

            bolumManuel = !bolumManuel;

            actBolum.setText("", false);
            alanlariGuncelle();
        });

        btnHesapOlustur.setOnClickListener(v -> kayitOl());

        btnGiris.setOnClickListener(v -> {
            startActivity(
                    new Intent(this, GirisActivity.class)
            );
            finish();
        });
    }

    private int dp(int value) {
        return (int) (
                value *
                        getResources().getDisplayMetrics().density
                        + 0.5f
        );
    }

    // XML değiştirmeden elle yazma butonu ekler.
    private Button butonEkle(AutoCompleteTextView alan) {

        LinearLayout ana =
                (LinearLayout) alan.getParent();

        Button buton = new Button(this);
        buton.setAllCaps(false);

        ana.addView(
                buton,
                ana.indexOfChild(alan) + 1,
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                )
        );

        return buton;
    }

    // Alanı dokununca liste açılan seçim alanı yapar.
    private void secimAlani(
            AutoCompleteTextView alan,
            Runnable tikla
    ) {

        alan.setInputType(InputType.TYPE_NULL);
        alan.setFocusableInTouchMode(false);
        alan.setFocusable(false);
        alan.setClickable(true);

        alan.setOnClickListener(v -> tikla.run());
    }

    // Alanı elle yazılabilir hâle getirir.
    private void yaziAlani(AutoCompleteTextView alan) {

        alan.setOnClickListener(null);

        alan.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS
        );

        alan.setFocusableInTouchMode(true);
        alan.setFocusable(true);
        alan.setClickable(true);
        alan.setCursorVisible(true);
    }

    // Bütün seçim alanlarının davranışını günceller.
    private void alanlariGuncelle() {

        if (kampusManuel) {
            yaziAlani(actKampus);
        } else {
            secimAlani(actKampus, () -> {

                secimPenceresi(
                        "Kampüs Seç",
                        kampusler,
                        secilen -> {

                            actKampus.setText(secilen, false);

                            fakulteVeBolumSifirla();
                            fakulteleriYenile();
                        },
                        () -> btnKampusDiger.performClick()
                );
            });
        }

        if (fakulteManuel) {
            yaziAlani(actFakulte);
        } else {
            secimAlani(actFakulte, () -> {

                secimPenceresi(
                        "Fakülte Seç",
                        fakulteler,
                        secilen -> {

                            actFakulte.setText(secilen, false);

                            bolumSifirla();
                            bolumleriYenile();
                        },
                        () -> btnFakulteDiger.performClick()
                );
            });
        }

        if (bolumManuel) {
            yaziAlani(actBolum);
        } else {
            secimAlani(actBolum, () -> {

                secimPenceresi(
                        "Bölüm Seç",
                        bolumler,
                        secilen -> {
                            actBolum.setText(secilen, false);
                        },
                        () -> btnBolumDiger.performClick()
                );
            });
        }

        btnKampusDiger.setText(
                kampusManuel
                        ? "Kampüsü Listeden Seçeceğim"
                        : "Kampüs Listede Yok, Kendim Yazacağım"
        );

        btnFakulteDiger.setText(
                fakulteManuel
                        ? "Fakülteyi Listeden Seçeceğim"
                        : "Fakülte Listede Yok, Kendim Yazacağım"
        );

        btnBolumDiger.setText(
                bolumManuel
                        ? "Bölümü Listeden Seçeceğim"
                        : "Bölüm Listede Yok, Kendim Yazacağım"
        );
    }

    // ARANABİLİR LİSTE PENCERESİ
    // Liste boş olsa bile pencere açılır.
    private void secimPenceresi(
            String baslik,
            List<String> kaynak,
            Consumer<String> secildi,
            Runnable elleYaz
    ) {

        List<String> tum = new ArrayList<>(kaynak);

        LinearLayout kutu = new LinearLayout(this);
        kutu.setOrientation(LinearLayout.VERTICAL);

        kutu.setPadding(
                dp(16),
                dp(8),
                dp(16),
                dp(8)
        );

        // Arama kutusu
        EditText ara = new EditText(this);
        ara.setSingleLine(true);
        ara.setHint("Listede ara...");

        kutu.addView(
                ara,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(52)
                )
        );

        // Bilgi yazısı
        TextView bilgi = new TextView(this);

        bilgi.setPadding(
                0,
                dp(7),
                0,
                dp(7)
        );

        kutu.addView(bilgi);

        // ListView
        ListView liste = new ListView(this);

        kutu.addView(
                liste,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(330)
                )
        );

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_list_item_1,
                        new ArrayList<>()
                );

        liste.setAdapter(adapter);

        // Yazılan kelimeye göre filtreleme
        Runnable yenile = () -> {

            String aranan = ara.getText()
                    .toString()
                    .trim()
                    .toLowerCase(TR);

            List<String> gorunen = new ArrayList<>();

            for (String ad : tum) {

                if (ad.toLowerCase(TR).contains(aranan)) {
                    gorunen.add(ad);
                }
            }

            adapter.clear();
            adapter.addAll(gorunen);

            // Bu seçenek daima listede bulunur.
            adapter.add(KENDIM_YAZ);

            adapter.notifyDataSetChanged();

            if (tum.isEmpty()) {
                bilgi.setText(
                        "Bu alana ait kayıtlı liste henüz yok. " +
                                "Elle yazabilirsiniz."
                );
            } else {
                bilgi.setText(
                        gorunen.size() + " seçenek bulundu"
                );
            }
        };

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(baslik)
                        .setView(kutu)
                        .setNegativeButton("Kapat", null)
                        .create();

        // Listeden seçim yapıldığında
        liste.setOnItemClickListener(
                (parent, view, position, id) -> {

                    String secim = adapter.getItem(position);

                    dialog.dismiss();

                    if (KENDIM_YAZ.equals(secim)) {

                        elleYaz.run();

                    } else if (secim != null) {

                        secildi.accept(secim);
                    }
                }
        );

        // Yazdıkça listeyi güncelle
        ara.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                yenile.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        yenile.run();

        dialog.show();
    }

    // Üniversite isimlerini dosyadan alır.
    private void universiteleriOku() {

        try (
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        getAssets().open(
                                                "universiteler.txt"
                                        ),
                                        StandardCharsets.UTF_8
                                )
                        )
        ) {

            String satir;

            while ((satir = reader.readLine()) != null) {

                String ad = satir.trim();

                if (!ad.isEmpty()
                        && !universiteler.contains(ad)) {

                    universiteler.add(ad);
                }
            }

            Collections.sort(
                    universiteler,
                    Collator.getInstance(TR)
            );

        } catch (IOException e) {

            Log.e(
                    "KampusBul",
                    "Üniversite listesi okunamadı",
                    e
            );

            mesaj("Üniversite listesi bulunamadı.");
        }
    }

    // Üniversite değiştiğinde alt alanları temizler.
    private void okulBilgileriniSifirla() {

        ++istekSurumu;

        kampusler.clear();
        tumFakulteler.clear();
        kampusFakulteleri.clear();
        fakulteBolumleri.clear();

        actKampus.setText("", false);
        kampusManuel = false;

        fakulteVeBolumSifirla();

        alanlariGuncelle();
    }

    private void fakulteVeBolumSifirla() {

        actFakulte.setText("", false);

        fakulteler.clear();
        fakulteManuel = false;

        bolumSifirla();
    }

    private void bolumSifirla() {

        actBolum.setText("", false);

        bolumler.clear();
        bolumManuel = false;
    }

    // Seçilen üniversitenin verilerini Firestore'dan getirir.
    private void okulYukle(String okul) {

        okulBilgileriniSifirla();

        final int benimSurumum = istekSurumu;

        db.collection("okulKatalog")
                .whereEqualTo("ad", okul)
                .limit(1)
                .get()
                .addOnSuccessListener(sonuc -> {

                    if (benimSurumum != istekSurumu) {
                        return;
                    }

                    if (sonuc.isEmpty()) {

                        mesaj(
                                "Bu üniversitenin katalog kaydı bulunamadı."
                        );

                        return;
                    }

                    DocumentSnapshot belge =
                            sonuc.getDocuments().get(0);

                    kampusler.addAll(
                            metinListesi(
                                    belge.get("kampusler")
                            )
                    );

                    tumFakulteler.addAll(
                            metinListesi(
                                    belge.get("fakulteler")
                            )
                    );

                    mapOku(
                            belge.get("kampusFakulteleri"),
                            kampusFakulteleri
                    );

                    mapOku(
                            belge.get("bolumler"),
                            fakulteBolumleri
                    );

                    fakulteleriYenile();
                    alanlariGuncelle();

                    mesaj(
                            tumFakulteler.size() +
                                    " fakülte yüklendi. " +
                                    (
                                            kampusler.isEmpty()
                                                    ? "Kampüs verisi henüz eksik."
                                                    : "Kampüs listesi hazır."
                                    )
                    );
                })
                .addOnFailureListener(e -> {

                    Log.e(
                            "KampusBul",
                            "Katalog okunamadı",
                            e
                    );

                    mesaj(
                            "Katalog okunamadı: " +
                                    e.getMessage()
                    );
                });
    }

    private List<String> metinListesi(Object veri) {

        LinkedHashSet<String> benzersiz =
                new LinkedHashSet<>();

        if (veri instanceof List<?>) {

            for (Object v : (List<?>) veri) {

                if (v instanceof String
                        && !((String) v).trim().isEmpty()) {

                    benzersiz.add(
                            ((String) v).trim()
                    );
                }
            }
        }

        List<String> sonuc =
                new ArrayList<>(benzersiz);

        Collections.sort(
                sonuc,
                Collator.getInstance(TR)
        );

        return sonuc;
    }

    private void mapOku(
            Object veri,
            Map<String, List<String>> hedef
    ) {

        if (!(veri instanceof Map<?, ?>)) {
            return;
        }

        for (Map.Entry<?, ?> satir :
                ((Map<?, ?>) veri).entrySet()) {

            if (satir.getKey() instanceof String) {

                hedef.put(
                        (String) satir.getKey(),
                        metinListesi(
                                satir.getValue()
                        )
                );
            }
        }
    }

    private List<String> haritadanBul(
            Map<String, List<String>> harita,
            String ad
    ) {

        for (Map.Entry<String, List<String>> kayit :
                harita.entrySet()) {

            if (kayit.getKey().equalsIgnoreCase(ad)) {
                return kayit.getValue();
            }
        }

        return null;
    }

    // Kampüse göre fakülteleri günceller.
    private void fakulteleriYenile() {

        fakulteler.clear();

        List<String> kampuseOzel =
                haritadanBul(
                        kampusFakulteleri,
                        actKampus.getText().toString().trim()
                );

        fakulteler.addAll(
                kampuseOzel != null
                        ? kampuseOzel
                        : tumFakulteler
        );

        alanlariGuncelle();
    }

    // Fakülteye göre bölümleri günceller.
    private void bolumleriYenile() {

        bolumler.clear();

        List<String> ilgili =
                haritadanBul(
                        fakulteBolumleri,
                        actFakulte.getText().toString().trim()
                );

        if (ilgili != null) {
            bolumler.addAll(ilgili);
        }

        alanlariGuncelle();
    }

    private boolean listedeVar(
            List<String> liste,
            String ad
    ) {

        for (String kayit : liste) {

            if (kayit.equalsIgnoreCase(ad)) {
                return true;
            }
        }

        return false;
    }

    private boolean okulAlaniKontrol(
            AutoCompleteTextView alan,
            List<String> liste,
            boolean manuel,
            String ad
    ) {

        String value =
                alan.getText().toString().trim();

        if (value.length() < 2 || value.length() > 120) {

            alan.setError(
                    ad + " 2-120 karakter olmalı."
            );

            return false;
        }

        if (!manuel && !listedeVar(liste, value)) {

            alan.setError(
                    "Listeden seçin ya da " +
                            "'Kendim yazacağım' seçeneğine basın."
            );

            return false;
        }

        return true;
    }

    // Firebase kullanıcı kaydı
    private void kayitOl() {

        String ad =
                etAdSoyad.getText().toString().trim();

        String no =
                etOgrenciNo.getText().toString().trim();

        String email =
                etKayitEmail.getText().toString().trim();

        String sifre =
                etKayitSifre.getText().toString();

        String tekrar =
                etSifreTekrar.getText().toString();

        String okul =
                (
                        universiteManuel
                                ? etUniversiteDiger
                                : actUniversite
                ).getText().toString().trim();

        String kampus =
                actKampus.getText().toString().trim();

        String fakulte =
                actFakulte.getText().toString().trim();

        String bolum =
                actBolum.getText().toString().trim();

        if (ad.isEmpty()) {
            etAdSoyad.setError("Ad soyad girin.");
            return;
        }

        if (no.isEmpty()) {
            etOgrenciNo.setError("Öğrenci numarası girin.");
            return;
        }

        if (okul.length() < 3 || okul.length() > 120) {

            (
                    universiteManuel
                            ? etUniversiteDiger
                            : actUniversite
            ).setError(
                    "Üniversite adı 3-120 karakter olmalı."
            );

            return;
        }

        if (!universiteManuel
                && !listedeVar(universiteler, okul)) {

            actUniversite.setError(
                    "Üniversiteyi listeden seçin."
            );

            return;
        }

        if (!okulAlaniKontrol(
                actKampus,
                kampusler,
                kampusManuel,
                "Kampüs"
        )) {
            return;
        }

        if (!okulAlaniKontrol(
                actFakulte,
                fakulteler,
                fakulteManuel,
                "Fakülte"
        )) {
            return;
        }

        if (!okulAlaniKontrol(
                actBolum,
                bolumler,
                bolumManuel,
                "Bölüm"
        )) {
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etKayitEmail.setError(
                    "Geçerli e-posta girin."
            );

            return;
        }

        if (sifre.length() < 6) {

            etKayitSifre.setError(
                    "En az 6 karakter."
            );

            return;
        }

        if (!sifre.equals(tekrar)) {

            etSifreTekrar.setError(
                    "Şifreler eşleşmiyor."
            );

            return;
        }

        btnHesapOlustur.setEnabled(false);

        FirebaseUser mevcut = auth.getCurrentUser();

        if (mevcut != null
                && email.equalsIgnoreCase(mevcut.getEmail())) {

            db.collection("kullanicilar")
                    .document(mevcut.getUid())
                    .get()
                    .addOnSuccessListener(belge -> {

                        if (belge.exists()) {

                            btnHesapOlustur.setEnabled(true);

                            mesaj(
                                    "Bu hesap zaten kayıtlı. Giriş yapın."
                            );

                        } else {

                            okulIdBulVeKaydet(
                                    mevcut.getUid(),
                                    ad,
                                    no,
                                    email,
                                    okul,
                                    kampus,
                                    fakulte,
                                    bolum
                            );
                        }
                    })
                    .addOnFailureListener(e ->
                            hata(
                                    "Profil kontrol edilemedi",
                                    e
                            )
                    );

        } else {

            auth.createUserWithEmailAndPassword(
                    email,
                    sifre
            ).addOnCompleteListener(task -> {

                FirebaseUser yeni =
                        task.isSuccessful()
                                && task.getResult() != null
                                ? task.getResult().getUser()
                                : null;

                if (yeni == null) {

                    hata(
                            "Hesap oluşturulamadı",
                            task.getException()
                    );

                } else {

                    okulIdBulVeKaydet(
                            yeni.getUid(),
                            ad,
                            no,
                            email,
                            okul,
                            kampus,
                            fakulte,
                            bolum
                    );
                }
            });
        }
    }

    private void okulIdBulVeKaydet(
            String uid,
            String ad,
            String no,
            String email,
            String okul,
            String kampus,
            String fakulte,
            String bolum
    ) {

        if (universiteManuel) {

            profilleriKaydet(
                    uid,
                    ad,
                    no,
                    email,
                    okul,
                    "manuel-" + uid,
                    kampus,
                    fakulte,
                    bolum
            );

            return;
        }

        db.collection("okulKatalog")
                .whereEqualTo("ad", okul)
                .limit(1)
                .get()
                .addOnSuccessListener(sonuc -> {

                    if (sonuc.isEmpty()) {

                        hata(
                                "Üniversite katalogda bulunamadı",
                                null
                        );

                    } else {

                        profilleriKaydet(
                                uid,
                                ad,
                                no,
                                email,
                                okul,
                                sonuc.getDocuments().get(0).getId(),
                                kampus,
                                fakulte,
                                bolum
                        );
                    }
                })
                .addOnFailureListener(e ->
                        hata(
                                "Üniversite kaydı alınamadı",
                                e
                        )
                );
    }

    private void profilleriKaydet(
            String uid,
            String ad,
            String no,
            String email,
            String okul,
            String okulId,
            String kampus,
            String fakulte,
            String bolum
    ) {

        Map<String, Object> genel = new HashMap<>();

        genel.put("uid", uid);
        genel.put("adSoyad", ad);
        genel.put("il", "");
        genel.put("universite", okul);
        genel.put("universiteId", okulId);
        genel.put("kampus", kampus);
        genel.put("fakulte", fakulte);
        genel.put("bolum", bolum);

        genel.put(
                "olusturulmaTarihi",
                FieldValue.serverTimestamp()
        );

        genel.put("ortalamaPuan", 0);
        genel.put("degerlendirmeSayisi", 0);

        Map<String, Object> ozel = new HashMap<>();

        ozel.put("uid", uid);
        ozel.put("ogrenciNo", no);
        ozel.put("email", email);

        DocumentReference genelRef =
                db.collection("kullanicilar")
                        .document(uid);

        DocumentReference ozelRef =
                db.collection("kullaniciOzel")
                        .document(uid);

        WriteBatch batch = db.batch();

        batch.set(genelRef, genel);
        batch.set(ozelRef, ozel);

        batch.commit()
                .addOnSuccessListener(bos -> {

                    mesaj("Kayıt başarılı!");

                    Intent i = new Intent(
                            this,
                            MainActivity.class
                    );

                    i.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    startActivity(i);
                    finish();
                })
                .addOnFailureListener(e ->
                        hata(
                                "Profil kaydedilemedi",
                                e
                        )
                );
    }

    private void mesaj(String metin) {

        Toast.makeText(
                this,
                metin,
                Toast.LENGTH_LONG
        ).show();
    }

    private void hata(
            String metin,
            Exception e
    ) {

        btnHesapOlustur.setEnabled(true);

        Log.e(
                "KampusBul",
                metin,
                e
        );

        mesaj(
                metin +
                        (
                                e == null
                                        ? ""
                                        : ": " + e.getMessage()
                        )
        );
    }
}
