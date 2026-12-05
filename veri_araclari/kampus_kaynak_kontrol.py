
import json
import re
import unicodedata
from pathlib import Path
from html.parser import HTMLParser
from collections import defaultdict
from urllib.parse import urlparse

# ============================================
# KAMPUSBUL - RESMI KAMPUS KAYNAK KONTROLU
# ============================================

KLASOR = Path(__file__).resolve().parent
PROJE = KLASOR.parent
ONIZLEME = KLASOR / "onizleme"

UNIVERSITELER = (
    PROJE / "app" / "src" / "main" /
    "assets" / "universiteler.json"
)

KAYNAKLAR = [
    "yok_devlet_universiteleri.html",
    "yok_vakif_universiteleri.html",
    "yok_vakif_myo.html"
]

CIKTI = ONIZLEME / "kampus_kaynak_raporu.json"


def normalleştir(metin):
    metin = str(metin).strip()
    metin = metin.replace("İ", "i").replace("I", "ı")
    metin = unicodedata.normalize("NFKD", metin.lower())

    return "".join(
        c for c in metin
        if c.isalnum() and not unicodedata.combining(c)
    )


def json_oku(yol):
    with yol.open("r", encoding="utf-8-sig") as f:
        veri = json.load(f)

    liste = veri.get("universiteler")

    if not isinstance(liste, list):
        raise ValueError("Universite listesi gecersiz")

    return liste


class KartOkuyucu(HTMLParser):

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.kartlar = []
        self.aktif = None
        self.derinlik = 0
        self.linkler = []

    def handle_starttag(self, tag, attrs):
        ozellikler = dict(attrs)
        siniflar = ozellikler.get("class", "").split()

        if tag == "div" and "university-card-uni" in siniflar:
            self.aktif = {
                "ad": ozellikler.get("data-name", "").strip(),
                "il": ozellikler.get("data-city", "").strip(),
                "webSiteleri": []
            }
            self.derinlik = 1
            self.linkler = []
            return

        if self.aktif is None:
            return

        if tag == "div":
            self.derinlik += 1

        if tag == "a":
            href = ozellikler.get("href", "").strip()
            if href.startswith(("http://", "https://")):
                self.linkler.append(href)

    def handle_endtag(self, tag):
        if self.aktif is None:
            return

        if tag == "div":
            self.derinlik -= 1

            if self.derinlik == 0:
                self.aktif["webSiteleri"] = sorted(
                    set(self.linkler)
                )
                self.kartlar.append(self.aktif)
                self.aktif = None
                self.linkler = []


def html_oku(yol):
    okuyucu = KartOkuyucu()
    okuyucu.feed(yol.read_text(encoding="utf-8-sig"))
    return okuyucu.kartlar


def main():
    if not UNIVERSITELER.exists():
        print("HATA: universiteler.json bulunamadi.")
        return

    try:
        mevcut = json_oku(UNIVERSITELER)
    except (OSError, ValueError) as hata:
        print("HATA:", hata)
        return

    kaynak_indeksi = defaultdict(list)

    for dosya_adi in KAYNAKLAR:
        yol = KLASOR / dosya_adi

        if not yol.exists():
            print("UYARI: Kaynak yok:", dosya_adi)
            continue

        kartlar = html_oku(yol)

        print(dosya_adi, "kart:", len(kartlar))

        for kart in kartlar:
            anahtar = normalleştir(kart["ad"])
            kaynak_indeksi[anahtar].append(kart)

    rapor = []
    eksik = 0

    for kurum in mevcut:
        anahtar = normalleştir(kurum.get("ad", ""))
        eslesen = kaynak_indeksi.get(anahtar, [])

        adresler = sorted({
            adres
            for kart in eslesen
            for adres in kart["webSiteleri"]
            if urlparse(adres).scheme in ("http", "https")
        })

        if not adresler:
            eksik += 1

        rapor.append({
            "id": kurum.get("id", ""),
            "ad": kurum.get("ad", ""),
            "il": kurum.get("il", ""),
            "yokKodu": kurum.get("yokKodu", ""),
            "kaynakKartEslesmesi": bool(eslesen),
            "adayWebSiteleri": adresler,
            "kampusBilgisiDogrulandi": False
        })

    ONIZLEME.mkdir(parents=True, exist_ok=True)

    with CIKTI.open("w", encoding="utf-8") as dosya:
        json.dump(
            {
                "toplamKurum": len(mevcut),
                "webAdresiBulunamayan": eksik,
                "kurumlar": rapor
            },
            dosya,
            ensure_ascii=False,
            indent=2
        )

    print("=" * 50)
    print("KAMPUSBUL - KAMPUS KAYNAK RAPORU")
    print("=" * 50)
    print("Toplam kurum:", len(mevcut))
    print("Web adresi bulunamayan:", eksik)
    print("Rapor:", CIKTI)
    print("Uygulama dosyalari degistirilmedi.")


if __name__ == "__main__":
    main()
