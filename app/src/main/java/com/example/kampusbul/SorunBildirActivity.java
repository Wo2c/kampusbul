package com.example.kampusbul;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SorunBildirActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;

    private final String[] kategoriler = {
            "Uygulama hatası",
            "İlanlarla ilgili sorun",
            "Mesajlaşma sorunu",
            "Teslimat / QR sorunu",
            "Hesap / giriş sorunu",
            "Diğer"
    };

    private FirebaseFirestore db;
    private String uid;

    private Spinner kategori;
    private EditText aciklama;
    private Button gonder;

    private LinearLayout gecmis;
    private LinearLayout itirazKarti;

    private TextView tvCeza;
    private TextView tvItiraz;
    private Button btnItiraz;

    private String mevcutSikayetId = "";

    private ListenerRegistration taleplerDinleyicisi;
    private ListenerRegistration cezaDinleyicisi;
    private ListenerRegistration itirazDinleyicisi;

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

    private TextView metin(
            String text,
            int size,
            int color,
            boolean bold
    ) {

        TextView tv = new TextView(this);

        tv.setText(text);
        tv.setTextSize(size);
        tv.setTextColor(color);

        if (bold) {
            tv.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return tv;
    }

    private GradientDrawable arkaPlan() {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(Color.WHITE);
        drawable.setCornerRadius(dp(16));

        drawable.setStroke(
                dp(1),
                0xFFE5DDF2
        );

        return drawable;
    }

    // =====================================
    // KULLANICI EKRANI
    // =====================================

    private void ekranOlustur() {

        ScrollView scroll = new ScrollView(this);

        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFFF8F7FC);

        LinearLayout root = new LinearLayout(this);

        root.setOrientation(LinearLayout.VERTICAL);

        root.setPadding(
                dp(18),
                dp(22),
                dp(18),
                dp(24)
        );

        scroll.addView(root);
        setContentView(scroll);

        Button geri = new Button(this);

        geri.setText("‹ Geri Dön");
        geri.setAllCaps(false);

        root.addView(geri);

        geri.setOnClickListener(
                v -> finish()
        );

        TextView title = metin(
                "⚠ Sorun Bildir",
                25, KOYU, true
        );

        title.setPadding(
                0, dp(18), 0, dp(8)
        );

        root.addView(title);

        TextView bilgi = metin(
                "Sorunun iki yönetici tarafından incelenir. "
                        + "Bu ekran uygulama ve destek talepleri içindir. "
                        + "Kullanıcı şikâyetleri için ilgili kişinin "
                        + "profilindeki Şikâyet Et butonunu kullan.",
                13, GRI, false
        );

        bilgi.setPadding(
                0, 0, 0, dp(18)
        );

        root.addView(bilgi);

        root.addView(
                metin(
                        "Sorunun konusu",
                        15, KOYU, true
                )
        );

        kategori = new Spinner(this);

        kategori.setAdapter(
                new ArrayAdapter<>(
                        this,
                        android.R.layout
                                .simple_spinner_dropdown_item,
                        kategoriler
                )
        );

        root.addView(
                kategori,
                new LinearLayout.LayoutParams(
                        -1, dp(52)
                )
        );

        TextView aciklamaBaslik = metin(
                "Açıklama (15–1000 karakter)",
                15, KOYU, true
        );

        aciklamaBaslik.setPadding(
                0, dp(16), 0, dp(6)
        );

        root.addView(aciklamaBaslik);

        aciklama = new EditText(this);

        aciklama.setHint(
                "Sorunu ne zaman ve hangi ekranda "
                        + "yaşadığını anlat..."
        );

        aciklama.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );

        aciklama.setGravity(Gravity.TOP);
        aciklama.setMinLines(4);
        aciklama.setMaxLines(8);

        aciklama.setFilters(
                new InputFilter[]{
                        new InputFilter.LengthFilter(1000)
                }
        );

        root.addView(
                aciklama,
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        gonder = new Button(this);

        gonder.setText("Yöneticilere Gönder");
        gonder.setAllCaps(false);
        gonder.setTextColor(Color.WHITE);

        gonder.setBackgroundTintList(
                ColorStateList.valueOf(MOR)
        );

        LinearLayout.LayoutParams gp =
                new LinearLayout.LayoutParams(
                        -1, dp(52)
                );

        gp.topMargin = dp(15);

        root.addView(gonder, gp);

        gonder.setOnClickListener(
                v -> gondermeOnayi()
        );

        // =====================================
        // CEZA ITIRAZ KARTI
        // =====================================

        itirazKarti = new LinearLayout(this);

        itirazKarti.setOrientation(
                LinearLayout.VERTICAL
        );

        itirazKarti.setPadding(
                dp(15), dp(15),
                dp(15), dp(15)
        );

        itirazKarti.setBackground(
                arkaPlan()
        );

        LinearLayout.LayoutParams ip =
                new LinearLayout.LayoutParams(
                        -1, -2
                );

        ip.topMargin = dp(22);

        root.addView(itirazKarti, ip);

        itirazKarti.setVisibility(View.GONE);

        itirazKarti.addView(
                metin(
                        "⚖ Cezaya İtiraz Et",
                        19, KOYU, true
                )
        );

        tvCeza = metin(
                "Ceza bilgisi yükleniyor...",
                13, GRI, false
        );

        tvCeza.setPadding(
                0, dp(10), 0, dp(8)
        );

        itirazKarti.addView(tvCeza);

        tvItiraz = metin(
                "", 13, MOR, false
        );

        itirazKarti.addView(tvItiraz);

        btnItiraz = new Button(this);

        btnItiraz.setText("Cezaya İtiraz Yaz");
        btnItiraz.setAllCaps(false);
        btnItiraz.setTextColor(Color.WHITE);

        btnItiraz.setBackgroundTintList(
                ColorStateList.valueOf(MOR)
        );

        itirazKarti.addView(btnItiraz);

        btnItiraz.setOnClickListener(
                v -> itirazPenceresi()
        );

        // =====================================
        // GECMIS DESTEK TALEPLERI
        // =====================================

        TextView gecmisBaslik = metin(
                "Geçmiş Destek Taleplerim",
                19, KOYU, true
        );

        gecmisBaslik.setPadding(
                0, dp(24), 0, dp(12)
        );

        root.addView(gecmisBaslik);

        gecmis = new LinearLayout(this);

        gecmis.setOrientation(
                LinearLayout.VERTICAL
        );

        root.addView(gecmis);

        durum("Talepler yükleniyor...");
    }

    // =====================================
    // NORMAL SORUN BILDIR
    // =====================================

    private void gondermeOnayi() {

        String mesaj = aciklama.getText()
                .toString().trim();

        if (mesaj.length() < 15
                || mesaj.length() > 1000) {

            aciklama.setError(
                    "15–1000 karakter arasında açıklama yaz."
            );
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Sorun bildirilsin mi?")
                .setMessage(
                        "Talebin yöneticilerin destek "
                                + "ekranına gönderilecek."
                )
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton(
                        "Gönder",
                        (d, w) -> talepKaydet(mesaj)
                )
                .show();
    }

    private void talepKaydet(String mesaj) {

        gonder.setEnabled(false);

        Map<String, Object> veri =
                new HashMap<>();

        veri.put("gonderenUid", uid);

        veri.put(
                "kategori",
                kategoriler[
                        kategori.getSelectedItemPosition()
                        ]
        );

        veri.put("aciklama", mesaj);
        veri.put("durum", "beklemede");

        veri.put(
                "olusturmaZamani",
                FieldValue.serverTimestamp()
        );

        db.collection("destekTalepleri")
                .add(veri)
                .addOnSuccessListener(ref -> {

                    gonder.setEnabled(true);
                    aciklama.setText("");

                    Toast.makeText(
                            this,
                            "Sorunun yöneticilere iletildi.",
                            Toast.LENGTH_LONG
                    ).show();
                })
                .addOnFailureListener(e -> {

                    gonder.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Gönderilemedi: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void durum(String s) {

        gecmis.removeAllViews();

        TextView t = metin(
                s, 14, GRI, false
        );

        t.setPadding(
                dp(6), dp(12),
                dp(6), dp(12)
        );

        gecmis.addView(t);
    }

    // =====================================
    // AKTIF CEZAYI KONTROL ET
    // =====================================

    private void cezaDinle() {

        if (cezaDinleyicisi != null) {
            cezaDinleyicisi.remove();
        }

        cezaDinleyicisi = db
                .collection("cezalar")
                .document(uid)
                .addSnapshotListener((ceza, hata) -> {

                    if (hata != null
                            || ceza == null
                            || !ceza.exists()) {

                        itirazKarti.setVisibility(
                                View.GONE
                        );
                        return;
                    }

                    boolean kalici =
                            Boolean.TRUE.equals(
                                    ceza.getBoolean("kaliciBan")
                            );

                    Date bitis =
                            ceza.getDate("bitis");

                    boolean aktif = kalici
                            || (
                            bitis != null
                                    && bitis.after(new Date())
                    );

                    String id =
                            alan(ceza, "sonSikayetId");

                    if (!aktif || id.isEmpty()) {

                        itirazKarti.setVisibility(
                                View.GONE
                        );
                        return;
                    }

                    itirazKarti.setVisibility(
                            View.VISIBLE
                    );

                    mevcutSikayetId = id;

                    Long gun = ceza.getLong("cezaGun");

                    String cezaAdi = kalici
                            ? "Kalıcı ban"
                            : gun == null
                              ? "Süreli ceza"
                              : gun + " gün";

                    tvCeza.setText(
                            "Aktif ceza: "
                                    + cezaAdi
                                    + "\nGerekçe: "
                                    + alan(ceza, "sonGerekce")
                                    + "\nBitiş: "
                                    + (
                                    kalici
                                            ? "Süresiz"
                                            : new SimpleDateFormat(
                                            "dd.MM.yyyy HH:mm",
                                            new Locale("tr", "TR")
                                    ).format(bitis)
                            )
                    );

                    itirazDurumunuDinle(id);
                });
    }

    // =====================================
    // ITIRAZ VAR MI, KARAR VERILDI MI?
    // =====================================

    private void itirazDurumunuDinle(
            String sikayetId
    ) {

        if (itirazDinleyicisi != null) {
            itirazDinleyicisi.remove();
        }

        final String beklenen = sikayetId;

        itirazDinleyicisi = db
                .collection("cezaItirazlari")
                .document(
                        sikayetId + "_" + uid
                )
                .addSnapshotListener((doc, hata) -> {

                    if (!beklenen.equals(
                            mevcutSikayetId
                    )) {
                        return;
                    }

                    if (hata != null) {

                        tvItiraz.setText(
                                "İtiraz bilgisi okunamadı."
                        );

                        btnItiraz.setEnabled(false);
                        return;
                    }

                    boolean kayitVar =
                            doc != null && doc.exists();

                    btnItiraz.setVisibility(
                            kayitVar
                                    ? View.GONE
                                    : View.VISIBLE
                    );

                    if (!kayitVar) {

                        tvItiraz.setText(
                                "Bu ceza için henüz itiraz göndermedin."
                        );

                    } else {

                        String durum =
                                alan(doc, "durum");

                        String baslik =
                                "kabul".equals(durum)
                                        ? "✅ İtiraz kabul edildi"
                                        : "red".equals(durum)
                                          ? "❌ İtiraz reddedildi"
                                          : "⏳ İtirazın inceleniyor";

                        String cevap =
                                alan(doc, "cevap");

                        tvItiraz.setText(
                                baslik
                                        + (
                                        cevap.isEmpty()
                                                ? ""
                                                : "\nYönetici yanıtı: "
                                                  + cevap
                                )
                        );
                    }
                });
    }

    // =====================================
    // ITIRAZ PENCERESI
    // =====================================

    private void itirazPenceresi() {

        if (mevcutSikayetId.isEmpty()) {
            return;
        }

        EditText mesaj = new EditText(this);

        mesaj.setHint(
                "Cezanın neden hatalı olduğunu açıkla "
                        + "(20–1000 karakter)"
        );

        mesaj.setMinLines(4);
        mesaj.setMaxLines(8);

        mesaj.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE
        );

        mesaj.setFilters(
                new InputFilter[]{
                        new InputFilter.LengthFilter(1000)
                }
        );

        LinearLayout holder =
                new LinearLayout(this);

        holder.setPadding(
                dp(16), 0, dp(16), 0
        );

        holder.addView(
                mesaj,
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle("⚖ Cezaya İtiraz")
                        .setMessage(
                                "İtirazın iki adminin paneline "
                                        + "gönderilecek. "
                                        + "Bu ceza için bir kez "
                                        + "itiraz yazabilirsin."
                        )
                        .setView(holder)
                        .setNegativeButton(
                                "Vazgeç", null
                        )
                        .setPositiveButton(
                                "İtirazı Gönder", null
                        )
                        .create();

        dialog.setOnShowListener(v ->

                dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                ).setOnClickListener(x -> {

                    String aciklama = mesaj.getText()
                            .toString().trim();

                    if (aciklama.length() < 20
                            || aciklama.length() > 1000) {

                        mesaj.setError(
                                "20–1000 karakter açıklama yaz."
                        );
                        return;
                    }

                    Button send =
                            dialog.getButton(
                                    AlertDialog.BUTTON_POSITIVE
                            );

                    send.setEnabled(false);

                    String id = mevcutSikayetId;

                    Map<String, Object> veri =
                            new HashMap<>();

                    veri.put("uid", uid);
                    veri.put("sikayetId", id);
                    veri.put("aciklama", aciklama);
                    veri.put("durum", "beklemede");

                    veri.put(
                            "zaman",
                            FieldValue.serverTimestamp()
                    );

                    db.collection("cezaItirazlari")
                            .document(id + "_" + uid)
                            .set(veri)
                            .addOnSuccessListener(z -> {

                                dialog.dismiss();

                                Toast.makeText(
                                        this,
                                        "İtirazın adminlere iletildi.",
                                        Toast.LENGTH_LONG
                                ).show();
                            })
                            .addOnFailureListener(e -> {

                                send.setEnabled(true);

                                Toast.makeText(
                                        this,
                                        "İtiraz gönderilemedi: "
                                                + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                })
        );

        dialog.show();
    }

    // =====================================
    // EKRAN BASLAYINCA DINLEYICILERI AC
    // =====================================

    @Override
    protected void onStart() {
        super.onStart();

        cezaDinle();

        if (taleplerDinleyicisi != null) {
            taleplerDinleyicisi.remove();
        }

        taleplerDinleyicisi = db
                .collection("destekTalepleri")
                .whereEqualTo("gonderenUid", uid)
                .limit(50)
                .addSnapshotListener((sonuc, hata) -> {

                    if (hata != null) {

                        durum(
                                "Talepler okunamadı: "
                                        + hata.getMessage()
                        );
                        return;
                    }

                    if (sonuc == null || sonuc.isEmpty()) {

                        durum(
                                "Henüz destek talebin yok."
                        );
                        return;
                    }

                    gecmis.removeAllViews();

                    for (DocumentSnapshot doc :
                            sonuc.getDocuments()) {

                        talepKartiniEkle(doc);
                    }
                });
    }

    // =====================================
    // KULLANICININ DESTEK TALEPLERI
    // =====================================

    private void talepKartiniEkle(
            DocumentSnapshot doc
    ) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                dp(14), dp(14),
                dp(14), dp(14)
        );

        card.setBackground(arkaPlan());

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(
                        -1, -2
                );

        p.bottomMargin = dp(10);

        gecmis.addView(card, p);

        String durum = alan(doc, "durum");

        String durumEtiketi =
                "cozuldu".equals(durum)
                        ? "✅ Çözüldü"
                        : "reddedildi".equals(durum)
                          ? "❌ Reddedildi"
                          : "⏳ Beklemede";

        card.addView(
                metin(
                        alan(doc, "kategori")
                                + " • "
                                + durumEtiketi,
                        15, KOYU, true
                )
        );

        TextView desc = metin(
                alan(doc, "aciklama"),
                13, GRI, false
        );

        desc.setPadding(
                0, dp(7), 0, dp(5)
        );

        card.addView(desc);

        Date tarih =
                doc.getDate("olusturmaZamani");

        if (tarih != null) {

            card.addView(
                    metin(
                            new SimpleDateFormat(
                                    "dd.MM.yyyy HH:mm",
                                    new Locale("tr", "TR")
                            ).format(tarih),
                            11, GRI, false
                    )
            );
        }

        String cevap = alan(doc, "cevap");

        if (!cevap.isEmpty()) {

            TextView response = metin(
                    "Yönetici yanıtı:\n" + cevap,
                    13, MOR, false
            );

            response.setPadding(
                    0, dp(10), 0, 0
            );

            card.addView(response);
        }
    }

    private String alan(
            DocumentSnapshot doc,
            String key
    ) {

        if (doc == null || !doc.exists()) {
            return "";
        }

        String s = doc.getString(key);

        return s == null ? "" : s.trim();
    }

    // =====================================
    // EKRAN KAPANINCA DINLEYICILERI KAPAT
    // =====================================

    @Override
    protected void onStop() {

        if (taleplerDinleyicisi != null) {
            taleplerDinleyicisi.remove();
            taleplerDinleyicisi = null;
        }

        if (cezaDinleyicisi != null) {
            cezaDinleyicisi.remove();
            cezaDinleyicisi = null;
        }

        if (itirazDinleyicisi != null) {
            itirazDinleyicisi.remove();
            itirazDinleyicisi = null;
        }

        super.onStop();
    }
}