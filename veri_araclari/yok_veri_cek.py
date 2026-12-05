
import json
from pathlib import Path
from html.parser import HTMLParser

# ==========================================
# KAMPUSBUL - YOK TOPLU VERI CEKME SISTEMI
# ==========================================

KLASOR = Path(__file__).resolve().parent
ONIZLEME = KLASOR / "onizleme"

# Uc ayri resmi kaynak dosyasi
KAYNAKLAR = [
    {
        "html": "yok_devlet_universiteleri.html",
        "cikti": "yok_devlet_listesi.json",
        "tur": "Devlet",
        "url": "https://yok.gov.tr/tr/university?type=1"
    },
    {
        "html": "yok_vakif_universiteleri.html",
        "cikti": "yok_vakif_listesi.json",
        "tur": "Vakıf",
        "url": "https://yok.gov.tr/tr/university?type=2"
    },
    {
        "html": "yok_vakif_myo.html",
        "cikti": "yok_vakif_myo_listesi.json",
        "tur": "Vakıf MYO",
        "url": "https://yok.gov.tr/tr/university?type=3"
    }
]


class UniversiteAyiklayici(HTMLParser):

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.universiteler = []

    def handle_starttag(self, tag, attrs):

        if tag.lower() != "div":
            return

        ozellikler = dict(attrs)

        siniflar = ozellikler.get("class", "").split()

        if "university-card-uni" not in siniflar:
            return

        ad = ozellikler.get("data-name", "").strip()
        il = ozellikler.get("data-city", "").strip()

        if not ad or not il:
            return

        self.universiteler.append({
            "ad": ad,
            "il": il
        })


def kaynagi_isle(kaynak):

    html_yolu = KLASOR / kaynak["html"]
    cikti_yolu = ONIZLEME / kaynak["cikti"]

    print("-" * 55)
    print("Kaynak:", kaynak["html"])

    if not html_yolu.exists():
        print("HATA: HTML dosyasi bulunamadi.")
        return None

    try:
        metin = html_yolu.read_text(
            encoding="utf-8-sig"
        )

        ayiklayici = UniversiteAyiklayici()
        ayiklayici.feed(metin)

        kartlar = ayiklayici.universiteler

        # Tekrarlanan ad ve sehirleri ayikla
        benzersiz = {}

        for kurum in kartlar:

            anahtar = (
                kurum["ad"].casefold(),
                kurum["il"].casefold()
            )

            benzersiz[anahtar] = {
                "ad": kurum["ad"],
                "il": kurum["il"],
                "tur": kaynak["tur"],
                "kaynak": kaynak["url"]
            }

        sonuc = list(benzersiz.values())

        if not sonuc:
            print("UYARI: Universite karti bulunamadi.")
            print("Cikti dosyasi degistirilmedi.")
            return None

        # Onceki ciktilari korumak icin
        # sadece basarili okuma sonrasi kaydet.
        ONIZLEME.mkdir(
            parents=True,
            exist_ok=True
        )

        with cikti_yolu.open(
            "w",
            encoding="utf-8"
        ) as dosya:

            json.dump(
                {"universiteler": sonuc},
                dosya,
                ensure_ascii=False,
                indent=2
            )

        print("HTML kart sayisi:", len(kartlar))
        print("Benzersiz kurum:", len(sonuc))
        print("Cikti:", cikti_yolu.name)

        for kurum in sonuc[:3]:
            print("  ", kurum["ad"], "-", kurum["il"])

        return sonuc

    except (OSError, UnicodeError, ValueError) as hata:

        print("HATA:", hata)
        return None


def main():

    print("=" * 55)
    print("KAMPUSBUL - YOK TOPLU VERI AYIKLAMA")
    print("=" * 55)

    toplam = 0
    basarili = 0

    for kaynak in KAYNAKLAR:

        sonuc = kaynagi_isle(kaynak)

        if sonuc is not None:
            toplam += len(sonuc)
            basarili += 1

    print("=" * 55)
    print("Basarili kaynak:", basarili, "/", len(KAYNAKLAR))
    print("Toplam kayit:", toplam)
    print("=" * 55)

    print(
        "Mevcut KampusBul uygulama dosyalari "
        "DEGISTIRILMEDI."
    )


if __name__ == "__main__":
    main()
