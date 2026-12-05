
package com.example.kampusbul;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class GirisActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etSifre;
    private CheckBox cbBeniHatirla;

    private FirebaseAuth firebaseAuth;
    private SharedPreferences preferences;

    // Mevcut kayıtlı tercihleri kaybetmemek için
    // eski anahtar isimlerini koruyoruz.
    private static final String PREF_NAME =
            "BozokEsyaBulPrefs";

    private static final String KEY_EMAIL =
            "kayitliEmail";

    private static final String KEY_REMEMBER =
            "beniHatirla";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_giris);

        firebaseAuth = FirebaseAuth.getInstance();

        preferences = getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        etEmail = findViewById(R.id.etEmail);
        etSifre = findViewById(R.id.etSifre);
        cbBeniHatirla = findViewById(R.id.cbBeniHatirla);

        Button btnGirisYap =
                findViewById(R.id.btnGirisYap);

        Button btnKayitOl =
                findViewById(R.id.btnKayitOl);

        beniHatirlaBilgisiniYukle();

        btnGirisYap.setOnClickListener(
                v -> girisYap()
        );

        btnKayitOl.setOnClickListener(v -> {

            Intent intent = new Intent(
                    GirisActivity.this,
                    KayitActivity.class
            );

            startActivity(intent);
        });

        sifremiUnuttumBaglantisiEkle(btnKayitOl);
    }

    private int dp(int deger) {
        return (int) (
                deger *
                        getResources().getDisplayMetrics().density
                        + 0.5f
        );
    }

    private void sifremiUnuttumBaglantisiEkle(
            Button btnKayitOl
    ) {

        TextView sifremiUnuttum = new TextView(this);

        sifremiUnuttum.setText("Şifremi Unuttum?");
        sifremiUnuttum.setTextColor(
                Color.parseColor("#2563EB")
        );

        sifremiUnuttum.setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                15
        );

        sifremiUnuttum.setGravity(Gravity.CENTER);
        sifremiUnuttum.setClickable(true);
        sifremiUnuttum.setFocusable(true);

        sifremiUnuttum.setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(12)
        );

        sifremiUnuttum.setContentDescription(
                "Şifremi Unuttum"
        );

        sifremiUnuttum.setOnClickListener(v -> {
            SifremiUnuttumDialog.goster(
                    GirisActivity.this
            );
        });

        ViewGroup parent =
                (ViewGroup) btnKayitOl.getParent();

        if (parent instanceof LinearLayout) {

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.topMargin = dp(8);
            params.bottomMargin = dp(8);

            int konum =
                    parent.indexOfChild(btnKayitOl);

            parent.addView(
                    sifremiUnuttum,
                    konum,
                    params
            );

        } else {

            // Giriş ekranı farklı bir yerleşim kullanıyorsa
            // XML'de bağlantı için ayrı alan tanımlanmalı.
            Toast.makeText(
                    this,
                    "Şifre sıfırlama bağlantısı için " +
                            "giriş ekranı yerleşimi düzenlenmeli.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void beniHatirlaBilgisiniYukle() {

        boolean beniHatirla =
                preferences.getBoolean(
                        KEY_REMEMBER,
                        false
                );

        if (beniHatirla) {

            String kayitliEmail =
                    preferences.getString(
                            KEY_EMAIL,
                            ""
                    );

            etEmail.setText(kayitliEmail);
            cbBeniHatirla.setChecked(true);
        }
    }

    private void girisYap() {

        String email =
                etEmail.getText()
                        .toString()
                        .trim();

        String sifre =
                etSifre.getText()
                        .toString();

        if (email.isEmpty()) {

            etEmail.setError(
                    "E-posta adresinizi giriniz."
            );

            etEmail.requestFocus();
            return;
        }

        if (sifre.isEmpty()) {

            etSifre.setError(
                    "Şifrenizi giriniz."
            );

            etSifre.requestFocus();
            return;
        }

        firebaseAuth
                .signInWithEmailAndPassword(email, sifre)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        beniHatirlaKaydet(email);

                        Toast.makeText(
                                GirisActivity.this,
                                "Giriş başarılı!",
                                Toast.LENGTH_SHORT
                        ).show();

                        Intent intent = new Intent(
                                GirisActivity.this,
                                MainActivity.class
                        );

                        startActivity(intent);
                        finish();

                    } else {

                        String hata =
                                "E-posta veya şifre hatalı.";

                        if (task.getException() != null) {
                            hata = task.getException()
                                    .getMessage();
                        }

                        Toast.makeText(
                                GirisActivity.this,
                                "Giriş başarısız: " + hata,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void beniHatirlaKaydet(String email) {

        SharedPreferences.Editor editor =
                preferences.edit();

        if (cbBeniHatirla.isChecked()) {

            editor.putBoolean(
                    KEY_REMEMBER,
                    true
            );

            editor.putString(
                    KEY_EMAIL,
                    email
            );

        } else {

            editor.putBoolean(
                    KEY_REMEMBER,
                    false
            );

            editor.remove(KEY_EMAIL);
        }

        editor.apply();
    }
}
