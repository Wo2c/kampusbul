
import argparse
import hashlib
import json
import re
import shutil
import unicodedata

from pathlib import Path
from collections import defaultdict

PROJE = Path(__file__).resolve().parent.parent
ARACLAR = Path(__file__).resolve().parent

ASSETS = PROJE / "app" / "src" / "main" / "assets"
KAYNAKLAR = ASSETS / "veri_kaynaklari"

TABLOLAR = [
    ARACLAR / "tablo-3.xls",
    ARACLAR / "tablo-4.xls"
]

CIKTI = ARACLAR / "okul_katalog.json"


def anahtar(metin):
    metin = str(metin).upper().replace("İ", "I")
    metin = unicodedata.normalize("NFKD", metin)

    metin = "".join(
        harf for harf in metin
        if not unicodedata.combining(harf)
    )

    return re.sub(r"[^A-Z0-9]+", " ", metin).strip()


def kurum_adi(baslik):
    ad = re.sub(
        r"\s*\((?:Devlet|Vakıf) Üniversitesi\)\s*$",
        "",
        baslik,
        flags=re.I
    )

    ad = re.sub(r"\s*\([^)]*\)\s*$", "", ad)
    return ad.strip()


def kurum_basligi_mi(ad):
    metin = anahtar(ad)

    return (
        "DEVLET UNIVERSITESI" in metin
        or "VAKIF UNIVERSITESI" in metin
        or "UNIVERSITESI" in metin
        or "YUKSEK TEKNOLOJI ENSTITUSU" in metin
    )


def program_kodu_mu(deger):
    if isinstance(deger, (int, float)):
        return deger > 1000000 and float(deger).is_integer()

    metin = str(deger).strip()

    return metin.isdigit() and len(metin) >= 7


def bolum_adi(ad):
    ad = " ".join(str(ad).split())

    ekler = (
        r"Burslu|Ücretli|%\s*\d+\s*İndirimli|"
        r"KKTC Uyruklu|İngilizce|Almanca|"
        r"Fransızca|Arapça|Rusça|"
        r"İkinci Öğretim|İ\.Ö\.|İÖ"
    )

    while True:
        yeni = re.sub(
            r"\s*\((?:" + ekler + r")\)\s*$",
            "",
            ad,
            flags=re.I
        )

        if yeni == ad:
            break

        ad = yeni.strip()

    return ad


