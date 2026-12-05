package com.example.kampusbul;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SorunBildirKart extends LinearLayout {

    public SorunBildirKart(Context context) {
        this(context, null);
    }

    public SorunBildirKart(Context context, AttributeSet attrs) {
        super(context, attrs);

        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(15), dp(15), dp(15), dp(15));
        setMinimumHeight(dp(78));

        setClickable(true);
        setFocusable(true);

        setContentDescription(
                "Sorun bildir ve destek taleplerini gör"
        );

        GradientDrawable arkaPlan =
                new GradientDrawable();

        arkaPlan.setColor(0xFFFFF2F2);
        arkaPlan.setCornerRadius(dp(14));
        arkaPlan.setStroke(dp(1), 0xFFF4CED2);

        setBackground(arkaPlan);

        TextView simge = new TextView(context);
        simge.setText("⚠");
        simge.setGravity(Gravity.CENTER);
        simge.setTextSize(26);

        addView(
                simge,
                new LayoutParams(dp(40), -2)
        );

        LinearLayout yazilar = new LinearLayout(context);
        yazilar.setOrientation(VERTICAL);

        LayoutParams yaziParams =
                new LayoutParams(0, -2, 1);

        yaziParams.leftMargin = dp(10);

        addView(yazilar, yaziParams);

        TextView baslik = new TextView(context);

        baslik.setText("Sorun Bildir");
        baslik.setTextSize(17);
        baslik.setTextColor(0xFF1F2350);

        baslik.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        yazilar.addView(baslik);

        TextView aciklama = new TextView(context);

        aciklama.setText(
                "Talebini yöneticilere gönder, yanıtı takip et"
        );

        aciklama.setTextSize(12);
        aciklama.setTextColor(0xFF6E7191);
        aciklama.setPadding(0, dp(4), 0, 0);

        yazilar.addView(aciklama);

        TextView ok = new TextView(context);

        ok.setText("›");
        ok.setTextSize(28);
        ok.setTextColor(0xFFB42336);

        addView(ok);

        setOnClickListener(v -> {

            Intent intent = new Intent(
                    context,
                    SorunBildirActivity.class
            );

            context.startActivity(intent);
        });
    }

    private int dp(int deger) {
        return (int) (
                deger *
                        getResources().getDisplayMetrics().density
                        + 0.5f
        );
    }
}