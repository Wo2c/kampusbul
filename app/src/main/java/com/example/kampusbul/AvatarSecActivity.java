package com.example.kampusbul;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AvatarSecActivity extends AppCompatActivity {

    private static final int FOTO_SEC_KODU = 2401;
    private static final int MOR = 0xFF6F45E9;

    private FirebaseUser kullanici;
    private FirebaseFirestore db;
    private SharedPreferences tercihler;

    private LinearLayout[] kartlar = new LinearLayout[6];
    private KampusAvatarView avatarOnizleme;
    private ImageView fotoOnizleme;
    private TextView durumYazisi;
    private Button btnKaydet;

    private int secilenAvatar = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        kullanici = FirebaseAuth.getInstance().getCurrentUser();

        if (kullanici == null) {
            Toast.makeText(this, "Oturum bulunamadı.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        tercihler = getSharedPreferences(
                "KampusBulProfilFotograflari",
                Context.MODE_PRIVATE
        );

        ekranOlustur();
        kayitliBilgileriYukle();
    }

    private int dp(int n) {
        return (int) (
                n * getResources().getDisplayMetrics().density + 0.5f
        );
    }

    private GradientDrawable arkaPlan(
            int renk, int kenar, int kalinlik
    ) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(renk);
        d.setCornerRadius(dp(18));
        d.setStroke(dp(kalinlik), kenar);
        return d;
    }

    private TextView yazi(String metin, int boyut, int renk) {
        TextView t = new TextView(this);
        t.setText(metin);
        t.setTextSize(boyut);
        t.setTextColor(renk);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void ekranOlustur() {

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF8F7FC);
        scroll.setFillViewport(true);

        LinearLayout ana = new LinearLayout(this);
        ana.setOrientation(LinearLayout.VERTICAL);
        ana.setPadding(dp(18), dp(24), dp(18), dp(24));
        scroll.addView(ana);
        setContentView(scroll);

        TextView baslik = yazi(
                "Profil Görseli Seç", 25, 0xFF1F2350
        );
        baslik.setTypeface(null, 1);
        ana.addView(baslik);

        durumYazisi = yazi(
                "Avatar seçebilir veya galeriden fotoğraf ekleyebilirsin.",
                13, 0xFF6E7191
        );
        durumYazisi.setPadding(0, dp(12), 0, dp(15));
        ana.addView(durumYazisi);

        // ORTAK ONIZLEME ALANI

        LinearLayout onizlemeKutusu = new LinearLayout(this);
        onizlemeKutusu.setGravity(Gravity.CENTER);
        onizlemeKutusu.setOrientation(LinearLayout.VERTICAL);
        ana.addView(onizlemeKutusu);

        LinearLayout gorunumKutusu = new LinearLayout(this);
        gorunumKutusu.setGravity(Gravity.CENTER);
        gorunumKutusu.setOrientation(LinearLayout.VERTICAL);

        onizlemeKutusu.addView(
                gorunumKutusu,
                new LinearLayout.LayoutParams(-1, dp(150))
        );

        avatarOnizleme = new KampusAvatarView(this);
        gorunumKutusu.addView(
                avatarOnizleme,
                new LinearLayout.LayoutParams(dp(126), dp(126))
        );

        fotoOnizleme = new ImageView(this);
        fotoOnizleme.setScaleType(ImageView.ScaleType.CENTER_CROP);
        fotoOnizleme.setVisibility(View.GONE);

        GradientDrawable yuvarlak = new GradientDrawable();
        yuvarlak.setShape(GradientDrawable.OVAL);
        yuvarlak.setColor(0xFFE3DDF5);

        fotoOnizleme.setBackground(yuvarlak);
        fotoOnizleme.setClipToOutline(true);

        gorunumKutusu.addView(
                fotoOnizleme,
                new LinearLayout.LayoutParams(dp(126), dp(126))
        );

        // GALERIDEN FOTOĞRAF SEÇME

        Button btnFoto = new Button(this);
        btnFoto.setAllCaps(false);
        btnFoto.setText("📷 Galeriden Fotoğraf Seç");
        btnFoto.setTextColor(Color.WHITE);
        btnFoto.setBackgroundTintList(ColorStateList.valueOf(MOR));

        LinearLayout.LayoutParams fp =
                new LinearLayout.LayoutParams(-1, dp(52));
        fp.topMargin = dp(10);

        ana.addView(btnFoto, fp);

        btnFoto.setOnClickListener(v -> fotografSec());

        TextView fotoBilgi = yazi(
                "Fotoğraf şimdilik yalnızca bu telefonda görünür. "
                        + "Diğer kullanıcılara seçtiğin avatar gösterilir. "
                        + "Bulut yükleme daha sonra etkinleştirilecektir.",
                12, 0xFF8B6F9E
        );

        fotoBilgi.setPadding(
                dp(8), dp(12), dp(8), dp(22)
        );
        ana.addView(fotoBilgi);

        TextView avatarBaslik = yazi(
                "Veya hazır bir avatar seç", 18, 0xFF1F2350
        );
        avatarBaslik.setTypeface(null, 1);
        ana.addView(avatarBaslik);

        String[] adlar = {
                "", "Mavi", "Lila", "Kıvırcık",
                "Gözlüklü", "Şapkalı"
        };

        LinearLayout satir = null;

        for (int id = 1; id <= 5; id++) {

            if (id == 1 || id == 4) {
                satir = new LinearLayout(this);
                satir.setGravity(Gravity.CENTER);
                satir.setOrientation(LinearLayout.HORIZONTAL);

                LinearLayout.LayoutParams sp =
                        new LinearLayout.LayoutParams(-1, -2);
                sp.topMargin = dp(12);
                ana.addView(satir, sp);
            }

            final int avatarId = id;

            LinearLayout kart = new LinearLayout(this);
            kart.setGravity(Gravity.CENTER);
            kart.setOrientation(LinearLayout.VERTICAL);
            kart.setPadding(
                    dp(5), dp(10), dp(5), dp(10)
            );
            kart.setBackground(
                    arkaPlan(Color.WHITE, 0xFFDED8EE, 1)
            );

            LinearLayout.LayoutParams kp =
                    new LinearLayout.LayoutParams(
                            0, dp(139), 1
                    );
            kp.setMargins(dp(3), 0, dp(3), 0);
            satir.addView(kart, kp);

            kartlar[id] = kart;

            KampusAvatarView resim =
                    new KampusAvatarView(this);
            resim.setAvatarId(id);

            kart.addView(
                    resim,
                    new LinearLayout.LayoutParams(
                            dp(87), dp(87)
                    )
            );

            TextView ad = yazi(
                    adlar[id], 12, 0xFF1F2350
            );
            ad.setPadding(0, dp(7), 0, 0);
            kart.addView(ad);

            kart.setOnClickListener(v -> avatarSec(avatarId));
        }

        btnKaydet = new Button(this);
        btnKaydet.setAllCaps(false);
        btnKaydet.setText("Avatarı Kaydet");
        btnKaydet.setTextColor(Color.WHITE);
        btnKaydet.setBackgroundTintList(
                ColorStateList.valueOf(MOR)
        );
        btnKaydet.setEnabled(false);

        LinearLayout.LayoutParams kp =
                new LinearLayout.LayoutParams(-1, dp(52));
        kp.topMargin = dp(22);

        ana.addView(btnKaydet, kp);
        btnKaydet.setOnClickListener(v -> avatariKaydet());

        Button geri = new Button(this);
        geri.setText("Geri Dön");
        geri.setAllCaps(false);
        geri.setBackgroundTintList(
                ColorStateList.valueOf(0xFFEFE8FF)
        );
        geri.setTextColor(MOR);

        LinearLayout.LayoutParams gp =
                new LinearLayout.LayoutParams(-1, dp(46));
        gp.topMargin = dp(8);

        ana.addView(geri, gp);
        geri.setOnClickListener(v -> finish());
    }

    private void avatarSec(int id) {

        secilenAvatar = id;

        avatarOnizleme.setAvatarId(id);
        avatarOnizleme.setVisibility(View.VISIBLE);
        fotoOnizleme.setVisibility(View.GONE);

        btnKaydet.setEnabled(true);

        durumYazisi.setText(
                "Avatar " + id + " seçildi. Kaydederek tamamla."
        );

        for (int i = 1; i <= 5; i++) {
            kartlar[i].setBackground(
                    i == id
                            ? arkaPlan(0xFFF1EAFF, MOR, 3)
                            : arkaPlan(Color.WHITE, 0xFFDED8EE, 1)
            );
        }
    }

    private void kayitliBilgileriYukle() {

        db.collection("kullanicilar")
                .document(kullanici.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    Long id = doc.getLong("avatarId");
                    if (id != null && id >= 1 && id <= 5) {
                        avatarSec(id.intValue());
                    }

                    String uri = tercihler.getString(
                            "foto_" + kullanici.getUid(), ""
                    );

                    if (uri != null && !uri.isEmpty()) {
                        fotografOnizle(Uri.parse(uri));
                        durumYazisi.setText(
                                "Bu telefonda kayıtlı bir fotoğrafın var."
                        );
                    }
                });
    }

    private void fotografSec() {

        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT
        );

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        );

        try {
            startActivityForResult(
                    intent, FOTO_SEC_KODU
            );
        } catch (Exception e) {
            Toast.makeText(
                    this, "Galeri açılamadı.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != FOTO_SEC_KODU
                || resultCode != Activity.RESULT_OK
                || data == null
                || data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        try {
            getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (SecurityException e) {
            Toast.makeText(
                    this,
                    "Fotoğrafa kalıcı erişim izni alınamadı.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        tercihler.edit()
                .putString(
                        "foto_" + kullanici.getUid(),
                        uri.toString()
                )
                .apply();

        fotografOnizle(uri);

        durumYazisi.setText(
                "Fotoğraf bu cihaza kaydedildi; "
                        + "henüz internete yüklenmedi."
        );

        Toast.makeText(
                this, "Yerel fotoğraf seçildi.",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void fotografOnizle(Uri uri) {

        fotoOnizleme.setImageURI(null);
        fotoOnizleme.setImageURI(uri);

        if (fotoOnizleme.getDrawable() != null) {
            fotoOnizleme.setVisibility(View.VISIBLE);
            avatarOnizleme.setVisibility(View.GONE);
        }
    }

    private void avatariKaydet() {

        if (secilenAvatar < 1 || secilenAvatar > 5) {
            Toast.makeText(
                    this, "Bir avatar seç.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        btnKaydet.setEnabled(false);

        Map<String, Object> veri = new HashMap<>();
        veri.put("avatarId", secilenAvatar);
        veri.put("profilGorselTipi", "avatar");
        veri.put("profilFotoUrl", "");

        db.collection("kullanicilar")
                .document(kullanici.getUid())
                .update(veri)
                .addOnSuccessListener(unused -> {

                    // Avatar secildiyse telefondaki
                    // yerel fotoğraf tercihini kaldır.

                    tercihler.edit()
                            .remove(
                                    "foto_" + kullanici.getUid()
                            )
                            .apply();

                    Toast.makeText(
                            this, "Avatarın kaydedildi!",
                            Toast.LENGTH_SHORT
                    ).show();

                    setResult(RESULT_OK);
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnKaydet.setEnabled(true);
                    Toast.makeText(
                            this,
                            "Avatar kaydedilemedi: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}