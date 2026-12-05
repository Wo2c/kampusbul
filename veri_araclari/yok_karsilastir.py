
import json
import unicodedata
from pathlib import Path
from collections import defaultdict, Counter

# ============================================
# KAMPUSBUL - YOK KURUM KARSILASTIRMA SISTEMI
# ============================================

PROJE = Path(__file__).resolve().parent.parent
ARACLAR = Path(__file__).resolve().parent
ONIZLEME = ARACLAR / "onizleme"

MEVCUT_DOSYA = (
    PROJE / "app" / "src" / "main" /
    "assets" / "universiteler.json"
)

KAYNAKLAR = [
    "yok_devlet_listesi.json",
    "yok_vakif_listesi.json",
    "yok_vakif_myo_listesi.json"
]

RAPOR_DOSYA = ONIZLEME / "yok_tam_karsilastirma.json"


def oku(yol):
    with yol.open("r", encoding="utf-8-sig") as dosya:
        veri = json.load(dosya)

    if not isinstance(veri, dict):
        raise ValueError(
            f"{yol.name}: JSON nesnesi bulunamadi."
        )

    liste = veri.get("universiteler")

    if not isinstance(liste, list):
        raise ValueError(
            f"{yol.name}: universiteler listesi bulunamadi."
        )

    for sira, kurum in enumerate(liste, start=1):
        if not isinstance(kurum, dict):
            raise ValueError(
                f"{yol.name}: {sira}. kayit gecersiz."
            )

        if not str(kurum.get("ad", "")).strip():
            raise ValueError(
                f"{yol.name}: {sira}. kayitta ad bos."
            )

    return liste


def normalleştir(metin):
    metin = str(metin).strip()

    metin = metin.replace("İ", "i")
    metin = metin.replace("I", "ı")
    metin = metin.lower()

    metin = unicodedata.normalize("NFKD", metin)

    metin = "".join(
        karakter
        for karakter in metin
        if not unicodedata.combining(karakter)
    )

    return "".join(
        karakter
        for karakter in metin
        if karakter.isalnum()
    )


def kurum_bilgisi(kurum):
    return {
        "ad": kurum.get("ad", ""),
        "il": kurum.get("il", ""),
        "tur": kurum.get("tur", ""),
        "id": kurum.get("id", ""),
        "yokKodu": kurum.get("yokKodu", "")
    }


def tur_uyumlu(muhtemel, resmi):
    if muhtemel == resmi:
        return True

    # Eski JSON'da bagimsiz vakif MYO'larinin
    # turu "Vakif" olarak tutulmus olabilir.
    if muhtemel == "Vakıf" and resmi == "Vakıf MYO":
        return True

    return False


