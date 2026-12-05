
import json
import re
import unicodedata

from html.parser import HTMLParser
from pathlib import Path
from urllib.request import Request, urlopen

KOK = Path(__file__).resolve().parent.parent
VERI = KOK / "veri_araclari"

KATALOG = VERI / "okul_katalog.json"

MEVCUT = (
    KOK / "app/src/main/assets/veri_kaynaklari/kampusler.json"
)

KAYNAK_KOPYA = VERI / "kampus_ek_kaynak.html"
RAPOR = VERI / "kampus_ek_adaylari.json"

URL = "https://www.eyurtlar.com/universiteler"


def temiz(metin):
    metin = str(metin).replace("İ", "I").replace("ı", "i")

    metin = unicodedata.normalize("NFKD", metin)

    metin = "".join(
        x for x in metin
        if not unicodedata.combining(x)
    )

    return re.sub(
        r"[^a-z0-9]+",
        " ",
        metin.lower()
    ).strip()


def kampus_anahtari(ad):
    return re.sub(
        r"\b(ana|kampusu|kampus|yerleskesi|yerleske|"
        r"kulliyesi|kulliye|campus)\b",
        "",
        temiz(ad)
    ).strip()


class BaglantiOkuyucu(HTMLParser):

    def __init__(self):
        super().__init__(convert_charrefs=True)

        self.metin = None
        self.baglantilar = []

    def handle_starttag(self, etiket, ozellikler):
        if etiket == "a":
            self.metin = []

    def handle_data(self, veri):
        if self.metin is not None:
            self.metin.append(veri)

    def handle_endtag(self, etiket):
        if etiket == "a" and self.metin is not None:

            ad = " ".join(
                " ".join(self.metin).split()
            )

            if ad:
                self.baglantilar.append(ad)

            self.metin = None


def kaynagi_oku():

    if KAYNAK_KOPYA.exists():
        return KAYNAK_KOPYA.read_text(
            encoding="utf-8"
        )

    print(
        "Tek sayfalık kampüs listesi indiriliyor...",
        flush=True
    )

    request = Request(
        URL,
        headers={
            "User-Agent": "Mozilla/5.0 KampusBulCatalog/1.0"
        }
    )

    with urlopen(request, timeout=15) as cevap:
        html = cevap.read().decode("utf-8")

    KAYNAK_KOPYA.write_text(
        html,
        encoding="utf-8"
    )

    return html


def main():

    if not KATALOG.exists():
        raise SystemExit(
            "okul_katalog.json bulunamadı."
        )

    katalog = json.loads(
        KATALOG.read_text(encoding="utf-8-sig")
    )

    okullar = {
        temiz(v["ad"]): v["ad"]
        for v in katalog.values()
        if isinstance(v, dict) and v.get("ad")
    }

    eski = {
        ad: set()
        for ad in okullar
    }

    # Katalogdaki mevcut kampüsleri oku.
    for v in katalog.values():

        if not isinstance(v, dict) or not v.get("ad"):
            continue

        okul = temiz(v["ad"])

        for ad in v.get("kampusler", []):
            if isinstance(ad, str):
                eski[okul].add(
                    kampus_anahtari(ad)
                )

    # Önceki toplu aktarımdaki 60 kampüsü de oku.
    if MEVCUT.exists():

        icerik = json.loads(
            MEVCUT.read_text(encoding="utf-8-sig")
        )

        for satir in icerik.get("kampusler", []):

            if not isinstance(satir, dict):
                continue

            okul = temiz(
                satir.get("universite", "")
            )

            if okul in eski:
                eski[okul].add(
                    kampus_anahtari(
                        satir.get("ad", "")
                    )
                )

    try:
        html = kaynagi_oku()

    except Exception as e:
        raise SystemExit(
            f"Liste indirilemedi: {e}"
        )

    parser = BaglantiOkuyucu()
    parser.feed(html)

    adaylar = {}

    for baglanti in parser.baglantilar:

        eslesme = re.match(
            r"^(.*?)\s*\((.*)\)\s*(.*?)$",
            baglanti
        )

        if not eslesme:
            continue

        okul, kampus, dis = [
            v.strip()
            for v in eslesme.groups()
        ]

        okul_anahtari = temiz(okul)

        if okul_anahtari not in okullar:
            continue

        # Yalnızca kampüs/yerleşke isimleri.
        if not re.search(
            r"\b(kampus\w*|yerleske\w*|"
            r"kulliye\w*|campus\w*)\b",
            temiz(kampus + " " + dis)
        ):
            continue

        # Örnek: (Maçka) Yerleşkesi
        if (
            re.search(
                r"\b(kampus\w*|yerleske\w*|"
                r"kulliye\w*|campus\w*)\b",
                temiz(dis)
            )
            and not re.search(
                r"\b(kampus\w*|yerleske\w*|"
                r"kulliye\w*|campus\w*)\b",
                temiz(kampus)
            )
        ):
            kampus = kampus + " " + dis

        # Örnek: Tınaztepe Kampüsü - Buca
        # İlçe bilgisini kampüs adından ayır.
        kampus = re.sub(
            r"(?i)\b(kampüsü|kampüs|yerleşkesi|"
            r"yerleşke|külliyesi|külliye|campus)"
            r"\s*[-–/]\s*.+$",
            r"\1",
            kampus
        ).strip()

        anahtar = kampus_anahtari(kampus)

        if (
            len(anahtar) < 3
            or len(kampus) > 110
            or anahtar in eski[okul_anahtari]
        ):
            continue

        adaylar.setdefault(
            okullar[okul_anahtari],
            {}
        )[anahtar] = kampus

    rapor = {
        "kaynak": URL,
        "durum": (
            "Yalnızca aday; resmî kaynaklardan "
            "kontrol edilmeli"
        ),
        "aday_universite": len(adaylar),
        "aday_kampus": sum(
            len(v)
            for v in adaylar.values()
        ),
        "adaylar": {
            k: sorted(v.values())
            for k, v in sorted(adaylar.items())
        }
    }

    RAPOR.write_text(
        json.dumps(
            rapor,
            ensure_ascii=False,
            indent=2
        ),
        encoding="utf-8"
    )

    print(
        "İncelenen bağlantı:",
        len(parser.baglantilar)
    )

    print(
        "Yeni kampüs adayı bulunan üniversite:",
        rapor["aday_universite"]
    )

    print(
        "Yeni kampüs adayı:",
        rapor["aday_kampus"]
    )

    print("Rapor:", RAPOR)
    print("Firebase DEĞİŞTİRİLMEDİ.")


if __name__ == "__main__":
    main()
