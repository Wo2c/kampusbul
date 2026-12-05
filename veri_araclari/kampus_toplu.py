
import json
import re
import unicodedata

from pathlib import Path
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parent.parent
DIR = ROOT / "veri_araclari"

CATALOG = DIR / "okul_katalog.json"
CACHE = DIR / "universiteler_adres_2025.json"
REPORT = DIR / "kampus_adres_adaylari.json"

SOURCE = (
    "https://gist.githubusercontent.com/"
    "EnesKeremAYDIN/"
    "bb15707ec79c589f3fb4cfdf4d11771b/"
    "raw/universiteler.json"
)

PATTERN = re.compile(
    r"(?P<before>[^,;\n]{0,170}?)\s+"
    r"(?P<type>kamp[uü]s(?:[üu])?|yerleşkes[ıi]|yerleşke)"
    r"(?=[\s,./;]|$)",
    re.IGNORECASE
)

ENDING = re.compile(
    r"\b(üniversitesi|üniversitesinin|rektörlüğü|university)\b",
    re.IGNORECASE
)


def normal(value):
    text = str(value).replace("İ", "I").replace("ı", "i")

    text = unicodedata.normalize("NFKD", text)

    text = "".join(
        ch for ch in text
        if not unicodedata.combining(ch)
    )

    return re.sub(
        r"[^a-z0-9]+", " ", text.lower()
    ).strip()


def campus_names(address):
    result = set()

    for match in PATTERN.finditer(str(address or "")):
        before = match.group("before").strip(" -:/\t")

        endings = list(ENDING.finditer(before))

        if endings:
            before = before[endings[-1].end():].strip()

        words = before.split()

        if not words:
            continue

        if len(words) > 5:
            words = words[-5:]

        bad = {
            "mah", "mahalle", "mahallesi",
            "cad", "caddesi", "sk",
            "sokak", "sokagi", "no",
            "kat", "pk"
        }

        cut = 0

        for i, word in enumerate(words):
            if normal(word) in bad:
                cut = i + 1

        words = words[cut:]

        if not words or len(words) > 4:
            continue

        name = " ".join(words).strip(" .,/-")

        if normal(name) in {
            "", "universite", "universitesi"
        }:
            continue

        suffix = (
            "Yerleşkesi"
            if normal(match.group("type")).startswith("yerlesk")
            else "Kampüsü"
        )

        result.add(f"{name} {suffix}")

    return sorted(result)


def main():
    if not CATALOG.is_file():
        raise SystemExit(
            "HATA: okul_katalog.json bulunamadı."
        )

    records = json.loads(
        CATALOG.read_text(encoding="utf-8-sig")
    )

    lookup = {
        normal(row.get("ad", "")): row
        for row in records.values()
        if isinstance(row, dict)
    }

    try:
        if CACHE.exists():
            external = json.loads(
                CACHE.read_text(encoding="utf-8-sig")
            )
        else:
            print(
                "Üniversite adres listesi indiriliyor...",
                flush=True
            )

            request = Request(
                SOURCE,
                headers={
                    "User-Agent": "KampusBulCatalog/1.0"
                }
            )

            with urlopen(request, timeout=12) as response:
                external = json.load(response)

            CACHE.write_text(
                json.dumps(
                    external,
                    ensure_ascii=False,
                    indent=2
                ),
                encoding="utf-8"
            )

    except Exception as error:
        raise SystemExit(
            f"Adres listesi indirilemedi: {error}"
        )

    if not isinstance(external, list):
        raise SystemExit(
            "HATA: Beklenen JSON listesi bulunamadı."
        )

    matched = {}

    for row in external:
        if not isinstance(row, dict):
            continue

        school = lookup.get(
            normal(row.get("isim", ""))
        )

        if not school:
            continue

        old = {
            normal(value)
            for value in school.get("kampusler", [])
            if isinstance(value, str)
        }

        names = [
            name
            for name in campus_names(row.get("adres"))
            if normal(name) not in old
        ]

        if names:
            matched.setdefault(
                school["ad"], set()
            ).update(names)

    output = {
        "durum": "İnceleme bekliyor",
        "kaynak": SOURCE,
        "not": (
            "2025 tarihli adres kayıtlarından "
            "çıkarılmış kampüs adaylarıdır. "
            "Resmi kaynaklardan doğrulanmadan "
            "Firebase'e yüklenmemelidir."
        ),
        "eslesen_universite": len(matched),
        "adaylar": {
            university: sorted(names)
            for university, names in sorted(matched.items())
        }
    }

    REPORT.write_text(
        json.dumps(
            output,
            ensure_ascii=False,
            indent=2
        ),
        encoding="utf-8"
    )

    print("Adres kaydı:", len(external))
    print(
        "Yeni kampüs adayı bulunan üniversite:",
        len(matched), "/", len(records)
    )
    print(
        "Toplam yeni kampüs adayı:",
        sum(len(names) for names in matched.values())
    )
    print("Rapor:", REPORT)
    print("Firebase DEĞİŞTİRİLMEDİ.")


if __name__ == "__main__":
    main()
