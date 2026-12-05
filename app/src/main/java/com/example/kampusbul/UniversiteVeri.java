
package com.example.kampusbul;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class UniversiteVeri {

    private static final String TAG = "KAMPUSBUL_UNIVERSITE";

    public static class Universite {

        public final String id;
        public final String ad;
        public final String il;
        public final String ilKodu;

        // Yeni alanlar
        public final String tur;
        public final String yokKodu;

        // Eski kodlarla uyumluluk icin
        // 4 parametreli constructor korunuyor.
        public Universite(
                String id,
                String ad,
                String il,
                String ilKodu
        ) {
            this(id, ad, il, ilKodu, "", "");
        }

        // Yeni JSON yapisi
        public Universite(
                String id,
                String ad,
                String il,
                String ilKodu,
                String tur,
                String yokKodu
        ) {
            this.id = id;
            this.ad = ad;
            this.il = il;
            this.ilKodu = ilKodu;
            this.tur = tur;
            this.yokKodu = yokKodu;
        }
    }

    // ASSETS KLASORUNDEN UNIVERSITELERI OKU
    public static List<Universite> listeyiOku(
            Context context
    ) {

        List<Universite> sonuc = new ArrayList<>();

        try (
                InputStream input =
                        context.getAssets().open("universiteler.json");

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            byte[] buffer = new byte[4096];
            int okunan;

            while ((okunan = input.read(buffer)) != -1) {
                output.write(buffer, 0, okunan);
            }

            String jsonMetni = new String(
                    output.toByteArray(),
                    StandardCharsets.UTF_8
            );

            // UTF-8 BOM varsa temizle
            if (!jsonMetni.isEmpty()
                    && jsonMetni.charAt(0) == '\uFEFF') {
                jsonMetni = jsonMetni.substring(1);
            }

            JSONObject kok = new JSONObject(jsonMetni);

            JSONArray liste =
                    kok.getJSONArray("universiteler");

            Log.d(
                    TAG,
                    "JSON kayit sayisi: " + liste.length()
            );

            for (int i = 0; i < liste.length(); i++) {

                JSONObject veri = liste.getJSONObject(i);

                String id = veri.optString("id", "").trim();
                String ad = veri.optString("ad", "").trim();
                String il = veri.optString("il", "").trim();

                String ilKodu =
                        veri.optString("ilKodu", "").trim();

                String tur =
                        veri.optString("tur", "").trim();

                String yokKodu =
                        veri.optString("yokKodu", "").trim();

                // Eksik temel bilgileri atla
                if (id.isEmpty()
                        || ad.isEmpty()
                        || il.isEmpty()) {

                    Log.w(
                            TAG,
                            "Eksik universite verisi. Sira: " + i
                    );

                    continue;
                }

                Universite universite = new Universite(
                        id,
                        ad,
                        il,
                        ilKodu,
                        tur,
                        yokKodu
                );

                sonuc.add(universite);
            }

            Log.d(
                    TAG,
                    "Basariyla yuklenen universite: "
                            + sonuc.size()
            );

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Universite listesi okunamadi",
                    e
            );
        }

        return sonuc;
    }

    // YOK KODUYLA UNIVERSITE BUL
    public static Universite yokKoduylaBul(
            List<Universite> universiteler,
            String yokKodu
    ) {

        if (universiteler == null
                || yokKodu == null
                || yokKodu.trim().isEmpty()) {
            return null;
        }

        for (Universite uni : universiteler) {

            if (uni.yokKodu.equals(yokKodu)) {
                return uni;
            }
        }

        return null;
    }

    // UNIVERSITE ID ILE BUL
    public static Universite idIleBul(
            List<Universite> universiteler,
            String universiteId
    ) {

        if (universiteler == null
                || universiteId == null
                || universiteId.trim().isEmpty()) {
            return null;
        }

        for (Universite uni : universiteler) {

            if (uni.id.equals(universiteId)) {
                return uni;
            }
        }

        return null;
    }

    // SECILEN UNIVERSITENIN KAMPUSLERINI GETIR
    public static List<KampusVeri.Kampus> kampusleriniGetir(
            List<KampusVeri.Kampus> tumKampusler,
            Universite universite
    ) {

        if (universite == null
                || tumKampusler == null
                || universite.yokKodu.isEmpty()) {

            return new ArrayList<>();
        }

        return KampusVeri.universiteKampusleri(
                tumKampusler,
                universite.yokKodu
        );
    }
}
