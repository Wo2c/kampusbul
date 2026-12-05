import argparse
import hashlib
import json
import shutil
import unicodedata
from datetime import datetime
from pathlib import Path

# Üniversitelerin resmî sayfalarından
# derlenen kampüs / yerleşke kayıtları.
# Her satır: ÜNİVERSİTE|KAMPÜS;KAMPÜS;...

DATA = """
ADANA ALPARSLAN TÜRKEŞ BİLİM VE TEKNOLOJİ ÜNİVERSİTESİ|Sarıçam Yerleşkesi
ADIYAMAN ÜNİVERSİTESİ|Merkez Yerleşkesi
AFYONKARAHİSAR SAĞLIK BİLİMLERİ ÜNİVERSİTESİ|Zafer Sağlık Külliyesi
AKDENİZ ÜNİVERSİTESİ|Merkez Yerleşke
AKSARAY ÜNİVERSİTESİ|Merkez Yerleşkesi
ANKARA SOSYAL BİLİMLER ÜNİVERSİTESİ|Ulus Yerleşkesi;KKTC Yerleşkesi
ARTVİN ÇORUH ÜNİVERSİTESİ|Merkez Yerleşkesi;Seyitler Yerleşkesi;Arhavi Yerleşkesi;Hopa Yerleşkesi
ATATÜRK ÜNİVERSİTESİ|Merkez Yerleşkesi
AYDIN ADNAN MENDERES ÜNİVERSİTESİ|Merkez Yerleşkesi;Güney Yerleşkesi;Batı Yerleşkesi;Doğu Yerleşkesi;Sümer Yerleşkesi;Didim-Akbük Yerleşkesi;Süleyman Pekgüzel Yerleşkesi;Muzaffer Özuysal Yerleşkesi
BARTIN ÜNİVERSİTESİ|Kutlubey Yerleşkesi;Ağdacı Yerleşkesi
BAYBURT ÜNİVERSİTESİ|Dede Korkut Külliyesi;Demirözü Külliyesi
BİLECİK ŞEYH EDEBALİ ÜNİVERSİTESİ|Gülümbe Yerleşkesi
FIRAT ÜNİVERSİTESİ|Mühendislik Kampüsü;Rektörlük Kampüsü
GALATASARAY ÜNİVERSİTESİ|Ortaköy Yerleşkesi
GEBZE TEKNİK ÜNİVERSİTESİ|Çayırova Yerleşkesi
GÜMÜŞHANE ÜNİVERSİTESİ|Gümüşhanevi Yerleşkesi
İHSAN DOĞRAMACI BİLKENT ÜNİVERSİTESİ|Merkez Kampüs;Doğu Kampüs
İNÖNÜ ÜNİVERSİTESİ|Merkez Kampüsü
İSTANBUL ATLAS ÜNİVERSİTESİ|Atlas Vadi Kampüsü
İSTANBUL MEDENİYET ÜNİVERSİTESİ|Kuzey Yerleşkesi;Güney Yerleşkesi
İZMİR EKONOMİ ÜNİVERSİTESİ|Balçova Kampüsü
İZMİR YÜKSEK TEKNOLOJİ ENSTİTÜSÜ|Gülbahçe Kampüsü
KARADENİZ TEKNİK ÜNİVERSİTESİ|Kanuni Kampüsü
KIRIKKALE ÜNİVERSİTESİ|Merkez Yerleşkesi
KIRŞEHİR AHİ EVRAN ÜNİVERSİTESİ|Bağbaşı Yerleşkesi;Cacabey Yerleşkesi;Kaman Yerleşkesi;Mucur Yerleşkesi;Çiçekdağı Yerleşkesi
MALTEPE ÜNİVERSİTESİ|Marmara Eğitim Köyü
MUNZUR ÜNİVERSİTESİ|Aktuluk Yerleşkesi
NEVŞEHİR HACI BEKTAŞ VELİ ÜNİVERSİTESİ|Damat İbrahim Paşa Yerleşkesi
ÖZYEĞİN ÜNİVERSİTESİ|Çekmeköy Kampüsü
PİRİ REİS ÜNİVERSİTESİ|Deniz Kampüsü
SABANCI ÜNİVERSİTESİ|Tuzla Kampüsü
SİVAS CUMHURİYET ÜNİVERSİTESİ|Merkez Kampüs
TED ÜNİVERSİTESİ|Kolej Kampüsü
TOBB EKONOMİ VE TEKNOLOJİ ÜNİVERSİTESİ|TOBB ETÜ Yerleşkesi
TÜRK HAVA KURUMU ÜNİVERSİTESİ|Türkkuşu Kampüsü
VAN YÜZÜNCÜ YIL ÜNİVERSİTESİ|Zeve Kampüsü
YAKIN DOĞU ÜNİVERSİTESİ|Yakın Doğu Üniversitesi Kampüsü
YEDİTEPE ÜNİVERSİTESİ|26 Ağustos Yerleşimi
"""

