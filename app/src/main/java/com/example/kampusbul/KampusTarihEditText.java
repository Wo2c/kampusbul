package com.example.kampusbul;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.InputType;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatEditText;

import java.util.Calendar;
import java.util.Locale;

public class KampusTarihEditText extends AppCompatEditText {

    public KampusTarihEditText(Context context) {
        super(context);
        hazirla();
    }

    public KampusTarihEditText(
            Context context,
            AttributeSet attrs) {
        super(context, attrs);
        hazirla();
    }

    public KampusTarihEditText(
            Context context,
            AttributeSet attrs,
            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        hazirla();
    }

    private void hazirla() {
        // Telefon klavyesini acmak yerine takvim ac.
        setInputType(InputType.TYPE_NULL);
        setFocusable(false);
        setClickable(true);
        setLongClickable(false);
        setCursorVisible(false);
        setShowSoftInputOnFocus(false);

        // Sagda takvim simgesi.
        setCompoundDrawablesWithIntrinsicBounds(
                0,
                0,
                android.R.drawable.ic_menu_my_calendar,
                0
        );

        setCompoundDrawablePadding(dp(8));

        setOnClickListener(v -> takvimiAc());
    }

    private int dp(int value) {
        return (int) (
                value
                        * getResources().getDisplayMetrics().density
                        + 0.5f
        );
    }

    private void takvimiAc() {
        Calendar secilen = Calendar.getInstance();

        String onceki = getText() == null
                ? ""
                : getText().toString().trim();

        // Daha once tarih secilmisse takvim o gunde acilsin.
        try {
            String[] parts = onceki.split("[./-]");

            if (parts.length == 3) {
                int gun = Integer.parseInt(parts[0]);
                int ay = Integer.parseInt(parts[1]) - 1;
                int yil = Integer.parseInt(parts[2]);

                secilen.setLenient(false);
                secilen.set(yil, ay, gun);
                secilen.getTime();
            }

        } catch (Exception ignored) {
            secilen = Calendar.getInstance();
        }

        DatePickerDialog dialog = new DatePickerDialog(
                getContext(),
                (view, yil, ay, gun) -> setText(
                        String.format(
                                Locale.forLanguageTag("tr-TR"),
                                "%02d.%02d.%04d",
                                gun,
                                ay + 1,
                                yil
                        )
                ),
                secilen.get(Calendar.YEAR),
                secilen.get(Calendar.MONTH),
                secilen.get(Calendar.DAY_OF_MONTH)
        );

        // Gelecekteki tarihler secilmesin.
        dialog.getDatePicker().setMaxDate(
                System.currentTimeMillis()
        );

        dialog.setTitle("Tarih Seç");
        dialog.show();
    }
}