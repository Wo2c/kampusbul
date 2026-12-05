
import argparse
import json
import re
from pathlib import Path

from kampus_aktar import norm, firebase_yukle

ROOT = Path(__file__).resolve().parent.parent
VERI = ROOT / "veri_araclari"

KATALOG = VERI / "okul_katalog.json"
KAYNAK = VERI / "kampus_ek_adaylari.json"
ONIZLEME = VERI / "kampus_ek_aktar_onizleme.json"

YEREL = (
    ROOT
    / "app/src/main/assets/veri_kaynaklari/kampusler.json"
)

# Belirsiz, tekrarlanan veya ayrıca
# kontrol edilmesi gereken kampüs adayları.
BEKLET = {
    ("ANKARA ÜNİVERSİTESİ",
     "Gölbaşı Kampüsü"),

    ("ABDULLAH GÜL ÜNİVERSİTESİ",
     "Mimar Sinan Kampüsü"),

    ("ALANYA ÜNİVERSİTESİ",
     "Cikcilli / Alanya Kampüsü"),

    ("BURDUR MEHMET AKİF ERSOY ÜNİVERSİTESİ",
     "Şehir - Eğitim Yerleşkesi"),

    ("ERZİNCAN BİNALİ YILDIRIM ÜNİVERSİTESİ",
     "Şehir - Hukuk Yerleşkesi"),

    ("GAZİANTEP ÜNİVERSİTESİ",
     "Şehitkamil Ana Kampüs"),

    ("KIRKLARELİ ÜNİVERSİTESİ",
     "Rektörlük Şehir Yerleşkesi"),

    ("KÜTAHYA DUMLUPINAR ÜNİVERSİTESİ",
     "Germiyan Şehir Yerleşkesi"),

    ("UŞAK ÜNİVERSİTESİ",
     "Şehir Yerleşkesi"),

    ("DOKUZ EYLÜL ÜNİVERSİTESİ",
     "Balçova - Tıp Kampüsü"),
}

# Kaynağı kontrol edilerek düzenlenmiş adlar.
DUZELT = {
    ("ORTA DOĞU TEKNİK ÜNİVERSİTESİ",
     "Çankaya Yerleşkesi"):
        "ODTÜ Kampüsü",

    ("YILDIZ TEKNİK ÜNİVERSİTESİ",
     "Beşiktaş - Yıldız Kampüsü"):
        "Yıldız Kampüsü",

    ("GİRESUN ÜNİVERSİTESİ",
     "Güre Şehir Yerleşkesi"):
        "Güre Yerleşkesi",

    ("IĞDIR ÜNİVERSİTESİ",
     "Karaağaç Şehir Yerleşkesi"):
        "Karaağaç Yerleşkesi",

    ("DOKUZ EYLÜL ÜNİVERSİTESİ",
     "İnciraltı Sağlık Yerleşkesi"):
        "15 Temmuz Sağlık Yerleşkesi",

    ("BOĞAZİÇİ ÜNİVERSİTESİ",
     "Kuzey Kampüs"):
        "Kuzey Kampüsü",

    ("ÜSKÜDAR ÜNİVERSİTESİ",
     "Güney Yerleşke"):
        "Güney Yerleşkesi",

    ("ÜSKÜDAR ÜNİVERSİTESİ",
     "Merkez Yerleşke"):
        "Merkez Yerleşkesi",
}


def oku(dosya):
    if not dosya.exists():
        raise SystemExit(
            f"Dosya bulunamadı: {dosya}"
        )

    return json.loads(
        dosya.read_text(encoding="utf-8-sig")
    )


def anahtar(ad):
    # Kampüs / yerleşke gibi farklı
    # son eklerle oluşan tekrarları azaltır.
    kelimeler = norm(ad).split()

    gereksiz = {
        "ana",
        "kampus",
        "kampusu",
        "yerleske",
        "yerleskesi",
        "kulliye",
        "kulliyesi",
        "campus"
    }

    return " ".join(
        k for k in kelimeler
        if k not in gereksiz
    )


