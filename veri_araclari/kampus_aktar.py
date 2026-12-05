
import argparse
import hashlib
import json
import re
import shutil
import unicodedata

from datetime import datetime
from pathlib import Path

BASE = Path(__file__).resolve().parent.parent
VERI = BASE / "veri_araclari"

KATALOG = VERI / "okul_katalog.json"
ADAYLAR = VERI / "kampus_adres_adaylari.json"

KAMPUS_DOSYASI = (
    BASE
    / "app/src/main/assets/veri_kaynaklari/kampusler.json"
)

ONIZLEME = VERI / "kampus_aktar_onizleme.json"

ANAHTAR = (
    Path.home()
    / "Documents/KampusBul-Gizli/firebase-admin.json"
)

KAYNAK = "2025 universite adres listesi"

DUZELTMELER = {
    "AFYON KOCATEPE ÜNİVERSİTESİ":
        "Ahmet Necdet Sezer Kampüsü",

    "DÜZCE ÜNİVERSİTESİ":
        "Beçi Kampüsü",

    "HATAY MUSTAFA KEMAL ÜNİVERSİTESİ":
        "Tayfur Sökmen Kampüsü",

    "MARMARA ÜNİVERSİTESİ":
        "Göztepe Kampüsü",

    "TRAKYA ÜNİVERSİTESİ":
        "Balkan Yerleşkesi",

    "YALOVA ÜNİVERSİTESİ":
        "Merkez Kampüsü",

    "İSTANBUL TEKNİK ÜNİVERSİTESİ":
        "Ayazağa Yerleşkesi",
}

# 58140 bir posta kodu; kampüs adı değil.
ATLANACAKLAR = {
    "SİVAS CUMHURİYET ÜNİVERSİTESİ"
}


def norm(deger):
    yazi = str(deger)
    yazi = yazi.replace("İ", "I").replace("ı", "i")
    yazi = unicodedata.normalize("NFKD", yazi)

    yazi = "".join(
        h for h in yazi
        if not unicodedata.combining(h)
    )

    return re.sub(
        r"[^a-z0-9]+",
        " ",
        yazi.lower()
    ).strip()


def oku(dosya):
    return json.loads(
        dosya.read_text(encoding="utf-8-sig")
    )


def yaz(dosya, veri):
    dosya.parent.mkdir(
        parents=True,
        exist_ok=True
    )

    dosya.write_text(
        json.dumps(
            veri,
            ensure_ascii=False,
            indent=2
        ),
        encoding="utf-8"
    )


def adaylari_hazirla(katalog, rapor):

    okul_index = {
        norm(kayit["ad"]): (kimlik, kayit["ad"])
        for kimlik, kayit in katalog.items()
        if isinstance(kayit, dict) and kayit.get("ad")
    }

    duzelt = {
        norm(ad): temiz
        for ad, temiz in DUZELTMELER.items()
    }

    atla = {
        norm(ad)
        for ad in ATLANACAKLAR
    }

    sonuc = {}
    atlanan = []

    for okul, liste in rapor.get("adaylar", {}).items():

        okul_anahtari = norm(okul)

        if okul_anahtari in atla:
            atlanan.append(
                okul + ": hatalı kampüs adı"
            )
            continue

        if okul_anahtari not in okul_index:
            atlanan.append(
                okul + ": katalogda bulunamadı"
            )
            continue

        if not isinstance(liste, list):
            atlanan.append(
                okul + ": liste biçimi hatalı"
            )
            continue

        kimlik, tam_ad = okul_index[okul_anahtari]

        isimler = {}

        for aday in liste:

            if isinstance(aday, str):
                ad = aday.strip()

            elif isinstance(aday, dict):
                ad = str(
                    aday.get("ad", "")
                ).strip()

            else:
                continue

            ad = duzelt.get(
                okul_anahtari,
                ad
            )

            if (
                not 2 <= len(ad) <= 120
                or re.search(r"\b\d{5}\b", ad)
            ):
                atlanan.append(
                    okul + ": " + ad
                )
                continue

            isimler[norm(ad)] = ad

        if isimler:
            sonuc[kimlik] = {
                "universite": tam_ad,
                "kampusler": list(isimler.values())
            }

    return sonuc, atlanan


def birlestir(eski, yeni):

    if (
        not isinstance(eski, list)
        or not all(isinstance(v, str) for v in eski)
    ):
        raise ValueError(
            "Mevcut kampüs alanı metin listesi değil."
        )

    sonuc = {
        norm(ad): ad
        for ad in eski
    }

    for ad in yeni:
        sonuc.setdefault(
            norm(ad),
            ad
        )

    return sorted(
        sonuc.values(),
        key=norm
    )


def yerel_dosyaya_ekle(oneriler):

    if KAMPUS_DOSYASI.is_file():
        veri = oku(KAMPUS_DOSYASI)
    else:
        veri = {"kampusler": []}

    if (
        not isinstance(veri, dict)
        or not isinstance(veri.get("kampusler"), list)
    ):
        raise SystemExit(
            "Yerel kampusler.json biçimi geçersiz."
        )

    satirlar = veri["kampusler"]

    mevcut = {
        (
            norm(satir.get("universite", "")),
            norm(satir.get("ad", ""))
        )
        for satir in satirlar
        if isinstance(satir, dict)
    }

    eklenen = 0

    for kayit in oneriler.values():

        okul = kayit["universite"]

        for ad in kayit["kampusler"]:

            anahtar = (
                norm(okul),
                norm(ad)
            )

            if anahtar in mevcut:
                continue

            kimlik = hashlib.sha256(
                "|".join(anahtar).encode("utf-8")
            ).hexdigest()[:16]

            satirlar.append({
                "id": "adres-" + kimlik,
                "universite": okul,
                "ad": ad,
                "kaynak": KAYNAK
            })

            mevcut.add(anahtar)
            eklenen += 1

    if KAMPUS_DOSYASI.exists():

        zaman = datetime.now().strftime(
            "%Y%m%d_%H%M%S"
        )

        yedek = (
            VERI
            / f"kampusler_yerel_yedek_{zaman}.json"
        )

        shutil.copy2(
            KAMPUS_DOSYASI,
            yedek
        )

        print(
            "Yerel dosya yedeği:",
            yedek
        )

    yaz(
        KAMPUS_DOSYASI,
        veri
    )

    print(
        "Yerel kampüs dosyasına eklenen:",
        eklenen
    )


