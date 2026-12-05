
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

public class KampusVeri {

    public static class Kampus {

        public final String id;
        public final String universiteKodu;
        public final String ad;
        public final String il;
        public final String ilce;

        public Kampus(
                String id,
                String universiteKodu,
                String ad,
                String il,
                String ilce
        ) {
            this.id = id;
            this.universiteKodu = universiteKodu;
            this.ad = ad;
            this.il = il;
            this.ilce = ilce;
        }
    }

    public static List<Kampus> listeyiOku(Context context) {

        List<Kampus> sonuc = new ArrayList<>();

        try (
                InputStream input =
                        context.getAssets().open("kampusler.json");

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

            JSONObject kok = new JSONObject(jsonMetni);

            JSONArray liste = kok.getJSONArray("kampusler");

            for (int i = 0; i < liste.length(); i++) {

                JSONObject veri = liste.getJSONObject(i);

                Kampus kampus = new Kampus(
                        veri.getString("id"),
                        veri.getString("universiteKodu"),
                        veri.getString("ad"),
                        veri.optString("il", ""),
                        veri.optString("ilce", "")
                );

                sonuc.add(kampus);
            }

            Log.d(
                    "KAMPUSBUL_KAMPUS",
                    "Okunan kampus sayisi: " + sonuc.size()
            );

        } catch (Exception e) {

            Log.e(
                    "KAMPUSBUL_KAMPUS",
                    "Kampus listesi okunamadi",
                    e
            );
        }

        return sonuc;
    }

    public static List<Kampus> universiteKampusleri(
            List<Kampus> tumKampusler,
            String universiteKodu
    ) {

        List<Kampus> sonuc = new ArrayList<>();

        for (Kampus kampus : tumKampusler) {

            if (kampus.universiteKodu.equals(universiteKodu)) {
                sonuc.add(kampus);
            }
        }

        return sonuc;
    }
}
