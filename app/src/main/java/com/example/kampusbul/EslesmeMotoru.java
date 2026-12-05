package com.example.kampusbul;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class EslesmeMotoru {

    public static final int MIN_PUAN = 70;

    private EslesmeMotoru() {}

    private static final Set<String> GENEL =
            new HashSet<>(Arrays.asList(
                    "esya", "nesne", "diger",
                    "bilinmiyor", "belirsiz", "kayip",
                    "bulunan", "buldum", "kaybettim",
                    "bir", "adet", "sey"
            ));

    private static final Set<String> OZELLIK =
            new HashSet<>(Arrays.asList(
                    "deri", "suni", "siyah", "beyaz",
                    "kirmizi", "mavi", "yesil",
                    "sari", "kahverengi", "gri",
                    "pembe", "mor", "turuncu",
                    "lacivert", "bej", "kucuk",
                    "buyuk", "eski", "yeni", "markali"
            ));

    private static final Set<String> EKLER =
            new HashSet<>(Arrays.asList(
                    "i", "u", "a", "e",
                    "im", "um", "in", "un",
                    "si", "su", "lar", "ler",
                    "lari", "leri", "ini", "unu",
                    "imda", "imde", "imi", "umu",
                    "imdan", "imden"
            ));

    private static final Set<String> GENEL_KATEGORI =
            new HashSet<>(Arrays.asList(
                    "elektronik", "aksesuar",
                    "giyim", "kiyafet",
                    "kirtasiye", "diger",
                    "kisisel", "malzeme",
                    "cihaz", "urun", "belge",
                    "evrak", "esya", "spor",
                    "arac", "ekipman",
                    "genel", "bilinmiyor"
            ));

    // TURKCE KARAKTER NORMALLESTIRME

    public static String temizle(String veri) {

        if (veri == null) return "";

        return Normalizer.normalize(
                        veri.toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .replace('ı', 'i')
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }

    private static boolean ayni(String a, String b) {

        String x = temizle(a);

        return !x.isEmpty()
                && x.equals(temizle(b));
    }

    // ES ANLAMLI ESYA ISIMLERI

    private static String standartAd(String metin) {

        return temizle(metin)

                .replaceAll(
                        "\\b(dizustu bilgisayar|notebook|laptop)\\b",
                        "laptop"
                )

                .replaceAll(
                        "\\b(cep telefonu|cep telefon|akilli telefon)\\b",
                        "telefon"
                )

                .replaceAll(
                        "\\b(tasinabilir sarj cihazi|power bank|powerbank)\\b",
                        "powerbank"
                )

                .replaceAll(
                        "\\b(usb bellek|flash bellek|flas bellek)\\b",
                        "flashbellek"
                );
    }

    // ESYANIN TEMEL KELIMELERINI AYIR

    private static List<String> kelimeler(String metin) {

        List<String> sonuc = new ArrayList<>();

        for (String k : standartAd(metin).split(" ")) {

            if (!k.isEmpty()
                    && !GENEL.contains(k)
                    && !OZELLIK.contains(k)
                    && !sonuc.contains(k)) {

                sonuc.add(k);
            }
        }

        return sonuc;
    }

    // LEVENSHTEIN YAZIM HATASI ALGORITMASI

    private static int mesafe(String a, String b) {

        int[] onceki = new int[b.length() + 1];

        for (int j = 0; j <= b.length(); j++) {

            onceki[j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {

            int[] simdiki = new int[b.length() + 1];

            simdiki[0] = i;

            for (int j = 1; j <= b.length(); j++) {

                int fark =
                        a.charAt(i - 1) == b.charAt(j - 1)
                                ? 0 : 1;

                simdiki[j] = Math.min(

                        Math.min(
                                simdiki[j - 1] + 1,
                                onceki[j] + 1
                        ),

                        onceki[j - 1] + fark
                );
            }

            onceki = simdiki;
        }

        return onceki[b.length()];
    }

    // TURKCE KELIME EKLERI

    private static boolean ekliMi(
            String kisa,
            String uzun) {

        if (kisa.length() < 4
                || uzun.length() <= kisa.length()) {

            return false;
        }

        String ek =
                uzun.substring(kisa.length());

        if (!EKLER.contains(ek)) {

            return false;
        }

        if (uzun.startsWith(kisa)) {

            return true;
        }

        String yumusak =
                kisa.substring(
                        0,
                        kisa.length() - 1
                );

        switch (kisa.charAt(kisa.length() - 1)) {

            case 'p':
                yumusak += "b";
                break;

            case 't':
                yumusak += "d";
                break;

            case 'k':
                yumusak += "g";
                break;

            default:
                return false;
        }

        return uzun.startsWith(yumusak);
    }

    // KELIME BENZERLIGI

    private static boolean benzerKelime(
            String a,
            String b) {

        if (a.equals(b)) {

            return true;
        }

        int min =
                Math.min(a.length(), b.length());

        int max =
                Math.max(a.length(), b.length());

        if (min < 4 || max > 60) {

            return false;
        }

        if (ekliMi(a, b) || ekliMi(b, a)) {

            return true;
        }

        int tolerans =
                min >= 9 ? 2 : 1;

        return max - min <= tolerans
                && mesafe(a, b) <= tolerans;
    }

    // AKSESUARLARI ASIL ESYADAN AYIR

    private static boolean aksesuarVar(
            List<String> liste) {

        for (String k : liste) {

            if (k.startsWith("kilif")
                    || k.startsWith("kablo")
                    || k.equals("kapak")
                    || k.equals("kabi")
                    || k.equals("sarj")) {

                return true;
            }
        }

        return false;
    }

    // KELIMELER BIRBIRINI KAPSIYOR MU?

    private static boolean kapsiyor(
            List<String> kisa,
            List<String> uzun) {

        if (kisa.isEmpty()
                || kisa.size() > uzun.size()) {

            return false;
        }

        boolean[] kullanildi =
                new boolean[uzun.size()];

        for (String a : kisa) {

            int bulunan = -1;

            for (int j = 0; j < uzun.size(); j++) {

                if (!kullanildi[j]
                        && a.equals(uzun.get(j))) {

                    bulunan = j;
                    break;
                }
            }

            if (bulunan == -1) {

                for (int j = 0; j < uzun.size(); j++) {

                    if (!kullanildi[j]
                            && benzerKelime(
                            a,
                            uzun.get(j))) {

                        bulunan = j;
                        break;
                    }
                }
            }

            if (bulunan == -1) {

                return false;
            }

            kullanildi[bulunan] = true;
        }

        return true;
    }

    // KATEGORIDEN GERCEK ESYA ADINI CIKAR

    private static List<String> kategoriAdi(
            String kategori) {

        List<String> sonuc = kelimeler(kategori);

        sonuc.removeAll(GENEL_KATEGORI);

        return sonuc;
    }

    // GELISMIS ESYA ADI VE ACIKLAMA PUANI

    private static int isimPuani(
            String a,
            String b,
            String acA,
            String acB,
            boolean konum,
            boolean kategori,
            String ka,
            String kb) {

        List<String> x = kelimeler(a);
        List<String> y = kelimeler(b);

        // IKI ESYA ADI DA BELIRGINSE
        // MEVCUT ESLESME MANTIGINI KORU

        if (!x.isEmpty() && !y.isEmpty()) {

            if (aksesuarVar(x) != aksesuarVar(y)) {

                return 0;
            }

            if (ayni(a, b)) {

                return 55;
            }

            return kapsiyor(x, y)
                    || kapsiyor(y, x)
                    ? 50 : 0;
        }

        // EKSIK ESYA ADI ICIN
        // KATEGORI VE KAMPUS AYNI OLMALI

        if (!konum || !kategori) {

            return 0;
        }

        List<String> kat = kategoriAdi(ka);
        List<String> katB = kategoriAdi(kb);

        List<String> acX = kelimeler(acA);
        List<String> acY = kelimeler(acB);

        // IKI ESYA ADI DA YETERSIZSE
        // IKI ACIKLAMAYI DA KONTROL ET

        if (x.isEmpty() && y.isEmpty()) {

            return !kat.isEmpty()

                    && kat.equals(katB)

                    && !aksesuarVar(kat)

                    && !aksesuarVar(acX)

                    && !aksesuarVar(acY)

                    && kapsiyor(kat, acX)

                    && kapsiyor(kat, acY)

                    ? 40 : 0;
        }

        List<String> ad =
                x.isEmpty() ? y : x;

        List<String> ac =
                x.isEmpty() ? acX : acY;

        // ACIKLAMADAN ESYA ADINI BUL

        if (aksesuarVar(ad) == aksesuarVar(ac)
                && kapsiyor(ad, ac)) {

            return 45;
        }

        // YENI KATEGORI DESTEKLI ESLESME
        // ORNEK:
        // SIYAH - SIYAH CUZDAN
        // KATEGORI: CUZDAN

        if (!kat.isEmpty()

                && kat.equals(katB)

                && !aksesuarVar(ad)

                && !aksesuarVar(kat)

                && !aksesuarVar(ac)

                && kapsiyor(kat, ad)) {

            return 40;
        }

        return 0;
    }

    // SADECE ILGILI KULLANICILAR

    public static boolean ilgiliKullanicilar(
            String uid,
            String kayipUid,
            String bulunanUid) {

        return uid != null

                && !uid.isEmpty()

                && kayipUid != null

                && !kayipUid.trim().isEmpty()

                && bulunanUid != null

                && !bulunanUid.trim().isEmpty()

                && !kayipUid.equals(bulunanUid)

                && (uid.equals(kayipUid)
                || uid.equals(bulunanUid));
    }

    // UNIVERSITE KATALOG KIMLIGI

    private static boolean katalogIdVar(String id) {

        return id != null

                && !id.trim().isEmpty()

                && !id.startsWith("manuel-");
    }

    // FARKLI UNIVERSITELERI ENGELLE

    private static boolean farkliUniversite(
            String uniA,
            String idA,
            String uniB,
            String idB) {

        if (katalogIdVar(idA)
                && katalogIdVar(idB)) {

            return !idA.equals(idB);
        }

        return !temizle(uniA).isEmpty()

                && !temizle(uniB).isEmpty()

                && !ayni(uniA, uniB);
    }

    // KAMPUSU FAKULTEDEN AYRI DEGERLENDIR

    private static String kampusOku(
            String kampus,
            String konum) {

        if (!temizle(kampus).isEmpty()) {

            return kampus;
        }

        return konum == null

                ? ""

                : konum.split("/", 2)[0].trim();
    }

    // ESKI ACTIVITY KODLARIYLA UYUMLULUK

    public static int puan(
            String a,
            String ka,
            String ra,
            String koA,
            String ta,
            String acA,

            String b,
            String kb,
            String rb,
            String koB,
            String tb,
            String acB) {

        return puan(
                a, ka, ra, koA, ta, acA,
                b, kb, rb, koB, tb, acB,
                "", "", "",
                "", "", ""
        );
    }

    // GELISMIS AKILLI ESLESME PUANI

    public static int puan(
            String a,
            String ka,
            String ra,
            String koA,
            String ta,
            String acA,

            String b,
            String kb,
            String rb,
            String koB,
            String tb,
            String acB,

            String uniA,
            String idA,
            String kampusA,

            String uniB,
            String idB,
            String kampusB) {

        // FARKLI UNIVERSITELER ESLESMESIN

        if (farkliUniversite(
                uniA, idA,
                uniB, idB)) {

            return 0;
        }

        boolean kategori =
                ayni(ka, kb);

        boolean konum =
                ayni(
                        kampusOku(kampusA, koA),
                        kampusOku(kampusB, koB)
                );

        if (!kategori && !konum) {

            return 0;
        }

        int isim = isimPuani(
                a,
                b,
                acA,
                acB,
                konum,
                kategori,
                ka,
                kb
        );

        if (isim == 0) {

            return 0;
        }

        return isim

                + (kategori ? 15 : 0)

                + (konum ? 20 : 0)

                + (ayni(ra, rb) ? 7 : 0)

                + (ayni(ta, tb) ? 3 : 0);
    }
}