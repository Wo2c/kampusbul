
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

public class FakulteVeri {

    public static class Fakulte {

        public final String id;
        public final String universiteKodu;
        public final String kampusId;
        public final String ad;
        public final String tur;

        public Fakulte(
                String id,
                String universiteKodu,
                String kampusId,
                String ad,
                String tur
        ) {
            this.id = id;
            this.universiteKodu = universiteKodu;
            this.kampusId = kampusId;
            this.ad = ad;
            this.tur = tur;
        }
    }

    public static List<Fakulte> listeyiOku(Context context) {

        List<Fakulte> sonuc = new ArrayList<>();

        try (
                InputStream input =
                        context.getAssets().open("fakulteler.json");

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            byte[] buffer = new byte[4096];
            int okunan;

            while ((okunan = input.read(buffer)) != -1) {
                output.write(buffer, 0, okunan);
            }

            String json = new String(
                    output.toByteArray(),
                    StandardCharsets.UTF_8
            );

            JSONObject kok = new JSONObject(json);
            JSONArray liste = kok.getJSONArray("fakulteler");

            for (int i = 0; i < liste.length(); i++) {

                JSONObject veri = liste.getJSONObject(i);

                Fakulte fakulte = new Fakulte(
                        veri.getString("id"),
                        veri.getString("universiteKodu"),
                        veri.optString("kampusId", ""),
                        veri.getString("ad"),
                        veri.optString("tur", "Fakülte")
                );

                sonuc.add(fakulte);
            }

            Log.d(
                    "KAMPUSBUL_FAKULTE",
                    "Okunan akademik birim: " + sonuc.size()
            );

        } catch (Exception e) {

            Log.e(
                    "KAMPUSBUL_FAKULTE",
                    "Fakulte listesi okunamadi",
                    e
            );
        }

        return sonuc;
    }

    public static List<Fakulte> filtrele(
            List<Fakulte> tumFakulteler,
            String universiteKodu,
            String kampusId
    ) {

        List<Fakulte> sonuc = new ArrayList<>();

        if (tumFakulteler == null ||
                universiteKodu == null) {
            return sonuc;
        }

        for (Fakulte fakulte : tumFakulteler) {

            if (!fakulte.universiteKodu.equals(universiteKodu)) {
                continue;
            }

            // Kampus baglantisi varsa ona gore filtrele.
            // Bos kampusId, kampuse ozel olmayan birimi belirtir.
            if (!fakulte.kampusId.isEmpty()
                    && !fakulte.kampusId.equals(kampusId)) {
                continue;
            }

            sonuc.add(fakulte);
        }

        return sonuc;
    }
}