def main():
    parser = argparse.ArgumentParser()

    parser.add_argument(
        "--yukle",
        action="store_true"
    )

    args = parser.parse_args()

    katalog = oku(KATALOG)
    veri = oku(KAYNAK)

    if not isinstance(veri.get("adaylar"), dict):
        raise SystemExit(
            "Kampüs aday dosyasının biçimi hatalı."
        )

    okul_index = {
        norm(kayit["ad"]): (uid, kayit)
        for uid, kayit in katalog.items()
        if isinstance(kayit, dict)
        and kayit.get("ad")
    }

    beklet_index = {
        (norm(okul), norm(kampus))
        for okul, kampus in BEKLET
    }

    duzelt_index = {
        (norm(okul), norm(kampus)): yeni
        for (okul, kampus), yeni
        in DUZELT.items()
    }

    yerel = oku(YEREL)

    mevcut = {}

    # Katalogdaki kayıtlı kampüsler.
    for kayit in katalog.values():

        if not isinstance(kayit, dict):
            continue

        okul = norm(kayit.get("ad", ""))

        mevcut.setdefault(okul, set())

        for kampus in kayit.get("kampusler", []):
            if isinstance(kampus, str):
                mevcut[okul].add(
                    anahtar(kampus)
                )

    # Önceki Firebase aktarımında
    # yerel dosyaya eklenen kampüsler.
    for satir in yerel.get("kampusler", []):

        if not isinstance(satir, dict):
            continue

        okul = norm(
            satir.get("universite", "")
        )

        kampus = satir.get("ad", "")

        if okul in okul_index and kampus:
            mevcut.setdefault(
                okul, set()
            ).add(anahtar(kampus))

    oneriler = {}
    bekleyenler = []
    tekrar = 0

    for okul, kampus_listesi in veri["adaylar"].items():

        okul_kodu = norm(okul)

        if okul_kodu not in okul_index:
            bekleyenler.append(
                f"{okul}: katalogda bulunamadı"
            )
            continue

        uid, kayit = okul_index[okul_kodu]

        if not isinstance(kampus_listesi, list):
            continue

        yeni_kampusler = {}

        for ham_ad in kampus_listesi:

            if not isinstance(ham_ad, str):
                continue

            kontrol = (
                okul_kodu,
                norm(ham_ad)
            )

            if kontrol in beklet_index:
                bekleyenler.append(
                    f"{okul}: {ham_ad}"
                )
                continue

            ad = duzelt_index.get(
                kontrol,
                ham_ad.strip()
            )

            if (
                len(ad) < 3
                or len(ad) > 120
                or re.search(r"\b\d{5}\b", ad)
            ):
                bekleyenler.append(
                    f"{okul}: {ham_ad}"
                )
                continue

            kisa = anahtar(ad)

            if not kisa:
                continue

            if kisa in mevcut[okul_kodu]:
                tekrar += 1
                continue

            yeni_kampusler[kisa] = ad

        if yeni_kampusler:
            oneriler[uid] = {
                "universite": kayit["ad"],
                "kampusler": sorted(
                    yeni_kampusler.values(),
                    key=norm
                )
            }

    rapor = {
        "durum": "Önizleme",
        "aciklama": (
            "Kampüs adları üçüncü taraf listeden "
            "gelmektedir. Tamamı resmî olarak "
            "doğrulanmış değildir."
        ),
        "universite_sayisi": len(oneriler),
        "kampus_sayisi": sum(
            len(v["kampusler"])
            for v in oneriler.values()
        ),
        "mevcut_tekrar": tekrar,
        "bekletilenler": bekleyenler,
        "oneriler": {
            kayit["universite"]: kayit["kampusler"]
            for kayit in oneriler.values()
        }
    }

    ONIZLEME.write_text(
        json.dumps(
            rapor,
            ensure_ascii=False,
            indent=2
        ),
        encoding="utf-8"
    )

    print(
        "Yeni kampüs eklenecek üniversite:",
        rapor["universite_sayisi"]
    )

    print(
        "Yeni kampüs adayı:",
        rapor["kampus_sayisi"]
    )

    print(
        "Zaten kayıtlı olan:",
        tekrar
    )

    print(
        "Bekletilen kayıt:",
        len(bekleyenler)
    )

    print(
        "Önizleme:",
        ONIZLEME
    )

    if args.yukle:

        if not oneriler:
            raise SystemExit(
                "Aktarılacak yeni kampüs bulunamadı."
            )

        print(
            "Firebase kayıtları kontrol ediliyor...",
            flush=True
        )

        # Önceki başarılı aktarımdaki
        # yedekleme ve birleştirme sistemi.
        firebase_yukle(oneriler)

    else:
        print(
            "Firebase DEĞİŞTİRİLMEDİ."
        )


if __name__ == "__main__":
    main()
