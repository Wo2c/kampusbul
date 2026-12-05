
import json
from pathlib import Path
from collections import Counter

PROJE = Path(__file__).resolve().parent.parent

ASSETS = PROJE / "app" / "src" / "main" / "assets"

KAYNAKLAR = ASSETS / "veri_kaynaklari"

CIKTI = PROJE / "veri_araclari" / "onizleme"

DOSYALAR = {
    "universiteler": "universiteler.json",
    "kampusler": "kampusler.json",
    "fakulteler": "fakulteler.json",
    "bolumler": "bolumler.json"
}


def json_oku(dosya):
    with dosya.open("r", encoding="utf-8-sig") as f:
        return json.load(f)


def kontrol_et(liste, tur):
    hatalar = []

    if not isinstance(liste, list):
        return ["Veri bir liste degil."]

    kimlikler = []

    for sira, kayit in enumerate(liste, start=1):
        if not isinstance(kayit, dict):
            hatalar.append(
                f"{sira}. kayit bir nesne degil."
            )
            continue

        kimlik = str(kayit.get("id", "")).strip()

        if not kimlik:
            hatalar.append(
                f"{sira}. kayitta ID bos."
            )
        else:
            kimlikler.append(kimlik)

        if not str(kayit.get("ad", "")).strip():
            hatalar.append(
                f"{sira}. kayitta ad bos."
            )

    tekrarlar = [
        kimlik
        for kimlik, sayi in Counter(kimlikler).items()
        if sayi > 1
    ]

    for kimlik in tekrarlar:
        hatalar.append(
            f"Tekrarlanan ID: {kimlik}"
        )

    return hatalar


def aktarim_onizle():

    CIKTI.mkdir(parents=True, exist_ok=True)

    print("=" * 50)
    print("KAMPUSBUL - GUVENLI VERI AKTARIM ONIZLEMESI")
    print("=" * 50)

    for tur, dosya_adi in DOSYALAR.items():

        kaynak = KAYNAKLAR / dosya_adi

        if not kaynak.exists():
            print(
                f"{tur}: Kaynak dosya henuz yok, atlandi."
            )
            continue

        try:
            veri = json_oku(kaynak)
            liste = veri.get(tur)

            hatalar = kontrol_et(liste, tur)

            if hatalar:
                print(f"\n{tur}: HATA")
                for hata in hatalar[:10]:
                    print(" -", hata)
                continue

            hedef = CIKTI / dosya_adi

            with hedef.open(
                "w",
                encoding="utf-8"
            ) as f:
                json.dump(
                    veri,
                    f,
                    ensure_ascii=False,
                    indent=2
                )

            print(
                f"{tur}: {len(liste)} kayit kontrol edildi."
            )

            print(
                f"Onizleme olusturuldu: {hedef.name}"
            )

        except (OSError, ValueError, AttributeError) as hata:
            print(
                f"{tur}: Aktarim hatasi: {hata}"
            )

    print("=" * 50)
    print("Mevcut uygulama verileri DEGISTIRILMEDI.")


if __name__ == "__main__":
    aktarim_onizle()