def main():

    gerekli_dosyalar = [MEVCUT_DOSYA] + [
        ONIZLEME / ad for ad in KAYNAKLAR
    ]

    for yol in gerekli_dosyalar:
        if not yol.exists():
            print("HATA: Dosya bulunamadi:", yol)
            return

    try:
        mevcut = oku(MEVCUT_DOSYA)

        resmi = []
        kaynak_sayilari = {}

        for ad in KAYNAKLAR:
            liste = oku(ONIZLEME / ad)
            resmi.extend(liste)
            kaynak_sayilari[ad] = len(liste)

    except (OSError, ValueError) as hata:
        print("HATA:", hata)
        return

    mevcut_indeks = defaultdict(list)

    for kurum in mevcut:
        anahtar = normalleştir(kurum["ad"])
        mevcut_indeks[anahtar].append(kurum)

    resmi_indeks = defaultdict(list)

    for kurum in resmi:
        anahtar = normalleştir(kurum["ad"])
        resmi_indeks[anahtar].append(kurum)

    resmi_adlar = set(resmi_indeks.keys())

    resmi_eslesmeyen = []
    mevcut_eslesmeyen = []
    bilgi_farklari = []
    eslesen_kurum_sayisi = 0

    for kurum in resmi:

        anahtar = normalleştir(kurum["ad"])
        adaylar = mevcut_indeks.get(anahtar, [])

        if not adaylar:
            resmi_eslesmeyen.append(
                kurum_bilgisi(kurum)
            )
            continue

        eslesen_kurum_sayisi += 1

        eslesen = adaylar[0]
        farklar = []

        if normalleştir(eslesen.get("il", "")) != \
                normalleştir(kurum.get("il", "")):
            farklar.append("il")

        if not tur_uyumlu(
                eslesen.get("tur", ""),
                kurum.get("tur", "")
        ):
            farklar.append("tur")

        if farklar:
            bilgi_farklari.append({
                "resmi": kurum_bilgisi(kurum),
                "mevcut": kurum_bilgisi(eslesen),
                "farkliAlanlar": farklar
            })

    for kurum in mevcut:
        anahtar = normalleştir(kurum["ad"])

        if anahtar not in resmi_adlar:
            mevcut_eslesmeyen.append(
                kurum_bilgisi(kurum)
            )

    resmi_tekrarlar = [
        {
            "ad": kayitlar[0]["ad"],
            "sayi": len(kayitlar)
        }
        for kayitlar in resmi_indeks.values()
        if len(kayitlar) > 1
    ]

    mevcut_tekrarlar = [
        {
            "ad": kayitlar[0]["ad"],
            "sayi": len(kayitlar)
        }
        for kayitlar in mevcut_indeks.values()
        if len(kayitlar) > 1
    ]

    yok_kodlari = [
        str(kurum.get("yokKodu", "")).strip()
        for kurum in mevcut
    ]

    bos_yok_kodu = sum(
        1 for kod in yok_kodlari if not kod
    )

    tekrar_yok_kodu = [
        {
            "yokKodu": kod,
            "sayi": adet
        }
        for kod, adet in Counter(yok_kodlari).items()
        if kod and adet > 1
    ]

    rapor = {
        "kaynakSayilari": kaynak_sayilari,

        "ozet": {
            "mevcutToplam": len(mevcut),
            "resmiToplam": len(resmi),
            "isimEslesen": eslesen_kurum_sayisi,
            "resmideVarMevcuttaYok":
                len(resmi_eslesmeyen),
            "mevcuttaVarResmideYok":
                len(mevcut_eslesmeyen),
            "ilVeyaTurFarki":
                len(bilgi_farklari),
            "resmiIsimTekrari":
                len(resmi_tekrarlar),
            "mevcutIsimTekrari":
                len(mevcut_tekrarlar),
            "bosYokKodu":
                bos_yok_kodu,
            "tekrarYokKodu":
                len(tekrar_yok_kodu)
        },

        "resmideVarMevcuttaYok": resmi_eslesmeyen,
        "mevcuttaVarResmideYok": mevcut_eslesmeyen,
        "ilVeyaTurFarki": bilgi_farklari,
        "resmiIsimTekrarlari": resmi_tekrarlar,
        "mevcutIsimTekrarlari": mevcut_tekrarlar,
        "tekrarYokKodlari": tekrar_yok_kodu
    }

    ONIZLEME.mkdir(parents=True, exist_ok=True)

    with RAPOR_DOSYA.open(
        "w", encoding="utf-8"
    ) as dosya:
        json.dump(
            rapor,
            dosya,
            ensure_ascii=False,
            indent=2
        )

    print("=" * 55)
    print("KAMPUSBUL - TAM YOK KARSILASTIRMA RAPORU")
    print("=" * 55)

    for baslik, deger in rapor["ozet"].items():
        print(f"{baslik}: {deger}")

    print("-" * 55)
    print("YOK'TE VAR, KAMPUSBUL'DA ISMEN BULUNAMAYANLAR")

    for kurum in resmi_eslesmeyen:
        print(" -", kurum["ad"], "-", kurum["il"])

    print("-" * 55)
    print("KAMPUSBUL'DA VAR, UC YOK LISTESINDE OLMAYANLAR")

    for kurum in mevcut_eslesmeyen:
        print(" -", kurum["ad"], "-", kurum["il"])

    print("-" * 55)
    print("IL VEYA TUR FARKLARI")

    for fark in bilgi_farklari:
        print(
            " -",
            fark["resmi"]["ad"],
            ":",
            ", ".join(fark["farkliAlanlar"])
        )

    print("=" * 55)
    print("Rapor:", RAPOR_DOSYA)
    print("Uygulama verileri DEGISTIRILMEDI.")


if __name__ == "__main__":
    main()
