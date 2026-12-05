package com.example.kampusbul;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Source;

import java.util.HashMap;
import java.util.Map;

public final class QrDegerlendirme {

    private QrDegerlendirme() {}

    private static final String UUID_RE =
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";

    private static String alan(DocumentSnapshot d, String k) {
        if (d == null || !d.exists()) return "";
        Object o = d.get(k);
        return o instanceof String ? (String) o : "";
    }

    private static boolean oturum(Activity a, String uid) {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();

        return !a.isFinishing()
                && !a.isDestroyed()
                && u != null
                && uid.equals(u.getUid());
    }

    private static void bilgi(Activity a, String s) {
        if (!a.isFinishing() && !a.isDestroyed()) {
            Toast.makeText(a, s, Toast.LENGTH_LONG).show();
        }
    }

    private static String karsiTaraf(
            DocumentSnapshot t, String uid, String ilanId) {

        if (t == null || !t.exists()
                || !Boolean.TRUE.equals(t.get("kullanildi"))
                || !(t.get("teslimZamani") instanceof Timestamp)) {
            return "";
        }

        String k = alan(t, "kayipUid");
        String b = alan(t, "bulunanUid");

        if (k.isEmpty() || b.isEmpty() || k.equals(b)
                || (!ilanId.equals(alan(t, "kayipIlanId"))
                && !ilanId.equals(alan(t, "bulunanIlanId")))) {
            return "";
        }

        return uid.equals(k) ? b : uid.equals(b) ? k : "";
    }

    private static DocumentReference puanRef(
            FirebaseFirestore db, String id, String uid) {

        return db.collection("qrPuanlamalar")
                .document("qr_" + id)
                .collection("verenler")
                .document(uid);
    }

    public static void bagla(
            Activity a, Button b,
            DocumentSnapshot ilan, String beklenenUid) {

        Object token = new Object();

        b.setTag(token);
        b.setOnClickListener(null);
        b.setVisibility(View.GONE);

        FirebaseUser u =
                FirebaseAuth.getInstance().getCurrentUser();

        String id = alan(ilan, "teslimId");

        if (u == null
                || !"teslim_edildi".equals(alan(ilan, "durum"))
                || !id.matches(UUID_RE)) {
            return;
        }

        String uid = u.getUid();
        String beklenen =
                beklenenUid == null ? "" : beklenenUid;

        if (beklenen.isEmpty()
                && !uid.equals(alan(ilan, "kullaniciId"))) {
            return;
        }

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        b.setVisibility(View.VISIBLE);
        b.setEnabled(false);
        b.setText("Değerlendirme kontrol ediliyor...");

        db.collection("teslimler")
                .document(id)
                .get(Source.SERVER)
                .addOnSuccessListener(t -> {

                    if (!oturum(a, uid) || b.getTag() != token) {
                        return;
                    }

                    String diger =
                            karsiTaraf(t, uid, ilan.getId());

                    if (diger.isEmpty()
                            || (!beklenen.isEmpty()
                            && !beklenen.equals(diger))) {

                        b.setVisibility(View.GONE);
                        return;
                    }

                    puanRef(db, id, uid)
                            .get(Source.SERVER)
                            .addOnSuccessListener(p -> {

                                if (!oturum(a, uid)
                                        || b.getTag() != token) {
                                    return;
                                }

                                if (p.exists()) {

                                    b.setText(
                                            Boolean.TRUE.equals(
                                                    p.get("atlandi"))
                                                    ? "Değerlendirme atlandı"
                                                    : "✓ Değerlendirmen kaydedildi"
                                    );

                                    b.setEnabled(false);

                                } else {

                                    b.setText(
                                            "⭐ Teslimatı Değerlendir");

                                    b.setEnabled(true);

                                    b.setOnClickListener(v ->
                                            pencere(
                                                    a, b, ilan,
                                                    beklenen, id,
                                                    uid, diger));
                                }
                            })
                            .addOnFailureListener(e ->
                                    tekrar(a, b, ilan,
                                            beklenen, uid, token));
                })
                .addOnFailureListener(e ->
                        tekrar(a, b, ilan,
                                beklenen, uid, token));
    }

    private static void tekrar(
            Activity a, Button b,
            DocumentSnapshot ilan, String beklenen,
            String uid, Object token) {

        if (!oturum(a, uid) || b.getTag() != token) {
            return;
        }

        b.setText("Değerlendirmeyi yeniden kontrol et");
        b.setEnabled(true);

        b.setOnClickListener(v ->
                bagla(a, b, ilan, beklenen));
    }

    private static void pencere(
            Activity a, Button b,
            DocumentSnapshot ilan,
            String beklenen, String id,
            String uid, String diger) {

        if (!oturum(a, uid)) return;

        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);

        int pad = Math.round(
                20 * a.getResources()
                        .getDisplayMetrics().density);

        panel.setPadding(pad, pad / 2, pad, pad / 2);

        TextView info = new TextView(a);

        info.setText(
                "Karşı tarafı 1–5 yıldızla değerlendir. "
                        + "Yorum yazmak zorunlu değil.");

        panel.addView(info);

        RatingBar stars = new RatingBar(a);

        stars.setNumStars(5);
        stars.setStepSize(1f);
        stars.setRating(0f);

        panel.addView(stars,
                new LinearLayout.LayoutParams(-2, -2));

        EditText yorum = new EditText(a);

