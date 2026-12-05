package com.example.kampusbul;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

public class KampusAvatarView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int avatarId = 0;
    private String basHarfler = "KB";

    public KampusAvatarView(Context context) {
        super(context);
    }

    public KampusAvatarView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setAvatarId(int id) {
        avatarId = Math.max(0, Math.min(5, id));
        invalidate();
    }

    public void setBasHarfler(String yazi) {
        if (yazi == null || yazi.trim().isEmpty()) {
            basHarfler = "KB";
        } else {
            basHarfler = yazi.trim()
                    .toUpperCase(new Locale("tr", "TR"));
        }
        invalidate();
    }

    private void renk(int color) {
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeWidth(1f);
    }

    private void daire(
            Canvas c,
            float x,
            float y,
            float r,
            int color
    ) {
        renk(color);
        c.drawCircle(x, y, r, paint);
    }

    private void oval(
            Canvas c,
            float l,
            float t,
            float r,
            float b,
            int color
    ) {
        renk(color);
        c.drawOval(new RectF(l, t, r, b), paint);
    }

    private void yuvarlak(
            Canvas c,
            float l,
            float t,
            float r,
            float b,
            float radius,
            int color
    ) {
        renk(color);
        c.drawRoundRect(
                new RectF(l, t, r, b),
                radius,
                radius,
                paint
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float side = Math.min(
                getWidth(),
                getHeight()
        );

        if (side <= 0) {
            return;
        }

        canvas.save();

        canvas.translate(
                (getWidth() - side) / 2f,
                (getHeight() - side) / 2f
        );

        canvas.scale(
                side / 100f,
                side / 100f
        );

        int[] backgrounds = {
                0xFF7358D9,
                0xFFD3E8FF,
                0xFFFFDFEC,
                0xFFFFE3BD,
                0xFFD9F5E3,
                0xFFD9DAFF
        };

        daire(
                canvas,
                50,
                50,
                49,
                backgrounds[avatarId]
        );

        if (avatarId == 0) {

            renk(Color.WHITE);

            paint.setTextAlign(
                    Paint.Align.CENTER
            );

            paint.setTypeface(
                    android.graphics.Typeface.create(
                            android.graphics.Typeface.DEFAULT,
                            android.graphics.Typeface.BOLD
                    )
            );

            paint.setTextSize(
                    basHarfler.length() > 2
                            ? 29
                            : 36
            );

            canvas.drawText(
                    basHarfler,
                    50,
                    63,
                    paint
            );

            canvas.restore();
            return;
        }

        int skin;
        int hair;
        int shirt;

        switch (avatarId) {

            case 1:
                skin = 0xFFF7C7A3;
                hair = 0xFF292D42;
                shirt = 0xFF3A74D8;
                break;

            case 2:
                skin = 0xFFEDB88E;
                hair = 0xFF60427B;
                shirt = 0xFFE0759A;
                break;

            case 3:
                skin = 0xFF9C624B;
                hair = 0xFF36251F;
                shirt = 0xFFF0A440;
                break;

            case 4:
                skin = 0xFFF3D5B4;
                hair = 0xFF3F3232;
                shirt = 0xFF57AB8B;
                break;

            default:
                skin = 0xFFDCA47D;
                hair = 0xFF4C3137;
                shirt = 0xFF8C74DE;
                break;
        }

        // KIYAFET
        oval(
                canvas,
                16, 71, 84, 112,
                shirt
        );

        // BOYUN
        yuvarlak(
                canvas,
                44, 63, 56, 79,
                5,
                skin
        );

        // KULAKLAR
        daire(
                canvas,
                27, 53, 7,
                skin
        );

        daire(
                canvas,
                73, 53, 7,
                skin
        );

        // SACIN ARKA KISMI

        if (avatarId == 2) {

            oval(
                    canvas,
                    24, 17, 76, 86,
                    hair
            );

        } else if (avatarId == 3) {

            for (int i = 0; i < 7; i++) {

                double a =
                        Math.PI + i * Math.PI / 6.0;

                daire(
                        canvas,
                        (float) (
                                50 + 23 * Math.cos(a)
                        ),
                        (float) (
                                46 + 23 * Math.sin(a)
                        ),
                        10,
                        hair
                );
            }

        } else {

            oval(
                    canvas,
                    26, 19, 74, 68,
                    hair
            );
        }

        // YUZ
        oval(
                canvas,
                29, 27, 71, 77,
                skin
        );

        // BES AYRI SAC MODELI

        if (avatarId == 1) {

            oval(
                    canvas,
                    28, 22, 72, 43,
                    hair
            );

            oval(
                    canvas,
                    25, 30, 42, 47,
                    hair
            );

        } else if (avatarId == 2) {

            oval(
                    canvas,
                    29, 21, 72, 39,
                    hair
            );

            oval(
                    canvas,
                    24, 30, 37, 72,
                    hair
            );

            oval(
                    canvas,
                    63, 30, 77, 73,
                    hair
            );

        } else if (avatarId == 3) {

            daire(
                    canvas,
                    32, 31, 9,
                    hair
            );

            daire(
                    canvas,
                    44, 25, 10,
                    hair
            );

            daire(
                    canvas,
                    56, 25, 10,
                    hair
            );

            daire(
                    canvas,
                    68, 32, 9,
                    hair
            );

        } else if (avatarId == 4) {

            oval(
                    canvas,
                    29, 24, 71, 39,
                    hair
            );

            oval(
                    canvas,
                    28, 29, 40, 43,
                    hair
            );

        } else {

            // BESINCI AVATARDA SAPKA
            oval(
                    canvas,
                    27, 23, 72, 42,
                    hair
            );

            yuvarlak(
                    canvas,
                    25, 17, 73, 33,
                    8,
                    0xFF36A8B1
            );

            oval(
                    canvas,
                    42, 29, 86, 38,
                    0xFF268C98
            );
        }

        // GOZLER
        daire(
                canvas,
                42, 52, 2.1f,
                0xFF292337
        );

        daire(
                canvas,
                58, 52, 2.1f,
                0xFF292337
        );

        // YANAKLAR
        daire(
                canvas,
                36, 61, 3.5f,
                0x55D56A7D
        );

        daire(
                canvas,
                64, 61, 3.5f,
                0x55D56A7D
        );

        // GULUMSEME
        renk(0xFF9C494F);

        paint.setStyle(
                Paint.Style.STROKE
        );

        paint.setStrokeWidth(1.8f);

        canvas.drawArc(
                new RectF(
                        43, 57, 57, 69
                ),
                20,
                140,
                false,
                paint
        );

        paint.setStyle(
                Paint.Style.FILL
        );

        if (avatarId == 4) {

            // GOZLUKLU AVATAR
            renk(0xFF3E485E);

            paint.setStyle(
                    Paint.Style.STROKE
            );

            paint.setStrokeWidth(2.3f);

            canvas.drawCircle(
                    42, 52, 8,
                    paint
            );

            canvas.drawCircle(
                    58, 52, 8,
                    paint
            );

            canvas.drawLine(
                    50, 51, 50, 51,
                    paint
            );

            paint.setStyle(
                    Paint.Style.FILL
            );
        }

        canvas.restore();
    }
}