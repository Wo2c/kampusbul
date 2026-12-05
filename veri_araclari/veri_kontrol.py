
import json
from pathlib import Path
from collections import Counter

# KampusBul ana proje klasoru
PROJE = Path(__file__).resolve().parent.parent

# Android uygulamasinin veri klasoru
ASSETS = PROJE / "app" / "src" / "main" / "assets"

DOSYALAR = {
    "Universiteler": ("universiteler.json", "universiteler"),
    "Kampusler": ("kampusler.json", "kampusler"),
    "Fakulteler": ("fakulteler.json", "fakulteler"),
    "Bolumler": ("bolumler.json", "bolumler"),
}


def veri_oku(dosya, anahtar):
    yol = ASSETS / dosya

    if not yol.exists():
        print(f"HATA: Dosya bulunamadi: {yol}")
        return None

    try:
        with yol.open("r", encoding="utf-8-sig") as f:
            veri = json.load(f)

        liste = veri.get(anahtar)

        if not isinstance(liste, list):
            print(f"HATA: {dosya} icinde '{anahtar}' listesi yok.")
            return None

        return liste

    except (OSError, ValueError) as hata:
        print(f"HATA: {dosya} okunamadi: {hata}")
        return None


def kontrol_et():
    print("=" * 45)
    print("KAMPUSBUL - VERI KONTROL RAPORU")
    print("=" * 45)

    yuklenen = {}

    for baslik, (dosya, anahtar) in DOSYALAR.items():
        liste = veri_oku(dosya, anahtar)

        if liste is None:
            print(f"{baslik}: HATA")
            continue

        yuklenen[anahtar] = liste
        print(f"{baslik}: {len(liste)} kayit")

        kimlikler = [
            str(k.get("id", ""))
            for k in liste
            if isinstance(k, dict)
        ]

        tekrarlar = [
            kimlik
            for kimlik, sayi in Counter(kimlikler).items()
            if sayi > 1
        ]

        if tekrarlar:
            print(f"  UYARI: Tekrarlanan ID: {tekrarlar[:10]}")

    universiteler = yuklenen.get("universiteler", [])

    iller = {
        u.get("il", "")
        for u in universiteler
        if isinstance(u, dict) and u.get("il")
    }

    print("-" * 45)
    print(f"Farkli il sayisi: {len(iller)}")

    yok_kodlari = [
        str(u.get("yokKodu", ""))
        for u in universiteler
        if isinstance(u, dict)
    ]

    bos_yok = sum(not kod.strip() for kod in yok_kodlari)

    print(f"Bos YOK kodu: {bos_yok}")

    print("=" * 45)
    print("Kontrol tamamlandi. Dosyalar degistirilmedi.")


if __name__ == "__main__":
    kontrol_et()