        yorum.setHint("Yorum (isteğe bağlı)");
        yorum.setMinLines(2);
        yorum.setMaxLines(5);

        yorum.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(500)
        });

        panel.addView(yorum);

        AlertDialog dialog =
                new AlertDialog.Builder(a)
                        .setTitle("Teslimatı Değerlendir")
                        .setView(panel)
                        .setPositiveButton("Kaydet", null)
                        .setNeutralButton("Atla", null)
                        .setNegativeButton("Vazgeç", null)
                        .create();

        dialog.setOnShowListener(v -> {

            Button save = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE);

            Button skip = dialog.getButton(
                    AlertDialog.BUTTON_NEUTRAL);

            Button cancel = dialog.getButton(
                    AlertDialog.BUTTON_NEGATIVE);

            save.setOnClickListener(x -> {

                int p = Math.round(stars.getRating());

                if (p < 1 || p > 5) {
                    bilgi(a, "Önce 1–5 yıldız seç.");
                    return;
                }

                kaydet(
                        a, b, ilan, beklenen,
                        id, uid, diger, p,
                        yorum.getText().toString().trim(),
                        false, dialog, save, skip, cancel);
            });

            skip.setOnClickListener(x ->
                    new AlertDialog.Builder(a)
                            .setTitle("Değerlendirmeyi atla?")
                            .setMessage(
                                    "Bu QR teslimi için daha sonra "
                                            + "tekrar değerlendirme yapamazsın.")
                            .setNegativeButton("Vazgeç", null)
                            .setPositiveButton("Atla", (d, w) ->
                                    kaydet(
                                            a, b, ilan, beklenen,
                                            id, uid, diger,
                                            0, "", true,
                                            dialog, save, skip, cancel))
                            .show());
        });

        dialog.show();
    }

    private static FirebaseFirestoreException hata(String s) {
        return new FirebaseFirestoreException(
                s,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION);
    }

    private static void kaydet(
            Activity a, Button b,
            DocumentSnapshot ilan,
            String beklenen, String id,
            String uid, String diger,
            int p, String yorum, boolean atlandi,
            AlertDialog dialog,
            Button save, Button skip, Button cancel) {

        if (!oturum(a, uid)
                || !dialog.isShowing()
                || !save.isEnabled()) {
            return;
        }

        save.setEnabled(false);
        skip.setEnabled(false);
        cancel.setEnabled(false);

        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        String key = "qr_" + id;

        DocumentReference tRef =
                db.collection("teslimler").document(id);

        DocumentReference rRef = puanRef(db, id, uid);

        DocumentReference profil =
                db.collection("kullanicilar").document(diger);

        DocumentReference yRef =
                profil.collection("yorumlar")
                        .document(key + "_" + uid);

        db.runTransaction(tx -> {

            DocumentSnapshot t = tx.get(tRef);
            DocumentSnapshot eski = tx.get(rRef);

            DocumentSnapshot hedef =
                    atlandi ? null : tx.get(profil);

            if (!diger.equals(
                    karsiTaraf(t, uid, ilan.getId()))) {
                throw hata("Teslim doğrulanamadı.");
            }

            if (eski.exists()) {
                throw hata("Bu teslim zaten değerlendirildi.");
            }

            if (!atlandi
                    && (hedef == null || !hedef.exists())) {
                throw hata("Kullanıcı profili bulunamadı.");
            }

            Map<String, Object> rating = new HashMap<>();

            rating.put("teslimId", id);
            rating.put("verenUid", uid);
            rating.put("alanUid", diger);
            rating.put("atlandi", atlandi);
            rating.put("puan", p);
            rating.put("yorum", yorum);
            rating.put("zaman", FieldValue.serverTimestamp());

            tx.set(rRef, rating);

            if (!atlandi) {

                Object nObj =
                        hedef.get("degerlendirmeSayisi");

                Object ortObj =
                        hedef.get("ortalamaPuan");

                if (!(nObj instanceof Long)
                        || !(ortObj instanceof Number)
                        || ((Long) nObj) < 0) {

                    throw hata(
                            "Profil puan alanları geçersiz.");
                }

                long n = (Long) nObj;

                double ort =
                        ((Number) ortObj).doubleValue();

                Map<String, Object> oz = new HashMap<>();

                oz.put("ortalamaPuan",
                        (ort * n + p) / (n + 1));

                oz.put("degerlendirmeSayisi", n + 1);
                oz.put("sonPuanlamaSohbeti", key);

                tx.update(profil, oz);

                Map<String, Object> y = new HashMap<>();

                y.put("sohbetId", key);
                y.put("verenUid", uid);
                y.put("alanUid", diger);
                y.put("puan", p);
                y.put("yorum", yorum);
                y.put("zaman", FieldValue.serverTimestamp());

                tx.set(yRef, y);
            }

            return null;

        }).addOnSuccessListener(v -> {

            if (!oturum(a, uid)) return;

            dialog.dismiss();

            bilgi(a, atlandi
                    ? "Değerlendirme atlandı."
                    : "Puan ve yorum kaydedildi.");

            bagla(a, b, ilan, beklenen);

        }).addOnFailureListener(e -> {

            if (!oturum(a, uid)) return;

            save.setEnabled(true);
            skip.setEnabled(true);
            cancel.setEnabled(true);

            dialog.setCancelable(true);

            bilgi(a, "Değerlendirme kaydedilemedi: "
                    + e.getMessage());

            bagla(a, b, ilan, beklenen);
        });
    }
}