package com.example.kampusbul;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

public class BildirimlerKarti extends LinearLayout {

    private static final String DURUM_PREF = "KampusBulBildirimTakibi";
    private static final String FOTO_PREF = "KampusBulProfilFotograflari";

    private SharedPreferences takip;
    private SharedPreferences fotograflar;
    private SharedPreferences.OnSharedPreferenceChangeListener fotografListener;
    private ListenerRegistration profilListener;
    private String uid = "";

    public BildirimlerKarti(Context context) {
        this(context, null);
    }

    public BildirimlerKarti(Context context, AttributeSet attrs) {
        super(context, attrs);

        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(15), dp(15), dp(15), dp(15));
        setMinimumHeight(dp(78));
        setClickable(true);
        setFocusable(true);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFEFE8FF);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), 0xFFD4C5F6);
        setBackground(bg);

        TextView simge = new TextView(context);
        simge.setText("🔔");
        simge.setTextSize(27);
        addView(simge, new LayoutParams(dp(43), -2));

        LinearLayout yaziAlani = new LinearLayout(context);
        yaziAlani.setOrientation(VERTICAL);
        addView(yaziAlani, new LayoutParams(0, -2, 1));

        TextView title = new TextView(context);
        title.setText("Bildirimlerim");
        title.setTextSize(17);
        title.setTextColor(0xFF1F2350);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        yaziAlani.addView(title);

        TextView alt = new TextView(context);
        alt.setText("Cezalar, itirazlar ve profil işlemleri");
        alt.setTextSize(12);
        alt.setTextColor(0xFF6E7191);
        alt.setPadding(0, dp(4), 0, 0);
        yaziAlani.addView(alt);

        TextView ok = new TextView(context);
        ok.setText("›");
        ok.setTextColor(0xFF6F45E9);
        ok.setTextSize(28);
        addView(ok);

        setOnClickListener(v ->
                context.startActivity(
                        new Intent(context, BildirimlerActivity.class)
                )
        );
    }

    private int dp(int x) {
        return (int) (
                getResources().getDisplayMetrics().density * x + 0.5f
        );
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            return;
        }

        uid = user.getUid();

        takip = getContext().getSharedPreferences(
                DURUM_PREF,
                Context.MODE_PRIVATE
        );

        fotograflar = getContext().getSharedPreferences(
                FOTO_PREF,
                Context.MODE_PRIVATE
        );

        fotografListener = (prefs, key) -> {
            if (("foto_" + uid).equals(key)) {
                fotografaBak();
            }
        };

        fotograflar.registerOnSharedPreferenceChangeListener(
                fotografListener
        );

        fotografaBak();

        profilListener = FirebaseFirestore.getInstance()
                .collection("kullanicilar")
                .document(uid)
                .addSnapshotListener((doc, error) -> {
                    if (error != null || doc == null || !doc.exists()) {
                        return;
                    }

                    profiliKarsilastir(doc);
                });
    }

    private void profiliKarsilastir(DocumentSnapshot doc) {
        String name = deger(doc, "adSoyad");

        String avatar = String.valueOf(doc.get("avatarId"))
                + "|"
                + deger(doc, "profilGorselTipi")
                + "|"
                + deger(doc, "profilFotoUrl");

        takipEt(
                "ad_" + uid,
                name,
                "profil_ad",
                "Kullanıcı adınız değiştirildi",
                "Kullanıcı adı değişikliğiniz kaydedildi."
        );

        takipEt(
                "avatar_" + uid,
                avatar,
                "profil_foto",
                "Profil fotoğrafınız değiştirildi",
                "Profil fotoğrafı veya avatar seçiminiz değiştirildi."
        );
    }

    private String deger(DocumentSnapshot doc, String key) {
        String s = doc.getString(key);
        return s == null ? "" : s;
    }

    private void fotografaBak() {
        if (uid.isEmpty() || fotograflar == null || takip == null) {
            return;
        }

        takipEt(
                "yerel_foto_" + uid,
                fotograflar.getString("foto_" + uid, ""),
                "profil_foto",
                "Profil fotoğrafınız değiştirildi",
                "Profil fotoğrafı veya avatar seçiminiz değiştirildi."
        );
    }

    private void takipEt(
            String anahtar,
            String yeni,
            String tur,
            String baslik,
            String mesaj
    ) {
        if (takip == null) {
            return;
        }

        String onceki = takip.getString(anahtar, null);

        if (onceki == null) {
            // İlk açılışta sahte profil değişikliği bildirimi üretme.
            takip.edit().putString(anahtar, yeni).apply();
            return;
        }

        if (onceki.equals(yeni)) {
            return;
        }

        Map<String, Object> bildirim = new HashMap<>();
        bildirim.put("tur", tur);
        bildirim.put("baslik", baslik);
        bildirim.put("mesaj", mesaj);
        bildirim.put("zaman", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance()
                .collection("bildirimler")
                .document(uid)
                .collection("kayitlar")
                .add(bildirim)
                .addOnSuccessListener(ref -> {
                    if (takip != null) {
                        takip.edit()
                                .putString(anahtar, yeni)
                                .apply();
                    }
                });
    }

    @Override
    protected void onDetachedFromWindow() {
        if (profilListener != null) {
            profilListener.remove();
            profilListener = null;
        }

        if (fotograflar != null && fotografListener != null) {
            fotograflar.unregisterOnSharedPreferenceChangeListener(
                    fotografListener
            );
            fotografListener = null;
        }

        super.onDetachedFromWindow();
    }
}