ROOT = Path(__file__).resolve().parent.parent
VERI = ROOT / "veri_araclari"

KATALOG = VERI / "okul_katalog.json"

YEREL = (
    ROOT
    / "app/src/main/assets/veri_kaynaklari/kampusler.json"
)

ONIZLEME = VERI / "kampus_resmi_onizleme.json"

ANAHTAR = (
    Path.home()
    / "Documents/KampusBul-Gizli/firebase-admin.json"
)

KAYNAK = "Üniversitelerin resmî web sayfaları (2026 kontrolü)"


def norm(s):
    import re

    s = str(s).replace("İ", "I").replace("ı", "i")

    s = "".join(
        c for c in unicodedata.normalize("NFKD", s)
        if not unicodedata.combining(c)
    )

    return re.sub(
        r"[^a-z0-9]+",
        " ",
        s.lower()
    ).strip()


def oku(path):
    return json.loads(
        path.read_text(encoding="utf-8-sig")
    )


def yaz(path, value):
    path.write_text(
        json.dumps(
            value,
            ensure_ascii=False,
            indent=2
        ),
        encoding="utf-8"
    )


def topla():

    katalog = oku(KATALOG)
    yerel = oku(YEREL)

    if (
        not isinstance(yerel, dict)
        or not isinstance(
            yerel.get("kampusler"),
            list
        )
    ):
        raise SystemExit(
            "Yerel kampusler.json yapısı hatalı."
        )

    by_name = {
        norm(v["ad"]): (uid, v)
        for uid, v in katalog.items()
        if isinstance(v, dict)
        and isinstance(v.get("ad"), str)
    }

    existing = {}

    for uid, v in katalog.items():

        if isinstance(v, dict):
            existing[uid] = {
                norm(x)
                for x in v.get("kampusler", [])
                if isinstance(x, str)
            }

    for item in yerel["kampusler"]:

        if not isinstance(item, dict):
            continue

        result = by_name.get(
            norm(item.get("universite", ""))
        )

        if result:
            existing.setdefault(
                result[0], set()
            ).add(
                norm(item.get("ad", ""))
            )

    proposed = {}
    missing = []

    for line in DATA.strip().splitlines():

        school, sep, campuses = line.partition("|")

        if not sep:
            raise SystemExit(
                "Veri satırı hatalı: " + line
            )

        result = by_name.get(
            norm(school)
        )

        if result is None:
            missing.append(school)
            continue

        uid, record = result

        new = [
            name
            for name in campuses.split(";")
            if name
            and norm(name) not in existing.get(
                uid, set()
            )
        ]

        if new:
            proposed[uid] = {
                "universite": record["ad"],
                "kampusler": new
            }

    return proposed, missing, yerel


