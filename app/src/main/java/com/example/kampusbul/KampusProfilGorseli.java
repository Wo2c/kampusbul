package com.example.kampusbul;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Locale;

public class KampusProfilGorseli extends FrameLayout {

    private final KampusAvatarView avatarView;
    private final ImageView yerelFotoView;
    private final boolean otomatikProfil;

    private ListenerRegistration dinleyici;
    private DocumentSnapshot sonProfil;

    public KampusProfilGorseli(Context context) {
        this(context, null);
    }

    public KampusProfilGorseli(
            Context context, AttributeSet attrs
    ) {
        super(context, attrs);

        otomatikProfil = attrs != null;

        setClipChildren(true);

        avatarView = new KampusAvatarView(context);
        addView(
                avatarView,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );

        yerelFotoView = new ImageView(context);
        yerelFotoView.setScaleType(
                ImageView.ScaleType.CENTER_CROP
        );

        GradientDrawable daire = new GradientDrawable();
        daire.setShape(GradientDrawable.OVAL);
        daire.setColor(0xFFE7E0F4);

        yerelFotoView.setBackground(daire);
        yerelFotoView.setClipToOutline(true);
        yerelFotoView.setVisibility(View.GONE);

        addView(
                yerelFotoView,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );
    }

    public void kullaniciyiGoster(DocumentSnapshot doc) {

        sonProfil = doc;

        if (doc == null || !doc.exists()) {
            avatarView.setAvatarId(0);
            avatarView.setBasHarfler("KB");
            yerelFotoView.setVisibility(View.GONE);
            return;
        }

        avatarView.setBasHarfler(
                basHarfler(doc.getString("adSoyad"))
        );

        Long avatarId = doc.getLong("avatarId");

        avatarView.setAvatarId(
                avatarId != null && avatarId >= 1 && avatarId <= 5
                        ? avatarId.intValue() : 0
        );

        yerelFotografiGuncelle();
    }

    private String basHarfler(String ad) {

        if (ad == null || ad.trim().isEmpty()) {
            return "KB";
        }

        String[] adlar = ad.trim().split("\\s+");

        String ilk = adlar[0].substring(0, 1);
        String son = adlar.length > 1
                ? adlar[adlar.length - 1].substring(0, 1)
                : "";

        return (ilk + son).toUpperCase(
                new Locale("tr", "TR")
        );
    }

    private void yerelFotografiGuncelle() {

        yerelFotoView.setVisibility(View.GONE);
        yerelFotoView.setImageDrawable(null);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null
                || sonProfil == null
                || !sonProfil.exists()
                || !user.getUid().equals(sonProfil.getId())) {
            return;
        }

        SharedPreferences pref =
                getContext().getSharedPreferences(
                        "KampusBulProfilFotograflari",
                        Context.MODE_PRIVATE
                );

        String saved = pref.getString(
                "foto_" + user.getUid(), ""
        );

        if (saved == null || saved.isEmpty()) return;

        try {
            yerelFotoView.setImageURI(Uri.parse(saved));

            if (yerelFotoView.getDrawable() != null) {
                yerelFotoView.setVisibility(View.VISIBLE);
            }
        } catch (Exception ignored) {
            yerelFotoView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);

        if (hasFocus) {
            yerelFotografiGuncelle();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();

        if (!otomatikProfil || dinleyici != null) return;

        post(() -> {
            View btn = getRootView().findViewById(
                    R.id.btnFotografSec
            );

            if (btn instanceof Button) {
                ((Button) btn).setText(
                        "📷 Fotoğraf Yükle veya Avatar Seç"
                );
            }
        });

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) return;

        dinleyici = FirebaseFirestore.getInstance()
                .collection("kullanicilar")
                .document(user.getUid())
                .addSnapshotListener((doc, error) -> {
                    if (error == null && doc != null) {
                        kullaniciyiGoster(doc);
                    }
                });
    }

    @Override
    protected void onDetachedFromWindow() {

        if (dinleyici != null) {
            dinleyici.remove();
            dinleyici = null;
        }

        super.onDetachedFromWindow();
    }
}