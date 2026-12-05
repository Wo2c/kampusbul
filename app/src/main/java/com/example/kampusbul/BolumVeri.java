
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

public class BolumVeri {

    public static class Bolum {

        public final String id;
        public final String fakulteId;
        public final String ad;

        public Bolum(
                String id,
                String fakulteId,
                String ad
        ) {
            this.id = id;
            this.fakulteId = fakulteId;
            this.ad = ad;
        }
    }

    public static List<Bolum> listeyiOku(Context context) {

        List<Bolum> sonuc = new ArrayList<>();

        try (
                InputStream input =
                        context.getAssets().open("bolumler.json");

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
            JSONArray liste = kok.getJSONArray("bolumler");

            for (int i = 0; i < liste.length(); i++) {

                JSONObject veri = liste.getJSONObject(i);

                Bolum bolum = new Bolum(
                        veri.getString("id"),
                        veri.getString("fakulteId"),
                        veri.getString("ad")
                );

                sonuc.add(bolum);
            }

            Log.d(
                    "KAMPUSBUL_BOLUM",
                    "Okunan bolum: " + sonuc.size()
            );

        } catch (Exception e) {

            Log.e(
                    "KAMPUSBUL_BOLUM",
                    "Bolum listesi okunamadi",
                    e
            );
        }

        return sonuc;
    }

    public static List<Bolum> fakulteninBolumleri(
            List<Bolum> tumBolumler,
            String fakulteId
    ) {

        List<Bolum> sonuc = new ArrayList<>();

        if (tumBolumler == null || fakulteId == null) {
            return sonuc;
        }

        for (Bolum bolum : tumBolumler) {

            if (bolum.fakulteId.equals(fakulteId)) {
                sonuc.add(bolum);
            }
        }

        return sonuc;
    }
}
