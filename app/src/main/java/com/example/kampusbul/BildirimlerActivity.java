package com.example.kampusbul;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BildirimlerActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;

    private FirebaseFirestore db;
    private String uid;

    private LinearLayout cezaAlani;
    private LinearLayout itirazAlani;
    private LinearLayout profilAlani;
    private LinearLayout destekAlani;

    private ListenerRegistration cezaListener;
    private ListenerRegistration itirazListener;
    private ListenerRegistration profilListener;
    private ListenerRegistration destekListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        uid = user.getUid();
        db = FirebaseFirestore.getInstance();

        ekranOlustur();
    }

    private int dp(int s) {
        return (int) (
                getResources().getDisplayMetrics().density * s + 0.5f
        );
    }

    private String alan(DocumentSnapshot d, String key) {
        if (d == null || !d.exists()) return "";

        String s = d.getString(key);
        return s == null ? "" : s;
    }

    private TextView metin(
            String str,
            int size,
            int color,
            boolean bold
    ) {
        TextView t = new TextView(this);
        t.setText(str);
        t.setTextColor(color);
        t.setTextSize(size);

        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return t;
    }

    private String tarih(Date d) {
        return d == null
                ? ""
                : new SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                new Locale("tr", "TR")
        ).format(d);
    }

    private void ekranOlustur() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFFF8F7FC);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(17), dp(22), dp(17), dp(28));

        scroll.addView(root);
        setContentView(scroll);

        Button geri = new Button(this);
        geri.setText("‹ Geri Dön");
        geri.setAllCaps(false);
        root.addView(geri);
        geri.setOnClickListener(v -> finish());

        TextView baslik = metin("🔔 Bildirimlerim", 25, KOYU, true);
        baslik.setPadding(0, dp(15), 0, dp(7));
        root.addView(baslik);

        TextView bilgi = metin(
                "Ceza, itiraz, destek ve profil değişikliklerin burada görünür. "
                        + "Bu ekran uygulama içi bildirim geçmişidir.",
                13,
                GRI,
                false
        );

        bilgi.setPadding(0, 0, 0, dp(17));
        root.addView(bilgi);

        cezaAlani = bolum(root, "🛡 Ceza Durumum");
        itirazAlani = bolum(root, "⚖ İtiraz Sonucu");
        profilAlani = bolum(root, "👤 Profil İşlemlerim");
        destekAlani = bolum(root, "💬 Destek Yanıtları");
    }

    private LinearLayout bolum(LinearLayout root, String ad) {
        TextView baslik = metin(ad, 18, KOYU, true);
        baslik.setPadding(0, dp(19), 0, dp(9));
        root.addView(baslik);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        root.addView(panel);

        return panel;
    }

    private void bos(LinearLayout panel, String str) {
        panel.removeAllViews();

        TextView tv = metin(str, 13, GRI, false);
        tv.setPadding(dp(12), dp(13), dp(12), dp(13));
        panel.addView(tv);
    }

    private LinearLayout kart(LinearLayout panel) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(14));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), 0xFFE7E1F2);
        card.setBackground(bg);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(10);

        panel.addView(card, p);
        return card;
    }

    private void aciklama(LinearLayout card, String text) {
        TextView tv = metin(text, 13, GRI, false);
        tv.setPadding(0, dp(7), 0, 0);
        card.addView(tv);
    }

    @Override
    protected void onStart() {
        super.onStart();
        dinle();
    }

    private void dinle() {
        temizle();

        bos(cezaAlani, "Ceza kaydı kontrol ediliyor...");
        bos(itirazAlani, "İtiraz kaydı kontrol ediliyor...");
        bos(profilAlani, "Profil bildirimleri yükleniyor...");
        bos(destekAlani, "Destek yanıtları yükleniyor...");

        cezaListener = db.collection("cezalar")
                .document(uid)
                .addSnapshotListener((doc, error) -> {

                    if (error != null) {
                        bos(
                                cezaAlani,
                                "Ceza bilgisi okunamadı: " + error.getMessage()
                        );
                        return;
                    }

                    cezaAlani.removeAllViews();

                    if (doc == null || !doc.exists()) {
                        bos(cezaAlani, "Herhangi bir ceza kaydın bulunmuyor.");
                        bos(itirazAlani, "İtiraz bulunmuyor.");
                        return;
                    }

                    boolean kalici = Boolean.TRUE.equals(
                            doc.getBoolean("kaliciBan")
                    );

                    Date bitis = doc.getDate("bitis");

                    boolean aktif = kalici
                            || (bitis != null && bitis.after(new Date()));

                    boolean adminKaldirdi = Boolean.TRUE.equals(
                            doc.getBoolean("adminKaldirdi")
                    );

                    boolean itirazKaldirdi = Boolean.TRUE.equals(
                            doc.getBoolean("itirazlaKaldirildi")
                    );

                    Long gun = doc.getLong("cezaGun");

                    LinearLayout card = kart(cezaAlani);

                    boolean eskiKalici = Boolean.TRUE.equals(
                            doc.getBoolean("kaldirilanKaliciBan")
                    );

                    Long eskiGun = doc.getLong("kaldirilanCezaGun");

                    String tur;

                    if (adminKaldirdi) {
                        tur = eskiKalici
                                ? "Süresiz"
                                : (eskiGun == null ? "Eski ceza" : eskiGun + " gün");

                    } else if (itirazKaldirdi) {
                        tur = "İtiraz sonucu kaldırılan ceza";

                    } else {
                        tur = kalici
                                ? "Süresiz"
                                : (gun == null ? "Süreli" : gun + " gün");
                    }

                    String durum = adminKaldirdi
                            ? "✅ Yönetici tarafından kaldırıldı"
                            : itirazKaldirdi
                              ? "✅ İtiraz üzerine kaldırıldı"
                              : aktif
                                ? "⛔ Aktif ceza"
                                : "✅ Cezanın süresi doldu";

                    card.addView(
                            metin(
                                    durum,
                                    16,
                                    aktif ? 0xFFB42336 : MOR,
                                    true
                            )
                    );

                    aciklama(
                            card,
                            "Ceza: " + tur
                                    + "\nGerekçe: " + alan(doc, "sonGerekce")
                                    + "\nCeza tarihi: " + tarih(
                                    doc.getDate("sonKararZamani")
                            )
                                    + "\nBitiş: "
                                    + (kalici ? "Süresiz" : tarih(bitis))
                    );

                    if (adminKaldirdi) {
                        aciklama(
                                card,
                                "Kaldırma gerekçesi: "
                                        + alan(doc, "kaldirmaGerekcesi")
                        );
                    }

                    if (aktif) {
                        Button itirazEt = new Button(this);
                        itirazEt.setAllCaps(false);
                        itirazEt.setText("⚖ Cezaya İtiraz Et");
                        card.addView(itirazEt);

                        itirazEt.setOnClickListener(v ->
                                startActivity(
                                        new Intent(
                                                this,
                                                SorunBildirActivity.class
                                        )
                                )
                        );
                    }

                    String sikayetId = alan(doc, "sonSikayetId");

                    if (!sikayetId.isEmpty()) {
                        itiraziDinle(sikayetId);
                    } else {
                        bos(
                                itirazAlani,
                                "Bu ceza için itiraz kaydı bulunmuyor."
                        );
                    }
                });

        profilListener = db.collection("bildirimler")
                .document(uid)
                .collection("kayitlar")
                .orderBy("zaman", Query.Direction.DESCENDING)
                .limit(60)
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        bos(
                                profilAlani,
                                "Bildirimler okunamadı: " + error.getMessage()
                        );
                        return;
                    }

                    profilAlani.removeAllViews();

                    if (snapshot == null || snapshot.isEmpty()) {
                        bos(
                                profilAlani,
                                "Henüz kayıtlı profil bildirimi yok."
                        );
                        return;
                    }

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        LinearLayout c = kart(profilAlani);

                        c.addView(
                                metin(
                                        alan(doc, "baslik"),
                                        15,
                                        MOR,
                                        true
                                )
                        );

                        aciklama(
                                c,
                                alan(doc, "mesaj")
                                        + "\n"
                                        + tarih(doc.getDate("zaman"))
                        );
                    }
                });

        destekListener = db.collection("destekTalepleri")
                .whereEqualTo("gonderenUid", uid)
                .limit(50)
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        bos(
                                destekAlani,
                                "Destek geçmişi okunamadı: "
                                        + error.getMessage()
                        );
                        return;
                    }

                    destekAlani.removeAllViews();
                    int sayi = 0;

                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {

                            String durum = alan(doc, "durum");

                            if ("beklemede".equals(durum)) {
                                continue;
                            }

                            LinearLayout c = kart(destekAlani);

                            c.addView(
                                    metin(
                                            "cozuldu".equals(durum)
                                                    ? "✅ Destek talebin çözüldü"
                                                    : "ℹ Destek talebin sonuçlandı",
                                            15,
                                            MOR,
                                            true
                                    )
                            );

                            aciklama(
                                    c,
                                    "Konu: " + alan(doc, "kategori")
                                            + "\nYanıt: " + alan(doc, "cevap")
                                            + "\n"
                                            + tarih(doc.getDate("kararZamani"))
                            );

                            sayi++;
                        }
                    }

                    if (sayi == 0) {
                        bos(
                                destekAlani,
                                "Sonuçlanmış destek talebi bulunmuyor."
                        );
                    }
                });
    }

    private void itiraziDinle(String sikayetId) {
        if (itirazListener != null) {
            itirazListener.remove();
        }

        bos(itirazAlani, "İtiraz kontrol ediliyor...");

        itirazListener = db.collection("cezaItirazlari")
                .document(sikayetId + "_" + uid)
                .addSnapshotListener((doc, error) -> {

                    if (error != null) {
                        bos(
                                itirazAlani,
                                "İtiraz okunamadı: " + error.getMessage()
                        );
                        return;
                    }

                    itirazAlani.removeAllViews();

                    if (doc == null || !doc.exists()) {
                        bos(
                                itirazAlani,
                                "Bu ceza için henüz itiraz bulunmuyor."
                        );
                        return;
                    }

                    String durum = alan(doc, "durum");

                    LinearLayout c = kart(itirazAlani);

                    c.addView(
                            metin(
                                    "kabul".equals(durum)
                                            ? "✅ İtiraz kabul edildi"
                                            : "red".equals(durum)
                                              ? "❌ İtiraz reddedildi"
                                              : "⏳ İtiraz inceleniyor",
                                    15,
                                    MOR,
                                    true
                            )
                    );

                    aciklama(
                            c,
                            "İtirazın: " + alan(doc, "aciklama")
                                    + "\nYönetici yanıtı: "
                                    + alan(doc, "cevap")
                                    + "\n"
                                    + tarih(doc.getDate("kararZamani"))
                    );
                });
    }

    private void temizle() {
        if (cezaListener != null) {
            cezaListener.remove();
            cezaListener = null;
        }

        if (itirazListener != null) {
            itirazListener.remove();
            itirazListener = null;
        }

        if (profilListener != null) {
            profilListener.remove();
            profilListener = null;
        }

        if (destekListener != null) {
            destekListener.remove();
            destekListener = null;
        }
    }

    @Override
    protected void onStop() {
        temizle();
        super.onStop();
    }
}