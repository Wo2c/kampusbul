
import json
from pathlib import Path
from urllib.parse import urlparse

# ==========================================
# KAMPUSBUL - KAMPUS KAYNAKLARI HAZIRLAMA
# ==========================================

KLASOR = Path(__file__).resolve().parent
ONIZLEME = KLASOR / "onizleme"

GIRIS = ONIZLEME / "kampus_kaynak_raporu.json"

CIKTI = ONIZLEME / "kampus_kaynaklari.json"


def json_oku(yol):
    with yol.open("r", encoding="utf-8-sig") as dosya:
        return json.load(dosya)


def adres_gecerli_mi(adres):
    try:
        sonuc = urlparse(adres)

        return (
            sonuc.scheme in ("http", "https")
            and bool(sonuc.netloc)
        )
    except (ValueError, TypeError):
        return False


def main():

    if not GIRIS.exists():
        print("HATA: Kampus kaynak raporu bulunamadi.")
        print("Once kampus_kaynak_kontrol.py calistir.")
        return

    try:
        rapor = json_oku(GIRIS)
    except (OSError, ValueError) as hata:
        print("HATA:", hata)
        return

    kurumlar = rapor.get("kurumlar", [])

    if not isinstance(kurumlar, list):
        print("HATA: Kurum listesi gecersiz.")
        return

    hazirlanan = []
    kaynak_bulunamayan = 0
    birden_fazla_adres = 0

    for kurum in kurumlar:

        adresler = [
            adres
            for adres in kurum.get("adayWebSiteleri", [])
            if adres_gecerli_mi(adres)
        ]

        adresler = sorted(set(adresler))

        if not adresler:
            kaynak_bulunamayan += 1

        if len(adresler) > 1:
            birden_fazla_adres += 1

        hazirlanan.append({
            "universiteId": kurum.get("id", ""),
            "universite": kurum.get("ad", ""),
            "universiteYokKodu": kurum.get(
                "yokKodu", ""
            ),
            "il": kurum.get("il", ""),
            "adayWebSiteleri": adresler,
            "seciliKaynak": (
                adresler[0] if len(adresler) == 1 else ""
            ),
            "kaynakDogrulandi": False,
            "kampusListesiDogrulandi": False,
            "kampusler": []
        })

    ONIZLEME.mkdir(parents=True, exist_ok=True)

    with CIKTI.open("w", encoding="utf-8") as dosya:
        json.dump(
            {
                "toplamKurum": len(hazirlanan),
                "kaynakBulunamayan": kaynak_bulunamayan,
                "birdenFazlaAdres": birden_fazla_adres,
                "kurumlar": hazirlanan
            },
            dosya,
            ensure_ascii=False,
            indent=2
        )

    print("=" * 55)
    print("KAMPUSBUL - KAMPUS KAYNAKLARI")
    print("=" * 55)
    print("Toplam kurum:", len(hazirlanan))
    print("Kaynak bulunamayan:", kaynak_bulunamayan)
    print("Birden fazla aday adres:", birden_fazla_adres)
    print("Cikti:", CIKTI)
    print("=" * 55)
    print("Kampus verileri henuz toplanmadi.")
    print("Uygulama dosyalari degistirilmedi.")


if __name__ == "__main__":
    main()
