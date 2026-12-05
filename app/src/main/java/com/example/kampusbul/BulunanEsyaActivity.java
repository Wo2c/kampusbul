package com.example.kampusbul;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BulunanEsyaActivity extends AppCompatActivity {

    private static final Locale TR = new Locale("tr", "TR");

    private static final String ELLE_YAZ =
            "Listede yok, kendim yazacağım";

    private EditText etBulunanEsyaAdi;
    private EditText etBulunanKategori;
    private EditText etBulunanRenk;
    private EditText etBulunanKonum;
    private EditText etBulunanTarih;
    private EditText etBulunanAciklama;

    private ImageView imgBulunanOnizleme;
    private Button btnBulunanKaydet;

    private TextView btnUniversiteSec;
    private TextView btnKampusSec;
    private TextView btnFakulteSec;

    private FirebaseFirestore firestore;
    private FirebaseAuth firebaseAuth;

    private Uri secilenFotografUri;

    private String seciliUniversite = "";
    private String seciliUniversiteId = "";
    private String seciliKampus = "";
    private String seciliFakulte = "";

    private boolean profilYuklendi = false;
    private boolean okulElleDegisti = false;
    private boolean okulVerisiYukleniyor = false;

    private int okulSorguNo = 0;

    private final List<String> universiteler =
            new ArrayList<>();

    private final List<String> kampusler =
            new ArrayList<>();

    private final List<String> tumFakulteler =
            new ArrayList<>();

    private final List<String> fakulteler =
            new ArrayList<>();

    private final Map<String, List<String>>
            kampusFakulteleri = new HashMap<>();

    private interface SecimSonucu {
        void secildi(String deger);
    }

    // FOTOĞRAF SEÇİCİ

    private final ActivityResultLauncher<Intent>
            fotografSecici = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {

                if (result.getResultCode() != RESULT_OK
                        || result.getData() == null) {
                    return;
                }

                Uri uri = result.getData().getData();

                if (uri == null) {
                    return;
                }

                secilenFotografUri = uri;

                try {

                    getContentResolver()
                            .takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                            );

                } catch (SecurityException ignored) {
                }

                if (imgBulunanOnizleme != null) {

                    imgBulunanOnizleme.setImageURI(uri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_bulunan_esya);

        firestore = FirebaseFirestore.getInstance();
        firebaseAuth = FirebaseAuth.getInstance();

        etBulunanEsyaAdi =
                findViewById(R.id.etBulunanEsyaAdi);

        etBulunanKategori =
                findViewById(R.id.etBulunanKategori);

        etBulunanRenk =
                findViewById(R.id.etBulunanRenk);

        etBulunanKonum =
                findViewById(R.id.etBulunanKonum);

        etBulunanTarih =
                findViewById(R.id.etBulunanTarih);

        etBulunanAciklama =
                findViewById(R.id.etBulunanAciklama);

        imgBulunanOnizleme =
                findViewById(R.id.imgBulunanOnizleme);

        Button btnBulunanFotografSec =
                findViewById(R.id.btnBulunanFotografSec);

        btnBulunanKaydet =
                findViewById(R.id.btnBulunanKaydet);

        etBulunanKategori.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );

        eskiKonumAlaniniGizle();

        okulAlanlariniOlustur();

        universiteleriYukle();

        profilOkulunuYukle();

        btnBulunanFotografSec.setOnClickListener(
                v -> fotografSec()
        );

        btnBulunanKaydet.setOnClickListener(
                v -> bulunanIlaniKaydet()
        );
    }

    private int dp(int sayi) {

        return (int) (
                sayi * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private void mesaj(String yazi) {

        Toast.makeText(
                this,
                yazi,
                Toast.LENGTH_LONG
        ).show();
    }

    private String alanOku(
            DocumentSnapshot belge,
            String alan) {

        String deger = belge.getString(alan);

        return deger == null
                ? ""
                : deger.trim();
    }

    // ESKİ KONUM ALANINI GİZLE

    private void eskiKonumAlaniniGizle() {

        ViewParent parent =
                etBulunanKonum.getParent();

        if (parent instanceof ViewGroup) {

            ViewGroup grup =
                    (ViewGroup) parent;

            if (grup.getClass()
                    .getSimpleName()
                    .contains("TextInputLayout")) {

                grup.setVisibility(View.GONE);
                return;
            }

            int index =
                    grup.indexOfChild(etBulunanKonum);

            if (index > 0) {

                View onceki =
                        grup.getChildAt(index - 1);

                if (onceki instanceof TextView
                        && !(onceki instanceof EditText)) {

                    TextView baslik =
                            (TextView) onceki;

                    String yazi =
                            baslik.getText()
                                    .toString()
                                    .toLowerCase(TR);

                    if (yazi.contains("konum")
                            || yazi.contains("fakülte")
                            || yazi.contains("bulunduğu yer")) {

                        baslik.setVisibility(View.GONE);
                    }
                }
            }
        }

        etBulunanKonum.setVisibility(View.GONE);
    }

    // SEÇİM ALANLARININ TASARIMI

    private GradientDrawable alanArkaPlani() {

        GradientDrawable bg =
                new GradientDrawable();

        bg.setColor(
                Color.parseColor("#EFF6FF")
        );

        bg.setCornerRadius(dp(12));

        bg.setStroke(
                dp(1),
                Color.parseColor("#BFDBFE")
        );

        return bg;
    }

    private TextView secimAlaniOlustur() {

        TextView alan = new TextView(this);

        alan.setTextSize(15);

        alan.setTextColor(
                Color.parseColor("#1E40AF")
        );

        alan.setPadding(
                dp(16),
                dp(15),
                dp(16),
                dp(15)
        );

        alan.setMinHeight(dp(58));

        alan.setBackground(
                alanArkaPlani()
        );

        alan.setClickable(true);
        alan.setFocusable(true);

        return alan;
    }

    // ÜNİVERSİTE, KAMPÜS VE FAKÜLTE PANELİ

    private void okulAlanlariniOlustur() {

        LinearLayout panel =
                new LinearLayout(this);

        panel.setOrientation(
                LinearLayout.VERTICAL
        );

        panel.setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(16)
        );

        TextView baslik =
                new TextView(this);

        baslik.setText(
                "Üniversite, Kampüs ve Fakülte"
        );

        baslik.setTextSize(17);

        baslik.setTextColor(
                Color.parseColor("#142A49")
        );

        baslik.setTypeface(
                null,
                Typeface.BOLD
        );

        panel.addView(baslik);

        TextView aciklama =
                new TextView(this);

        aciklama.setText(
                "Eşyayı bulduğun üniversiteyi, "
                        + "kampüsü ve fakülteyi seç. "
                        + "Bu bilgiler akıllı eşleştirmede kullanılacak."
        );

        aciklama.setTextSize(13);

        aciklama.setTextColor(
                Color.parseColor("#64748B")
        );

        LinearLayout.LayoutParams aciklamaParams =
                new LinearLayout.LayoutParams(-1, -2);

        aciklamaParams.topMargin = dp(6);

        panel.addView(
                aciklama,
                aciklamaParams
        );

        btnUniversiteSec =
                secimAlaniOlustur();

        btnKampusSec =
                secimAlaniOlustur();

        btnFakulteSec =
                secimAlaniOlustur();

        LinearLayout.LayoutParams uniParams =
                new LinearLayout.LayoutParams(-1, -2);

        uniParams.topMargin = dp(14);

        panel.addView(
                btnUniversiteSec,
                uniParams
        );

        LinearLayout.LayoutParams kampusParams =
                new LinearLayout.LayoutParams(-1, -2);

        kampusParams.topMargin = dp(10);

        panel.addView(
                btnKampusSec,
                kampusParams
        );

        LinearLayout.LayoutParams fakulteParams =
                new LinearLayout.LayoutParams(-1, -2);

        fakulteParams.topMargin = dp(10);

        panel.addView(
                btnFakulteSec,
                fakulteParams
        );

        okulAlanlariniGuncelle();

        btnUniversiteSec.setOnClickListener(
                v -> universiteSec()
        );

        btnKampusSec.setOnClickListener(
                v -> kampusSec()
        );

        btnFakulteSec.setOnClickListener(
                v -> fakulteSec()
        );

        ViewParent parent =
                etBulunanEsyaAdi.getParent();

        while (parent instanceof ViewGroup) {

            ViewGroup grup =
                    (ViewGroup) parent;

            if (grup instanceof LinearLayout
                    && ((LinearLayout) grup)
                    .getOrientation()
                    == LinearLayout.VERTICAL
                    && icindeMi(
                    grup,
                    etBulunanKategori)) {

                View cocuk =
                        etBulunanEsyaAdi;

                while (cocuk.getParent() != grup) {

                    if (!(cocuk.getParent()
                            instanceof View)) {

                        break;
                    }

                    cocuk =
                            (View) cocuk.getParent();
                }

                int index =
                        grup.indexOfChild(cocuk);

                grup.addView(
                        panel,
                        Math.max(0, index),
                        new LinearLayout.LayoutParams(
                                -1, -2
                        )
                );

                return;
            }

            parent = grup.getParent();
        }

        // Farklı XML düzenleri için yedek yerleşim

        FrameLayout content =
                findViewById(android.R.id.content);

        if (content.getChildCount() == 0) {
            return;
        }

        View eskiEkran =
                content.getChildAt(0);

        content.removeView(eskiEkran);

        LinearLayout yeniEkran =
                new LinearLayout(this);

        yeniEkran.setOrientation(
                LinearLayout.VERTICAL
        );

        yeniEkran.addView(
                panel,
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        yeniEkran.addView(
                eskiEkran,
                new LinearLayout.LayoutParams(
                        -1, 0, 1f
                )
        );

        content.addView(
                yeniEkran,
                new FrameLayout.LayoutParams(
                        -1, -1
                )
        );
    }

    private boolean icindeMi(
            ViewGroup grup,
            View alan) {

        ViewParent parent =
                alan.getParent();

        while (parent != null) {

            if (parent == grup) {
                return true;
            }

            parent = parent.getParent();
        }

        return false;
    }

    private void okulAlanlariniGuncelle() {

        btnUniversiteSec.setText(

                "ÜNİVERSİTE\n"

                        + (seciliUniversite.isEmpty()
                        ? "Üniversite seçmek için dokun"
                        : seciliUniversite)
        );

        btnKampusSec.setText(

                "KAMPÜS / YERLEŞKE\n"

                        + (seciliKampus.isEmpty()
                        ? "Kampüs seçmek için dokun"
                        : seciliKampus)
        );

        btnFakulteSec.setText(

                "FAKÜLTE\n"

                        + (seciliFakulte.isEmpty()
                        ? "Fakülte seçmek için dokun"
                        : seciliFakulte)
        );
    }

    // ÜNİVERSİTE LİSTESİNİ YÜKLE

    private void universiteleriYukle() {

        LinkedHashSet<String> okulAdlari =
                new LinkedHashSet<>();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     getAssets().open(
                                             "universiteler.txt"
                                     ),
                                     StandardCharsets.UTF_8
                             )
                     )) {

            String satir;

            while ((satir = reader.readLine())
                    != null) {

                String okul = satir.trim();

                if (!okul.isEmpty()) {

                    okulAdlari.add(okul);
                }
            }

        } catch (Exception e) {

            mesaj(
                    "Üniversite listesi okunamadı."
            );
        }

        universiteler.clear();

        universiteler.addAll(okulAdlari);

        Collections.sort(
                universiteler,
                String.CASE_INSENSITIVE_ORDER
        );
    }

    // PROFİLDEKİ ÜNİVERSİTE BİLGİLERİNİ AL

    private void profilOkulunuYukle() {

        FirebaseUser user =
                firebaseAuth.getCurrentUser();

        if (user == null) {

            mesaj(
                    "İlan oluşturmak için giriş yapmalısın."
            );

            return;
        }

        firestore.collection("kullanicilar")
                .document(user.getUid())
                .get()

                .addOnSuccessListener(profil -> {

                    FirebaseUser current =
                            firebaseAuth.getCurrentUser();

                    if (current == null
                            || !current.getUid()
                            .equals(user.getUid())) {

                        return;
                    }

                    if (!profil.exists()) {

                        mesaj(
                                "Profil bilgilerin bulunamadı."
                        );

                        return;
                    }

                    profilYuklendi = true;

                    if (okulElleDegisti) {
                        return;
                    }

                    seciliUniversite =
                            alanOku(
                                    profil,
                                    "universite"
                            );

                    seciliUniversiteId =
                            alanOku(
                                    profil,
                                    "universiteId"
                            );

                    seciliKampus =
                            alanOku(
                                    profil,
                                    "kampus"
                            );

                    seciliFakulte =
                            alanOku(
                                    profil,
                                    "fakulte"
                            );

                    if (!seciliUniversite.isEmpty()
                            && !universiteler.contains(
                            seciliUniversite)) {

                        universiteler.add(
                                seciliUniversite
                        );

                        Collections.sort(
                                universiteler,
                                String.CASE_INSENSITIVE_ORDER
                        );
                    }

                    okulAlanlariniGuncelle();

                    if (!seciliUniversite.isEmpty()) {

                        okulVerileriniYukle(
                                seciliUniversite,
                                seciliUniversiteId
                        );
                    }
                })

                .addOnFailureListener(e ->

                        mesaj(
                                "Profil bilgileri alınamadı: "
                                        + e.getMessage()
                        )
                );
    }

    // ÜNİVERSİTE SEÇİMİ

    private void universiteSec() {

        List<String> secenekler =
                new ArrayList<>(universiteler);

        if (!seciliUniversite.isEmpty()
                && !secenekler.contains(
                seciliUniversite)) {

            secenekler.add(
                    seciliUniversite
            );
        }

        listeAc(
                "Üniversite Seç",
                secenekler,
                secilen -> {

                    if (secilen.equals(
                            seciliUniversite)) {

                        return;
                    }

                    okulElleDegisti = true;

                    seciliUniversite = secilen;
                    seciliUniversiteId = "";
                    seciliKampus = "";
                    seciliFakulte = "";

                    kampusler.clear();
                    fakulteler.clear();
                    tumFakulteler.clear();
                    kampusFakulteleri.clear();

                    okulAlanlariniGuncelle();

                    okulVerileriniYukle(
                            seciliUniversite,
                            ""
                    );
                }
        );
    }

    // KAMPÜS SEÇİMİ

    private void kampusSec() {

        if (seciliUniversite.isEmpty()) {

            mesaj(
                    "Önce üniversite seçmelisin."
            );

            return;
        }

        if (okulVerisiYukleniyor) {

            mesaj(
                    "Kampüs listesi yükleniyor."
            );

            return;
        }

        listeAc(
                "Kampüs / Yerleşke Seç",
                new ArrayList<>(kampusler),
                secilen -> {

                    if (secilen.equals(
                            seciliKampus)) {

                        return;
                    }

                    okulElleDegisti = true;

                    seciliKampus = secilen;
                    seciliFakulte = "";

                    fakulteListesiniGuncelle();

                    okulAlanlariniGuncelle();
                }
        );
    }

    // FAKÜLTE SEÇİMİ

    private void fakulteSec() {

        if (seciliUniversite.isEmpty()) {

            mesaj(
                    "Önce üniversite seçmelisin."
            );

            return;
        }

        if (seciliKampus.isEmpty()) {

            mesaj(
                    "Önce kampüs seçmelisin."
            );

            return;
        }

        if (okulVerisiYukleniyor) {

            mesaj(
                    "Fakülte listesi yükleniyor."
            );

            return;
        }

        listeAc(
                "Fakülte Seç",
                new ArrayList<>(fakulteler),
                secilen -> {

                    okulElleDegisti = true;

                    seciliFakulte = secilen;

                    okulAlanlariniGuncelle();
                }
        );
    }

    // FIREBASE OKUL KATALOĞUNU YÜKLE

    private void okulVerileriniYukle(
            String universite,
            String universiteId) {

        final int sorgu = ++okulSorguNo;

        okulVerisiYukleniyor = true;

        kampusler.clear();
        fakulteler.clear();
        tumFakulteler.clear();
        kampusFakulteleri.clear();

        if (!seciliKampus.isEmpty()) {

            kampusler.add(seciliKampus);
        }

        if (!seciliFakulte.isEmpty()) {

            fakulteler.add(seciliFakulte);
        }

        if (universiteId != null
                && !universiteId.trim().isEmpty()
                && !universiteId.startsWith("manuel-")) {

            firestore.collection("okulKatalog")
                    .document(universiteId)
                    .get()

                    .addOnSuccessListener(belge -> {

                        if (sorgu != okulSorguNo) {

                            return;
                        }

                        if (belge.exists()) {

                            katalogdanOku(
                                    belge,
                                    sorgu
                            );

                        } else {

                            okulAdaGoreAra(
                                    universite,
                                    sorgu
                            );
                        }
                    })

                    .addOnFailureListener(e ->

                            okulAdaGoreAra(
                                    universite,
                                    sorgu
                            )
                    );

        } else {

            okulAdaGoreAra(
                    universite,
                    sorgu
            );
        }
    }

    private void okulAdaGoreAra(
            String universite,
            int sorgu) {

        firestore.collection("okulKatalog")
                .whereEqualTo("ad", universite)
                .limit(1)
                .get()

                .addOnSuccessListener(sonuc -> {

                    if (sorgu != okulSorguNo) {
                        return;
                    }

                    okulVerisiYukleniyor = false;

                    if (sonuc.isEmpty()) {
                        return;
                    }

                    katalogdanOku(
                            sonuc.getDocuments().get(0),
                            sorgu
                    );
                })

                .addOnFailureListener(e -> {

                    if (sorgu == okulSorguNo) {

                        okulVerisiYukleniyor = false;

                        mesaj(
                                "Okul listesi yüklenemedi. "
                                        + "Gerekirse kendin yazabilirsin."
                        );
                    }
                });
    }

    private void katalogdanOku(
            DocumentSnapshot belge,
            int sorgu) {

        if (sorgu != okulSorguNo) {
            return;
        }

        okulVerisiYukleniyor = false;

        seciliUniversiteId =
                belge.getId();

        LinkedHashSet<String> kampusSet =
                new LinkedHashSet<>(
                        isimleriOku(
                                belge.get("kampusler")
                        )
                );

        if (!seciliKampus.isEmpty()) {

            kampusSet.add(seciliKampus);
        }

        kampusler.clear();

        kampusler.addAll(kampusSet);

        Collections.sort(
                kampusler,
                String.CASE_INSENSITIVE_ORDER
        );

        tumFakulteler.clear();

        tumFakulteler.addAll(
                isimleriOku(
                        belge.get("fakulteler")
                )
        );

        kampusFakulteleri.clear();

        Object hamBaglantilar =
                belge.get("kampusFakulteleri");

        if (hamBaglantilar instanceof Map<?, ?>) {

            Map<?, ?> baglantilar =
                    (Map<?, ?>) hamBaglantilar;

            for (Map.Entry<?, ?> entry :
                    baglantilar.entrySet()) {

                if (entry.getKey() instanceof String) {

                    String kampusAdi =
                            (String) entry.getKey();

                    List<String> ilgiliFakulteler =
                            isimleriOku(
                                    entry.getValue()
                            );

                    kampusFakulteleri.put(
                            kampusAdi,
                            ilgiliFakulteler
                    );
                }
            }
        }

        if (tumFakulteler.isEmpty()) {

            LinkedHashSet<String> toplam =
                    new LinkedHashSet<>();

            for (List<String> liste :
                    kampusFakulteleri.values()) {

                toplam.addAll(liste);
            }

            tumFakulteler.addAll(toplam);
        }

        fakulteListesiniGuncelle();
    }

    private List<String> isimleriOku(
            Object hamVeri) {

        LinkedHashSet<String> sonuc =
                new LinkedHashSet<>();

        if (hamVeri instanceof List<?>) {

            for (Object item :
                    (List<?>) hamVeri) {

                if (item instanceof String) {

                    String isim =
                            ((String) item).trim();

                    if (!isim.isEmpty()) {

                        sonuc.add(isim);
                    }

                } else if (item instanceof Map<?, ?>) {

                    Map<?, ?> map =
                            (Map<?, ?>) item;

                    Object isim =
                            map.get("ad");

                    if (!(isim instanceof String)) {

                        isim = map.get("isim");
                    }

                    if (isim instanceof String
                            && !((String) isim)
                            .trim().isEmpty()) {

                        sonuc.add(
                                ((String) isim).trim()
                        );
                    }
                }
            }

        } else if (hamVeri instanceof Map<?, ?>) {

            Map<?, ?> map =
                    (Map<?, ?>) hamVeri;

            for (Object key :
                    map.keySet()) {

                if (key instanceof String) {

                    String isim =
                            ((String) key).trim();

                    if (!isim.isEmpty()) {

                        sonuc.add(isim);
                    }
                }
            }
        }

        return new ArrayList<>(sonuc);
    }

    // KAMPÜSE GÖRE FAKÜLTELERİ GÜNCELLE

    private void fakulteListesiniGuncelle() {

        LinkedHashSet<String> liste =
                new LinkedHashSet<>();

        boolean kampusBaglantisiBulundu =
                false;

        for (Map.Entry<String, List<String>> entry :
                kampusFakulteleri.entrySet()) {

            String kampusAnahtar =
                    eslesmeAnahtari(
                            entry.getKey()
                    );

            String seciliAnahtar =
                    eslesmeAnahtari(
                            seciliKampus
                    );

            if (!seciliAnahtar.isEmpty()
                    && kampusAnahtar.equals(
                    seciliAnahtar)) {

                liste.addAll(
                        entry.getValue()
                );

                kampusBaglantisiBulundu = true;

                break;
            }
        }

        if (!kampusBaglantisiBulundu) {

            liste.addAll(tumFakulteler);
        }

        if (!seciliFakulte.isEmpty()) {

            liste.add(seciliFakulte);
        }

        fakulteler.clear();

        fakulteler.addAll(liste);

        Collections.sort(
                fakulteler,
                String.CASE_INSENSITIVE_ORDER
        );
    }

    // ARAMALI SEÇİM PENCERESİ

    private void listeAc(
            String baslik,
            List<String> kaynak,
            SecimSonucu secimSonucu) {

        LinearLayout root =
                new LinearLayout(this);

        root.setOrientation(
                LinearLayout.VERTICAL
        );

        root.setPadding(
                dp(18),
                dp(10),
                dp(18),
                dp(10)
        );

        EditText arama =
                new EditText(this);

        arama.setHint(
                "Listede ara..."
        );

        arama.setSingleLine(true);

        root.addView(arama);

        ListView liste =
                new ListView(this);

        root.addView(
                liste,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(320)
                )
        );

        List<String> hepsi =
                new ArrayList<>(
                        new LinkedHashSet<>(kaynak)
                );

        Collections.sort(
                hepsi,
                String.CASE_INSENSITIVE_ORDER
        );

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_list_item_1,
                        new ArrayList<>()
                );

        liste.setAdapter(adapter);

        Runnable filtrele = () -> {

            String aranan =
                    arama.getText()
                            .toString()
                            .trim()
                            .toLowerCase(TR);

            adapter.clear();

            for (String deger : hepsi) {

                if (deger.toLowerCase(TR)
                        .contains(aranan)) {

                    adapter.add(deger);
                }
            }

            adapter.add(ELLE_YAZ);

            adapter.notifyDataSetChanged();
        };

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle(baslik)

                        .setView(root)

                        .setNegativeButton(
                                "Kapat",
                                null
                        )

                        .create();

        liste.setOnItemClickListener(
                (parent, view, position, id) -> {

                    String secilen =
                            adapter.getItem(position);

                    dialog.dismiss();

                    if (ELLE_YAZ.equals(secilen)) {

                        elleYazPenceresi(
                                baslik,
                                secimSonucu
                        );

                    } else if (secilen != null) {

                        secimSonucu.secildi(secilen);
                    }
                }
        );

        arama.addTextChangedListener(
                new TextWatcher() {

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

                        filtrele.run();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        filtrele.run();

        dialog.show();
    }

    // LİSTEDE OLMAYAN OKULLARI ELLE YAZMA

    private void elleYazPenceresi(
            String baslik,
            SecimSonucu secimSonucu) {

        EditText alan =
                new EditText(this);

        alan.setHint(
                "Adı kendin yaz"
        );

        alan.setSingleLine(true);

        LinearLayout root =
                new LinearLayout(this);

        root.setOrientation(
                LinearLayout.VERTICAL
        );

        root.setPadding(
                dp(20),
                dp(10),
                dp(20),
                dp(10)
        );

        root.addView(alan);

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle(baslik)

                        .setView(root)

                        .setPositiveButton(
                                "Kullan",
                                null
                        )

                        .setNegativeButton(
                                "İptal",
                                null
                        )

                        .create();

        dialog.setOnShowListener(ignored -> {

            Button kullan =
                    dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    );

            kullan.setOnClickListener(v -> {

                String deger =
                        alan.getText()
                                .toString()
                                .trim();

                if (deger.length() < 2
                        || deger.length() > 150) {

                    alan.setError(
                            "2-150 karakter arasında yaz."
                    );

                    return;
                }

                secimSonucu.secildi(deger);

                dialog.dismiss();
            });
        });

        dialog.show();
    }

    // TÜRKÇE KARAKTER VE EŞLEŞME ANAHTARI

    private String eslesmeAnahtari(
            String metin) {

        if (metin == null) {
            return "";
        }

        String sonuc =
                metin.trim()
                        .toLowerCase(TR)
                        .replace("ı", "i");

        sonuc = Normalizer.normalize(
                sonuc,
                Normalizer.Form.NFD
        );

        sonuc = sonuc.replaceAll(
                "\\p{M}",
                ""
        );

        sonuc = sonuc.replaceAll(
                "[^a-z0-9]+",
                " "
        );

        return sonuc.trim()
                .replaceAll("\\s+", " ");
    }

    // FOTOĞRAF SEÇME

    private void fotografSec() {

        Intent intent =
                new Intent(
                        Intent.ACTION_OPEN_DOCUMENT
                );

        intent.setType("image/*");

        intent.addCategory(
                Intent.CATEGORY_OPENABLE
        );

        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
        );

        fotografSecici.launch(intent);
    }

    // BULUNAN EŞYA İLANINI FIREBASE'E KAYDET

    private void bulunanIlaniKaydet() {

        String esyaAdi =
                etBulunanEsyaAdi.getText()
                        .toString().trim();

        String kategori =
                etBulunanKategori.getText()
                        .toString().trim();

        String renk =
                etBulunanRenk.getText()
                        .toString().trim();

        String tarih =
                etBulunanTarih.getText()
                        .toString().trim();

        String aciklama =
                etBulunanAciklama.getText()
                        .toString().trim();

        // Zorunlu alan kontrolleri

        if (esyaAdi.isEmpty()) {

            etBulunanEsyaAdi.setError(
                    "Eşya adı giriniz."
            );

            etBulunanEsyaAdi.requestFocus();

            return;
        }

        if (kategori.isEmpty()) {

            etBulunanKategori.setError(
                    "Kategori giriniz."
            );

            etBulunanKategori.requestFocus();

            return;
        }

        if (renk.isEmpty()) {

            etBulunanRenk.setError(
                    "Renk giriniz."
            );

            etBulunanRenk.requestFocus();

            return;
        }

        if (seciliUniversite.isEmpty()) {

            mesaj(
                    "Eşyayı bulduğun üniversiteyi seç."
            );

            return;
        }

        if (seciliKampus.isEmpty()) {

            mesaj(
                    "Eşyayı bulduğun kampüsü seç."
            );

            return;
        }

        if (seciliFakulte.isEmpty()) {

            mesaj(
                    "Eşyayı bulduğun fakülteyi seç."
            );

            return;
        }

        if (tarih.isEmpty()) {

            etBulunanTarih.setError(
                    "Tarih giriniz."
            );

            etBulunanTarih.requestFocus();

            return;
        }

        if (okulVerisiYukleniyor) {

            mesaj(
                    "Okul bilgileri yükleniyor. "
                            + "Yükleme bitince kaydet."
            );

            return;
        }

        FirebaseUser kullanici =
                firebaseAuth.getCurrentUser();

        if (kullanici == null) {

            mesaj(
                    "İlan oluşturmak için giriş yapmalısın."
            );

            return;
        }

        if (!profilYuklendi) {

            mesaj(
                    "Profil bilgileri henüz yüklenmedi."
            );

            return;
        }

        btnBulunanKaydet.setEnabled(false);

        btnBulunanKaydet.setText(
                "Kaydediliyor..."
        );

        Map<String, Object> ilan =
                new HashMap<>();

        // İlan türü

        ilan.put("tur", "bulunan");

        // YENİ: İlan teslim durumu

        ilan.put("durum", "aktif");

        // QR teslimi tamamlandığında
        // durum teslim_edildi olacak.

        // Eşya bilgileri

        ilan.put("esyaAdi", esyaAdi);
        ilan.put("kategori", kategori);
        ilan.put("renk", renk);
        ilan.put("tarih", tarih);
        ilan.put("aciklama", aciklama);

        // Konum bilgisi

        ilan.put(
                "konum",
                seciliKampus + " / " + seciliFakulte
        );

        // İlan sahibi

        ilan.put(
                "kullaniciId",
                kullanici.getUid()
        );

        // Üniversite bilgileri

        ilan.put(
                "universite",
                seciliUniversite
        );

        ilan.put(
                "universiteId",
                seciliUniversiteId
        );

        ilan.put(
                "kampus",
                seciliKampus
        );

        ilan.put(
                "fakulte",
                seciliFakulte
        );

        // Akıllı eşleşme anahtarları

        ilan.put(
                "universiteAnahtar",
                eslesmeAnahtari(
                        seciliUniversite
                )
        );

        ilan.put(
                "kampusAnahtar",
                eslesmeAnahtari(
                        seciliKampus
                )
        );

        ilan.put(
                "fakulteAnahtar",
                eslesmeAnahtari(
                        seciliFakulte
                )
        );

        ilan.put(
                "kategoriAnahtar",
                eslesmeAnahtari(
                        kategori
                )
        );

        ilan.put(
                "esyaAdiAnahtar",
                eslesmeAnahtari(
                        esyaAdi
                )
        );

        ilan.put(
                "renkAnahtar",
                eslesmeAnahtari(
                        renk
                )
        );

        // İlan oluşturma zamanı

        ilan.put(
                "olusturmaZamani",
                System.currentTimeMillis()
        );

        // Fotoğraf bilgisi

        if (secilenFotografUri != null) {

            ilan.put(
                    "fotografUri",
                    secilenFotografUri.toString()
            );
        }

        // Firebase kayıt işlemi

        firestore.collection("ilanlar")
                .add(ilan)

                .addOnSuccessListener(documentReference -> {

                    kaydetButonunuAc();

                    mesaj(
                            "Bulunan eşya ilanı kaydedildi."
                    );

                    formuTemizle();
                })

                .addOnFailureListener(e -> {

                    kaydetButonunuAc();

                    mesaj(
                            "İlan kaydedilemedi: "
                                    + e.getMessage()
                    );
                });
    }

    // KAYDET BUTONUNU TEKRAR AKTİF ET

    private void kaydetButonunuAc() {

        btnBulunanKaydet.setEnabled(true);

        btnBulunanKaydet.setText(
                "Bulunan İlanını Kaydet"
        );
    }

    // KAYIT SONRASI FORMU TEMİZLE

    private void formuTemizle() {

        etBulunanEsyaAdi.setText("");
        etBulunanKategori.setText("");
        etBulunanRenk.setText("");
        etBulunanTarih.setText("");
        etBulunanAciklama.setText("");

        imgBulunanOnizleme.setImageDrawable(null);

        secilenFotografUri = null;
    }
}