def publish(proposed, yerel):

    if not ANAHTAR.is_file():
        raise SystemExit(
            "Firebase anahtarı güvenli klasörde bulunamadı."
        )

    import firebase_admin

    from firebase_admin import (
        credentials,
        firestore
    )

    firebase_admin.initialize_app(
        credentials.Certificate(
            str(ANAHTAR)
        )
    )

    db = firestore.client()

    updates = []
    old_values = {}

    # Önce bütün belgeleri kontrol et.
    # Bir uyuşmazlık varsa hiçbirine yazma.
    for uid, entry in proposed.items():

        ref = db.collection(
            "okulKatalog"
        ).document(uid)

        doc = ref.get()

        if (
            not doc.exists
            or norm(doc.get("ad")) != norm(
                entry["universite"]
            )
        ):
            raise SystemExit(
                f"Katalog uyuşmazlığı: {uid}. Yazma yapılmadı."
            )

        old = doc.get("kampusler")

        if (
            not isinstance(old, list)
            or any(
                not isinstance(x, str)
                for x in old
            )
        ):
            raise SystemExit(
                f"Kampüs listesi hatalı: {uid}. Yazma yapılmadı."
            )

        merged = {
            norm(x): x
            for x in old
        }

        for x in entry["kampusler"]:
            merged.setdefault(
                norm(x),
                x
            )

        new_list = sorted(
            merged.values(),
            key=norm
        )

        old_values[uid] = {
            "universite": entry["universite"],
            "kampusler": old
        }

        if new_list != old:
            updates.append(
                (ref, new_list)
            )

    ts = datetime.now().strftime(
        "%Y%m%d_%H%M%S"
    )

    backup_firebase = (
        VERI
        / f"kampus_resmi_firestore_yedek_{ts}.json"
    )

    backup_local = (
        VERI
        / f"kampus_resmi_yerel_yedek_{ts}.json"
    )

    # Veritabanına yazmadan önce yedek al.
    yaz(
        backup_firebase,
        old_values
    )

    shutil.copy2(
        YEREL,
        backup_local
    )

    print(
        "Yedekler oluşturuldu.",
        flush=True
    )

    # Yalnızca kampusler alanını güncelle.
    if updates:

        batch = db.batch()

        for ref, campuses in updates:
            batch.update(
                ref,
                {"kampusler": campuses}
            )

        batch.commit()

    # Gelecekte katalog yeniden üretilirse
    # yeni kampüsler kaybolmasın.
    rows = yerel["kampusler"]

    seen = {
        (
            norm(x.get("universite")),
            norm(x.get("ad"))
        )
        for x in rows
        if isinstance(x, dict)
    }

    added = 0

    for entry in proposed.values():

        for campus in entry["kampusler"]:

            key = (
                norm(entry["universite"]),
                norm(campus)
            )

            if key in seen:
                continue

            ident = hashlib.sha256(
                "|".join(key).encode("utf-8")
            ).hexdigest()[:16]

            rows.append({
                "id": "resmi-" + ident,
                "universite": entry["universite"],
                "ad": campus,
                "kaynak": KAYNAK
            })

            seen.add(key)
            added += 1

    yaz(
        YEREL,
        yerel
    )

    print(
        "Firebase güncellenen üniversite:",
        len(updates)
    )

    print(
        "Yerel dosyaya eklenen kampüs:",
        added
    )

    print(
        "Aktarım tamamlandı."
    )


def main():

    parser = argparse.ArgumentParser()

    parser.add_argument(
        "--yukle",
        action="store_true"
    )

    args = parser.parse_args()

    try:
        proposed, missing, yerel = topla()

    except (
        FileNotFoundError,
        json.JSONDecodeError
    ) as e:
        raise SystemExit(
            f"Dosya hatası: {e}"
        )

    preview = {
        "universite_sayisi": len(proposed),

        "kampus_sayisi": sum(
            len(e["kampusler"])
            for e in proposed.values()
        ),

        "eslesmeyen_okullar": missing,

        "kaynak": KAYNAK,

        "oneriler": {
            e["universite"]: e["kampusler"]
            for e in proposed.values()
        }
    }

    yaz(
        ONIZLEME,
        preview
    )

    print(
        "Kampüs eklenecek üniversite:",
        preview["universite_sayisi"]
    )

    print(
        "Yeni kampüs:",
        preview["kampus_sayisi"]
    )

    print(
        "Eşleşmeyen okul adı:",
        len(missing)
    )

    print(
        "Önizleme:",
        ONIZLEME
    )

    if args.yukle:
        publish(
            proposed,
            yerel
        )

    else:
        print(
            "Firebase DEĞİŞTİRİLMEDİ."
        )


if __name__ == "__main__":
    main()