def verileri_hazirla():
    try:
        import xlrd
    except ImportError:
        raise SystemExit(
            "Eksik kütüphane: py -m pip install xlrd"
        )

    universite_dosyasi = ASSETS / "universiteler.txt"

    if not universite_dosyasi.exists():
        raise SystemExit("universiteler.txt bulunamadı.")

    mevcut_universiteler = [
        satir.strip()
        for satir in universite_dosyasi.read_text(
            encoding="utf-8-sig"
        ).splitlines()
        if satir.strip()
    ]

    ad_haritasi = {
        anahtar(ad): ad
        for ad in mevcut_universiteler
    }

    okullar = defaultdict(lambda: defaultdict(set))
    program_sayisi = 0

    for dosya in TABLOLAR:
        if not dosya.exists():
            raise SystemExit(
                "Excel dosyası bulunamadı: " + dosya.name
            )

        print("Okunuyor:", dosya.name)

        kitap = xlrd.open_workbook(
            str(dosya),
            on_demand=True
        )

        sayfa = kitap.sheet_by_index(0)

        universite = None
        fakulte = None

        for satir in range(3, sayfa.nrows):
            kod = sayfa.cell_value(satir, 0)

            baslik = str(
                sayfa.cell_value(satir, 1)
            ).strip()

            if not baslik:
                continue

            if program_kodu_mu(kod):
                if universite and fakulte:
                    bolum = bolum_adi(baslik)

                    if bolum:
                        okullar[universite][fakulte].add(bolum)
                        program_sayisi += 1

            elif kurum_basligi_mi(baslik):
                sade = kurum_adi(baslik)

                universite = ad_haritasi.get(
                    anahtar(sade),
                    sade
                )

                fakulte = None

            else:
                fakulte = " ".join(baslik.split())

        kitap.release_resources()

    # Mevcut kampüs kayıtlarını mümkünse ilişkilendir.
    kampusler = defaultdict(set)
    kampus_dosyasi = KAYNAKLAR / "kampusler.json"

    if kampus_dosyasi.exists():
        veri = json.loads(
            kampus_dosyasi.read_text(
                encoding="utf-8-sig"
            )
        )

        for kayit in veri.get("kampusler", []):
            if not isinstance(kayit, dict):
                continue

            okul = (
                kayit.get("universite")
                or kayit.get("universiteAdi")
                or kayit.get("universite_ad")
            )

            kampus = kayit.get("ad")

            if (
                isinstance(okul, str)
                and isinstance(kampus, str)
                and okul.strip()
                and kampus.strip()
            ):
                kampusler[anahtar(okul)].add(
                    kampus.strip()
                )

    belgeler = {}

    for okul, fakulteler in okullar.items():
        belge_id = re.sub(
            r"[^a-z0-9]+",
            "-",
            anahtar(okul).lower()
        ).strip("-")

        bolumler = {
            fakulte: sorted(liste, key=anahtar)
            for fakulte, liste in fakulteler.items()
        }

        belge = {
            "ad": okul,
            "kampusler": sorted(
                kampusler.get(anahtar(okul), set()),
                key=anahtar
            ),
            "fakulteler": sorted(
                fakulteler,
                key=anahtar
            ),
            "kampusFakulteleri": {},
            "bolumler": bolumler,
            "kaynak": "OSYM Tablo-3 ve Tablo-4"
        }

        boyut = len(
            json.dumps(
                belge,
                ensure_ascii=False
            ).encode("utf-8")
        )

        if boyut > 900000:
            raise SystemExit(
                "Firestore belge sınırına yakın: " + okul
            )

        if (
            belge_id in belgeler
            and belgeler[belge_id]["ad"] != okul
        ):
            raise SystemExit(
                "Belge kimliği çakışması: " + belge_id
            )

        belgeler[belge_id] = belge

    # Fakülte ve bölüm JSON dosyalarını oluştur.
    KAYNAKLAR.mkdir(
        parents=True,
        exist_ok=True
    )

    fakulte_kayitlari = []
    bolum_kayitlari = []

    for belge in belgeler.values():
        okul = belge["ad"]

        for fakulte, bolumler in belge["bolumler"].items():

            f_id = "f_" + hashlib.sha256(
                (okul + "|" + fakulte).encode("utf-8")
            ).hexdigest()[:20]

            fakulte_kayitlari.append({
                "id": f_id,
                "ad": fakulte,
                "universite": okul
            })

            for bolum in bolumler:
                b_id = "b_" + hashlib.sha256(
                    (
                        okul + "|" +
                        fakulte + "|" +
                        bolum
                    ).encode("utf-8")
                ).hexdigest()[:20]

                bolum_kayitlari.append({
                    "id": b_id,
                    "ad": bolum,
                    "universite": okul,
                    "fakulte": fakulte
                })

    for yol, alan, liste in [
        (
            KAYNAKLAR / "fakulteler.json",
            "fakulteler",
            fakulte_kayitlari
        ),
        (
            KAYNAKLAR / "bolumler.json",
            "bolumler",
            bolum_kayitlari
        )
    ]:
        if yol.exists():
            shutil.copy2(
                yol,
                yol.with_suffix(".json.bak")
            )

        yol.write_text(
            json.dumps(
                {alan: liste},
                ensure_ascii=False,
                indent=2
            ),
            encoding="utf-8"
        )

    CIKTI.write_text(
        json.dumps(
            belgeler,
            ensure_ascii=False,
            indent=2
        ),
        encoding="utf-8"
    )

    print("\n=== KAMPUSBUL VERI RAPORU ===")
    print("Üniversite/kurum:", len(belgeler))
    print("Fakülte/yüksekokul:", len(fakulte_kayitlari))
    print("Bölüm eşleşmesi:", len(bolum_kayitlari))
    print("İşlenen program:", program_sayisi)
    print("Katalog hazır:", CIKTI)
    print("Firebase henüz değiştirilmedi.")

    return belgeler


def firebase_yukle(belgeler, anahtar_dosyasi):
    try:
        import firebase_admin
        from firebase_admin import credentials, firestore
    except ImportError:
        raise SystemExit(
            "Eksik kütüphane: py -m pip install firebase-admin"
        )

    yol = Path(anahtar_dosyasi).expanduser()

    if not yol.is_file():
        raise SystemExit(
            "Firebase yönetici anahtarı bulunamadı."
        )

    firebase_admin.initialize_app(
        credentials.Certificate(str(yol))
    )

    db = firestore.client()

    for sira, (kimlik, veri) in enumerate(
        belgeler.items(),
        start=1
    ):
        db.collection("okulKatalog").document(
            kimlik
        ).set(veri)

        if sira % 25 == 0 or sira == len(belgeler):
            print(
                f"Firebase: {sira}/{len(belgeler)} kayıt"
            )

    print("Firebase veri aktarımı tamamlandı.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()

    parser.add_argument(
        "--yukle",
        action="store_true"
    )

    parser.add_argument(
        "--anahtar"
    )

    args = parser.parse_args()

    belgeler = verileri_hazirla()

    if args.yukle:
        if not args.anahtar:
            parser.error(
                "--yukle için --anahtar gerekli"
            )

        firebase_yukle(
            belgeler,
            args.anahtar
        )