def firebase_yukle(oneriler):

    if not ANAHTAR.is_file():
        raise SystemExit(
            "Firebase yönetici anahtarı bulunamadı."
        )

    # Yerel dosyanın biçimi bozuksa
    # Firebase'i değiştirmeden dur.
    if KAMPUS_DOSYASI.exists():

        yerel = oku(KAMPUS_DOSYASI)

        if (
            not isinstance(yerel, dict)
            or not isinstance(
                yerel.get("kampusler"),
                list
            )
        ):
            raise SystemExit(
                "Yerel kampüs dosyası hatalı. "
                "Firebase değiştirilmedi."
            )

    import firebase_admin

    from firebase_admin import (
        credentials,
        firestore
    )

    try:
        firebase_admin.get_app()

    except ValueError:
        firebase_admin.initialize_app(
            credentials.Certificate(
                str(ANAHTAR)
            )
        )

    db = firestore.client()

    guncellemeler = []
    yedek = {}

    # Önce bütün Firestore belgelerini
    # kontrol et ve mevcut listeleri oku.
    for kimlik, kayit in oneriler.items():

        ref = db.collection(
            "okulKatalog"
        ).document(kimlik)

        belge = ref.get()

        if not belge.exists:
            raise SystemExit(
                f"Firebase kaydı eksik: {kimlik}. "
                "Hiçbir kayıt değiştirilmedi."
            )

        if norm(belge.get("ad")) != norm(
            kayit["universite"]
        ):
            raise SystemExit(
                f"Üniversite adı uyuşmuyor: {kimlik}. "
                "Hiçbir kayıt değiştirilmedi."
            )

        eski = belge.get("kampusler") or []

        yeni = birlestir(
            eski,
            kayit["kampusler"]
        )

        yedek[kimlik] = {
            "universite": kayit["universite"],
            "kampusler": eski
        }

        if yeni != eski:
            guncellemeler.append(
                (ref, yeni)
            )

    zaman = datetime.now().strftime(
        "%Y%m%d_%H%M%S"
    )

    yedek_dosya = (
        VERI
        / f"kampus_firestore_yedek_{zaman}.json"
    )

    # Yazmadan önce eski değerleri sakla.
    yaz(
        yedek_dosya,
        yedek
    )

    print(
        "Firebase yedeği oluşturuldu:",
        yedek_dosya
    )

    # Yalnızca kampusler alanını güncelle.
    # Fakülte, bölüm ve diğer alanlar korunur.
    if guncellemeler:

        batch = db.batch()

        for ref, yeni in guncellemeler:
            batch.update(
                ref,
                {"kampusler": yeni}
            )

        batch.commit()

    print(
        "Firebase'de güncellenen üniversite:",
        len(guncellemeler)
    )

    # İleride ÖSYM kataloğu tekrar
    # oluşturulursa kampüsler kaybolmasın.
    yerel_dosyaya_ekle(
        oneriler
    )

    print(
        "Toplu aktarım tamamlandı."
    )


def main():

    parser = argparse.ArgumentParser()

    parser.add_argument(
        "--yukle",
        action="store_true",
        help="Firebase'e ve yerel dosyaya aktar"
    )

    args = parser.parse_args()

    if not KATALOG.is_file():
        raise SystemExit(
            "okul_katalog.json bulunamadı."
        )

    if not ADAYLAR.is_file():
        raise SystemExit(
            "kampus_adres_adaylari.json bulunamadı."
        )

    katalog = oku(KATALOG)
    rapor = oku(ADAYLAR)

    oneriler, atlanan = adaylari_hazirla(
        katalog,
        rapor
    )

    toplam = sum(
        len(kayit["kampusler"])
        for kayit in oneriler.values()
    )

    onizleme = {
        "durum": "Kontrol bekliyor",
        "not": (
            "Adres kayıtlarından çıkarılan "
            "kampüs adaylarıdır. Tamamı tek tek "
            "resmi kaynaklarla doğrulanmamıştır."
        ),
        "universite_sayisi": len(oneriler),
        "kampus_sayisi": toplam,
        "atlananlar": atlanan,
        "oneriler": {
            kayit["universite"]: kayit["kampusler"]
            for kayit in oneriler.values()
        }
    }

    yaz(
        ONIZLEME,
        onizleme
    )

    print(
        "Aktarıma aday üniversite:",
        len(oneriler)
    )

    print(
        "Aktarıma aday kampüs:",
        toplam
    )

    print(
        "Atlanan kayıt:",
        len(atlanan)
    )

    for satir in atlanan:
        print(
            "ATLANDI:",
            satir
        )

    print(
        "Önizleme dosyası:",
        ONIZLEME
    )

    if args.yukle:

        firebase_yukle(
            oneriler
        )

    else:

        print(
            "Firebase DEĞİŞTİRİLMEDİ."
        )

        print(
            "Önizlemeyi kontrol etmeden "
            "--yukle çalıştırmayın."
        )


if __name__ == "__main__":
    main()
