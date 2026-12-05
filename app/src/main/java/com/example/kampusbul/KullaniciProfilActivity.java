package com.example.kampusbul;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class KullaniciProfilActivity
        extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;

    private FirebaseFirestore db;

    private String kullaniciId;
    private String sohbetId;

    private KampusProfilGorseli resim;

    private TextView ad;
    private TextView okul;
    private TextView puan;
    private TextView sayi;

    private LinearLayout yorumlar;

    private ListenerRegistration profilDinleyici;
    private ListenerRegistration yorumDinleyici;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        kullaniciId = getIntent()
                .getStringExtra("kullaniciId");

        sohbetId = getIntent()
                .getStringExtra("sohbetId");

        if (sohbetId == null) {
            sohbetId = "";
        }

        if (user == null
                || kullaniciId == null
                || kullaniciId.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Profil açılamadı.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        ekranOlustur(user.getUid());
    }

    private int dp(int n) {
        return (int) (
                n
                        * getResources().getDisplayMetrics().density
                        + 0.5f
        );
    }

    private TextView yazi(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView text = new TextView(this);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {

            text.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return text;
    }

    private LinearLayout kart(
            LinearLayout ana
    ) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(16),
                dp(16),
                dp(16),
                dp(16)
        );

        GradientDrawable bg =
                new GradientDrawable();

        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(16));

        bg.setStroke(
                dp(1),
                0xFFE7DEF5
        );

        card.setBackground(bg);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);

        p.bottomMargin = dp(14);

        ana.addView(card, p);

        return card;
    }

    private void ekranOlustur(
            String benimUid
    ) {

        ScrollView scroll = new ScrollView(this);

        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFFF8F7FC);

        LinearLayout ana = new LinearLayout(this);

        ana.setPadding(
                dp(18),
                dp(23),
                dp(18),
                dp(24)
        );

        ana.setOrientation(
                LinearLayout.VERTICAL
        );

        scroll.addView(ana);

        setContentView(scroll);

        Button geri = new Button(this);

        geri.setText("‹ Geri Dön");
        geri.setAllCaps(false);

        ana.addView(geri);

        geri.setOnClickListener(
                v -> finish()
        );

        TextView baslik = yazi(
                "Kullanıcı Profili",
                24,
                KOYU,
                true
        );

        baslik.setPadding(
                0,
                dp(14),
                0,
                dp(14)
        );

        ana.addView(baslik);

        // PROFIL KARTI

        LinearLayout kimlik = kart(ana);

        kimlik.setGravity(
                Gravity.CENTER_HORIZONTAL
        );

        resim = new KampusProfilGorseli(this);

        kimlik.addView(
                resim,
                new LinearLayout.LayoutParams(
                        dp(110),
                        dp(110)
                )
        );

        ad = yazi(
                "Kullanıcı yükleniyor...",
                20,
                KOYU,
                true
        );

        ad.setGravity(Gravity.CENTER);

        ad.setPadding(
                0,
                dp(12),
                0,
                dp(5)
        );

        kimlik.addView(ad);

        okul = yazi(
                "",
                14,
                GRI,
                false
        );

        okul.setGravity(Gravity.CENTER);

        kimlik.addView(okul);

        puan = yazi(
                "⭐ Henüz puan yok",
                20,
                MOR,
                true
        );

        puan.setGravity(Gravity.CENTER);

        puan.setPadding(
                0,
                dp(15),
                0,
                dp(5)
        );

        kimlik.addView(puan);

        sayi = yazi(
                "0 değerlendirme",
                13,
                GRI,
                false
        );

        sayi.setGravity(Gravity.CENTER);

        kimlik.addView(sayi);

        // YENI: KULLANICIYI SIKAYET ET

        if (!benimUid.equals(kullaniciId)) {

            Button report = new Button(this);

            report.setText(
                    "⚠ Bu Kullanıcıyı Şikâyet Et"
            );

            report.setAllCaps(false);
            report.setTextColor(Color.WHITE);

            report.setBackgroundTintList(
                    android.content.res.ColorStateList
                            .valueOf(0xFFB42336)
            );

            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(
                            -1,
                            dp(48)
                    );

            p.topMargin = dp(13);

            kimlik.addView(report, p);

            report.setOnClickListener(
                    v -> sikayetSohbetiSec(benimUid)
            );
        }

        // YORUMLAR

        LinearLayout yorumKarti = kart(ana);

        yorumKarti.addView(
                yazi(
                        "💬 Kullanıcıya Yapılan Yorumlar",
                        19,
                        KOYU,
                        true
                )
        );

        TextView bilgi = yazi(
                "Onaylı teslimatlardan sonraki "
                        + "yıldız ve yorumlar",
                12,
                GRI,
                false
        );

        bilgi.setPadding(
                0,
                dp(8),
                0,
                dp(14)
        );

        yorumKarti.addView(bilgi);

        yorumlar = new LinearLayout(this);

        yorumlar.setOrientation(
                LinearLayout.VERTICAL
        );

        yorumKarti.addView(yorumlar);

        durum("Yorumlar yükleniyor...");
    }

    // =====================================
    // SIKAYETIN ILGILI SOHBETINI SEC
    // =====================================

    private void sikayetSohbetiSec(
            String benimUid
    ) {

        if (!sohbetId.isEmpty()) {

            sikayetEkraniniAc(sohbetId);
            return;
        }

        db.collection("sohbetler")
                .whereArrayContains(
                        "katilimcilar",
                        benimUid
                )
                .limit(100)
                .get()
                .addOnSuccessListener(result -> {

                    List<String> ids =
                            new ArrayList<>();

                    List<String> titles =
                            new ArrayList<>();

                    titles.add(
                            "Genel profil şikâyeti "
                                    + "(sohbet seçmeden)"
                    );

                    ids.add("");

                    for (DocumentSnapshot doc :
                            result.getDocuments()) {

                        Object participants =
                                doc.get("katilimcilar");

                        if (!(participants instanceof List<?>)
                                || !((List<?>) participants)
                                .contains(kullaniciId)) {

                            continue;
                        }

                        String item =
                                doc.getString("esyaAdi");

                        titles.add(
                                "📦 "
                                        + (
                                        item == null || item.isEmpty()
                                                ? "Eşya ilanı"
                                                : item
                                )
                                        + " • "
                                        + doc.getId()
                        );

                        ids.add(doc.getId());
                    }

                    new AlertDialog.Builder(this)
                            .setTitle(
                                    "Şikâyet hangi ilanla ilgili?"
                            )
                            .setItems(
                                    titles.toArray(new String[0]),
                                    (dialog, which) ->
                                            sikayetEkraniniAc(
                                                    ids.get(which)
                                            )
                            )
                            .setNegativeButton(
                                    "Vazgeç",
                                    null
                            )
                            .show();
                })
                .addOnFailureListener(e ->
                        sikayetEkraniniAc("")
                );
    }

    private void sikayetEkraniniAc(
            String secilenSohbet
    ) {

        Intent intent = new Intent(
                this,
                SikayetEtActivity.class
        );

        intent.putExtra(
                "hedefUid",
                kullaniciId
        );

        intent.putExtra(
                "sohbetId",
                secilenSohbet
        );

        startActivity(intent);
    }

    private void durum(String metin) {

        yorumlar.removeAllViews();

        TextView t = yazi(
                metin,
                14,
                GRI,
                false
        );

        t.setGravity(Gravity.CENTER);

        t.setPadding(
                dp(10),
                dp(20),
                dp(10),
                dp(20)
        );

        yorumlar.addView(t);
    }

    // =====================================
    // PROFILI VE YORUMLARI DINLE
    // =====================================

    @Override
    protected void onStart() {
        super.onStart();

        profilDinleyici =
                db.collection("kullanicilar")
                        .document(kullaniciId)
                        .addSnapshotListener((doc, e) -> {

                            if (e != null
                                    || doc == null
                                    || !doc.exists()) {

                                ad.setText(
                                        "Profil bulunamadı"
                                );

                                return;
                            }

                            String name =
                                    doc.getString("adSoyad");

                            ad.setText(
                                    name == null || name.isEmpty()
                                            ? "Kullanıcı"
                                            : name
                            );

                            String uni =
                                    doc.getString("universite");

                            String campus =
                                    doc.getString("kampus");

                            okul.setText(
                                    (uni == null ? "" : uni)
                                            + (
                                            campus == null
                                                    || campus.isEmpty()
                                                    ? ""
                                                    : "\n" + campus
                                    )
                            );

                            resim.kullaniciyiGoster(doc);

                            Object p =
                                    doc.get("ortalamaPuan");

                            Object n =
                                    doc.get("degerlendirmeSayisi");

                            double average =
                                    p instanceof Number
                                            ? ((Number) p).doubleValue()
                                            : 0;

                            long count =
                                    n instanceof Number
                                            ? ((Number) n).longValue()
                                            : 0;

                            puan.setText(
                                    count == 0
                                            ? "⭐ Henüz puan yok"
                                            : String.format(
                                            new Locale("tr", "TR"),
                                            "⭐ %.1f / 5",
                                            average
                                    )
                            );

                            sayi.setText(
                                    count + " değerlendirme"
                            );
                        });

        yorumDinleyici =
                db.collection("kullanicilar")
                        .document(kullaniciId)
                        .collection("yorumlar")
                        .orderBy(
                                "zaman",
                                Query.Direction.DESCENDING
                        )
                        .limit(50)
                        .addSnapshotListener((docs, e) -> {

                            if (e != null) {

                                durum(
                                        "Yorumlar okunamadı: "
                                                + e.getMessage()
                                );

                                return;
                            }

                            if (docs == null || docs.isEmpty()) {

                                durum(
                                        "Henüz yorum veya değerlendirme "
                                                + "bulunmuyor."
                                );

                                return;
                            }

                            yorumlar.removeAllViews();

                            for (DocumentSnapshot d :
                                    docs.getDocuments()) {

                                yorumKarti(d);
                            }
                        });
    }

    private void yorumKarti(
            DocumentSnapshot doc
    ) {

        LinearLayout k = new LinearLayout(this);

        k.setOrientation(
                LinearLayout.VERTICAL
        );

        k.setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(12)
        );

        GradientDrawable bg =
                new GradientDrawable();

        bg.setColor(0xFFF6F2FF);
        bg.setCornerRadius(dp(12));

        k.setBackground(bg);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);

        p.bottomMargin = dp(9);

        yorumlar.addView(k, p);

        Long number = doc.getLong("puan");

        int stars =
                number == null
                        ? 0
                        : Math.max(
                        0,
                        Math.min(
                                5,
                                number.intValue()
                        )
                );

        StringBuilder s = new StringBuilder();

        for (int i = 1; i <= 5; i++) {

            s.append(
                    i <= stars ? "★" : "☆"
            );
        }

        k.addView(
                yazi(
                        s + "  " + stars + "/5",
                        16,
                        MOR,
                        true
                )
        );

        String comment = doc.getString("yorum");

        TextView text = yazi(
                comment == null || comment.trim().isEmpty()
                        ? "Yazılı yorum eklenmedi."
                        : comment,
                14,
                KOYU,
                false
        );

        text.setPadding(
                0,
                dp(8),
                0,
                dp(6)
        );

        k.addView(text);

        Date date = doc.getDate("zaman");

        k.addView(
                yazi(
                        date == null
                                ? ""
                                : new SimpleDateFormat(
                                "dd.MM.yyyy",
                                new Locale("tr", "TR")
                        ).format(date),
                        12,
                        GRI,
                        false
                )
        );

        TextView author = yazi(
                "Değerlendiren kullanıcı",
                12,
                GRI,
                false
        );

        k.addView(author);

        String uid = doc.getString("verenUid");

        if (uid != null && !uid.isEmpty()) {

            db.collection("kullanicilar")
                    .document(uid)
                    .get()
                    .addOnSuccessListener(user -> {

                        String name =
                                user.getString("adSoyad");

                        if (name != null
                                && !name.trim().isEmpty()) {

                            author.setText(
                                    "Yorum yapan: " + name
                            );
                        }
                    });
        }
    }

    @Override
    protected void onStop() {

        if (profilDinleyici != null) {
            profilDinleyici.remove();
            profilDinleyici = null;
        }

        if (yorumDinleyici != null) {
            yorumDinleyici.remove();
            yorumDinleyici = null;
        }

        super.onStop();
    }
}