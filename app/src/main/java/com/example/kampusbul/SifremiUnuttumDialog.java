
package com.example.kampusbul;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

public class SifremiUnuttumDialog {

    public static void goster(Activity activity) {

        int bosluk = (int) (
                20 * activity.getResources()
                        .getDisplayMetrics().density
        );

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(
                bosluk, bosluk, bosluk, bosluk
        );

        TextView aciklama = new TextView(activity);
        aciklama.setText(
                "KampüsBul hesabına ait e-posta adresini gir. " +
                        "Şifreni yenilemek için sana bağlantı gönderelim."
        );
        aciklama.setTextSize(15);

        layout.addView(aciklama);

        EditText emailAlani = new EditText(activity);
        emailAlani.setHint("E-posta adresin");
        emailAlani.setSingleLine(true);
        emailAlani.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, -2
                );

        params.topMargin = bosluk;
        layout.addView(emailAlani, params);

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setTitle("Şifremi Unuttum")
                        .setView(layout)
                        .setPositiveButton(
                                "Bağlantı Gönder", null
                        )
                        .setNegativeButton(
                                "Vazgeç", null
                        )
                        .create();

        dialog.setOnShowListener(ignored -> {

            Button gonder = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            gonder.setAllCaps(false);

            gonder.setOnClickListener(v -> {

                String email = emailAlani.getText()
                        .toString()
                        .trim();

                if (!Patterns.EMAIL_ADDRESS
                        .matcher(email)
                        .matches()) {

                    emailAlani.setError(
                            "Geçerli bir e-posta adresi gir."
                    );

                    emailAlani.requestFocus();
                    return;
                }

                gonder.setEnabled(false);
                gonder.setText("Gönderiliyor...");

                FirebaseAuth.getInstance()
                        .sendPasswordResetEmail(email)
                        .addOnCompleteListener(
                                activity,
                                task -> {

                                    if (!dialog.isShowing()) {
                                        return;
                                    }

                                    gonder.setEnabled(true);
                                    gonder.setText("Bağlantı Gönder");

                                    if (task.isSuccessful()) {

                                        Toast.makeText(
                                                activity,
                                                "Bu adrese bağlı bir hesap varsa " +
                                                        "şifre sıfırlama bağlantısı " +
                                                        "gönderilir. Gelen kutunu ve " +
                                                        "spam klasörünü kontrol et.",
                                                Toast.LENGTH_LONG
                                        ).show();

                                        dialog.dismiss();

                                    } else {

                                        Toast.makeText(
                                                activity,
                                                "İstek tamamlanamadı. " +
                                                        "Bağlantını kontrol ederek " +
                                                        "tekrar dene.",
                                                Toast.LENGTH_LONG
                                        ).show();
                                    }
                                }
                        );
            });
        });

        dialog.show();
    }
}
