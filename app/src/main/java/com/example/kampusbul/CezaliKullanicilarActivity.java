package com.example.kampusbul;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CezaliKullanicilarActivity extends AppCompatActivity {

    private static final int MOR = 0xFF6F45E9;
    private static final int KOYU = 0xFF1F2350;
    private static final int GRI = 0xFF6E7191;
    private static final int KIRMIZI = 0xFFB42336;

    private FirebaseFirestore db;
    private String adminUid;
    private LinearLayout liste;
    private ListenerRegistration cezaListener;
    private boolean yetkili = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        adminUid = user.getUid();
        db = FirebaseFirestore.getInstance();
        ekranOlustur();

        db.collection("yoneticiler").document(adminUid).get()
                .addOnSuccessListener(doc -> {
                    if (!Boolean.TRUE.equals(doc.getBoolean("aktif"))) {
                        bilgi("Yönetici yetkin bulunmuyor.");
                        finish();
                        return;
                    }
                    yetkili = true;
                    dinle();
                })
                .addOnFailureListener(e -> {
                    bilgi("Yönetici yetkisi doğrulanamadı: " + e.getMessage());
                    finish();
                });
    }

    private void ekranOlustur() {
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(0xFFF8F7FC);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(17), dp(18), dp(17), dp(24));

        sc.addView(root);
        setContentView(sc);

        Button back = new Button(this);
        back.setText("‹ Yönetici Paneline Dön");
        back.setAllCaps(false);
        root.addView(back);
        back.setOnClickListener(v -> finish());

        TextView baslik = metin("⛔ Cezalı Kullanıcılar", 24, KOYU, true);
        baslik.setPadding(0, dp(15), 0, dp(8));
        root.addView(baslik);

        TextView note = metin(
                "Aktif 30, 60, 90 günlük ve kalıcı cezalar. "
                        + "Cezayı kaldırmadan önce gerekçe yazmalısın. "
                        + "Bekleyen itiraz varsa İtirazlar bölümünden karar ver.",
                13, GRI, false
        );
        root.addView(note);

        liste = new LinearLayout(this);
        liste.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(16);
        root.addView(liste, p);

        durum("Yönetici yetkisi doğrulanıyor...");
    }

    private int dp(int n) {
        return (int) (getResources().getDisplayMetrics().density * n + 0.5f);
    }

    private TextView metin(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return t;
    }

    private String alan(DocumentSnapshot d, String key) {
        if (d == null || !d.exists()) return "";
        String s = d.getString(key);
        return s == null ? "" : s;
    }

    private boolean aktif(DocumentSnapshot d) {
        if (d == null || !d.exists()) return false;
        if (Boolean.TRUE.equals(d.getBoolean("kaliciBan"))) return true;
        Date bitis = d.getDate("bitis");
        return bitis != null && bitis.after(new Date());
    }

    private String tarih(Date d) {
        return d == null ? "—" : new SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                new Locale("tr", "TR")
        ).format(d);
    }

    private void bilgi(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private void durum(String text) {
        liste.removeAllViews();
        TextView t = metin(text, 14, GRI, false);
        t.setPadding(dp(7), dp(12), dp(7), dp(12));
        liste.addView(t);
    }

    private LinearLayout kart() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(15), dp(15), dp(15), dp(15));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), 0xFFE7E1F2);
        c.setBackground(bg);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(11);
        liste.addView(c, p);
        return c;
    }

    private void dinle() {
        if (!yetkili) return;

        if (cezaListener != null) {
            cezaListener.remove();
        }

        durum("Aktif cezalar yükleniyor...");

        cezaListener = db.collection("cezalar")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        durum("Cezalar okunamadı: " + error.getMessage());
                        return;
                    }

                    liste.removeAllViews();
                    int sayi = 0;

                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            if (!aktif(doc)) continue;
                            cezaKarti(doc);
                            sayi++;
                        }
                    }

                    if (sayi == 0) {
                        durum("✅ Şu anda aktif cezalı kullanıcı yok.");
                    }
                });
    }

    private void cezaKarti(DocumentSnapshot ban) {
        String hedefUid = ban.getId();
        LinearLayout c = kart();

        TextView isim = metin(
                "Kullanıcı bilgisi yükleniyor...",
                17, KOYU, true
        );
        c.addView(isim);

        db.collection("kullanicilar").document(hedefUid).get()
                .addOnSuccessListener(profil -> {
                    String ad = alan(profil, "adSoyad");
                    isim.setText("👤 " + (ad.isEmpty() ? "Kullanıcı" : ad));
                })
                .addOnFailureListener(e -> isim.setText("👤 Kullanıcı"));

        Long gun = ban.getLong("cezaGun");
        boolean kalici = Boolean.TRUE.equals(ban.getBoolean("kaliciBan"));

        String tur = kalici
                ? "Kalıcı ban"
                : (gun == null ? "Süreli ceza" : gun + " gün");

        TextView detay = metin(
                "UID: " + hedefUid
                        + "\nCeza: " + tur
                        + "\nGerekçe: " + alan(ban, "sonGerekce")
                        + "\nKarar tarihi: " + tarih(ban.getDate("sonKararZamani"))
                        + "\nBitiş: " + (kalici ? "Süresiz" : tarih(ban.getDate("bitis"))),
                13, GRI, false
        );

        detay.setPadding(0, dp(9), 0, dp(10));
        c.addView(detay);

        Button kaldir = new Button(this);
        kaldir.setText("🔓 Cezayı Kaldır");
        kaldir.setAllCaps(false);
        kaldir.setTextColor(KIRMIZI);
        c.addView(kaldir);

        kaldir.setOnClickListener(v -> kaldirmaOnayi(hedefUid, kaldir));
    }

    private void kaldirmaOnayi(String uid, Button tus) {
        EditText gerekce = new EditText(this);
        gerekce.setHint("Cezayı neden kaldırıyorsun? (10–1000 karakter)");
        gerekce.setMinLines(3);
        gerekce.setMaxLines(6);

        gerekce.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
        );

        gerekce.setFilters(
                new InputFilter[]{new InputFilter.LengthFilter(1000)}
        );

        LinearLayout holder = new LinearLayout(this);
        holder.setPadding(dp(16), 0, dp(16), 0);
        holder.addView(gerekce);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Cezayı Kaldır")
                .setMessage(
                        "Cezayı kaldırırsan kullanıcının kısıtlaması sona erer. "
                                + "İşlem geri alınamaz."
                )
                .setView(holder)
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Cezayı Kaldır", null)
                .create();

        dialog.setOnShowListener(v ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(x -> {
                            String text = gerekce.getText().toString().trim();

                            if (text.length() < 10 || text.length() > 1000) {
                                gerekce.setError("10–1000 karakter yaz.");
                                return;
                            }

                            new AlertDialog.Builder(this)
                                    .setTitle("Son Onay")
                                    .setMessage(
                                            "Bu kullanıcının cezası kaldırılacak. "
                                                    + "Onaylıyor musun?"
                                    )
                                    .setNegativeButton("Geri", null)
                                    .setPositiveButton("Onayla", (d, w) -> {
                                        tus.setEnabled(false);
                                        dialog.getButton(
                                                AlertDialog.BUTTON_POSITIVE
                                        ).setEnabled(false);

                                        cezayiKaldir(uid, text, dialog, tus);
                                    })
                                    .show();
                        })
        );

        dialog.show();
    }

    private FirebaseFirestoreException hata(String s) {
        return new FirebaseFirestoreException(
                s,
                FirebaseFirestoreException.Code.ABORTED
        );
    }

    private void cezayiKaldir(
            String uid,
            String gerekce,
            AlertDialog dialog,
            Button tus
    ) {
        DocumentReference banRef = db.collection("cezalar").document(uid);

        db.runTransaction(tx -> {
            DocumentSnapshot ban = tx.get(banRef);

            if (!aktif(ban)) {
                throw hata("Ceza zaten bitmiş veya kaldırılmış.");
            }

            String sonSikayet = alan(ban, "sonSikayetId");

            if (sonSikayet.isEmpty()) {
                throw hata("Ceza kaydında şikâyet kimliği yok.");
            }

            DocumentReference itirazRef = db.collection("cezaItirazlari")
                    .document(sonSikayet + "_" + uid);

            DocumentSnapshot itiraz = tx.get(itirazRef);

            if ("beklemede".equals(alan(itiraz, "durum"))) {
                throw hata(
                        "Bekleyen itiraz var. Önce Yönetici Paneli → "
                                + "İtirazlar bölümünden karar ver."
                );
            }

            Map<String, Object> g = new HashMap<>();
            g.put("kaliciBan", false);
            g.put("cezaGun", 0);
            g.put(
                    "kaldirilanCezaGun",
                    ban.getLong("cezaGun") == null
                            ? 0
                            : ban.getLong("cezaGun")
            );
            g.put(
                    "kaldirilanKaliciBan",
                    Boolean.TRUE.equals(ban.getBoolean("kaliciBan"))
            );
            g.put("bitis", FieldValue.serverTimestamp());
            g.put("adminKaldirdi", true);
            g.put("kaldiranAdminUid", adminUid);
            g.put("kaldirmaGerekcesi", gerekce);
            g.put("kaldirmaZamani", FieldValue.serverTimestamp());

            tx.update(banRef, g);
            return null;

        }).addOnSuccessListener(v -> {
            dialog.dismiss();
            bilgi("✅ Ceza kaldırıldı. Kullanıcı bildirim ekranında sonucu görebilir.");

        }).addOnFailureListener(e -> {
            tus.setEnabled(true);

            if (dialog.isShowing()) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setEnabled(true);
            }

            bilgi("Ceza kaldırılamadı: " + e.getMessage());
        });
    }

    @Override
    protected void onDestroy() {
        if (cezaListener != null) {
            cezaListener.remove();
        }
        super.onDestroy();
    }
}