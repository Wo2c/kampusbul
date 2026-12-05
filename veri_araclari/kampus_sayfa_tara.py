
import json
import os
import re
import time
import urllib.request
import urllib.error
import http.client
import unicodedata

from pathlib import Path
from html.parser import HTMLParser
from urllib.parse import urljoin, urlparse, urlsplit, urlunsplit


# ============================================================
# KAMPUSBUL - 205 UNIVERSITE KAMPUS SAYFASI TARAMA
# Surum: 2.0
#
# Ozellikler:
# - 205 universiteyi tarar
# - Hatali URL'leri temizler
# - Hata olunca sonraki universiteye gecer
# - Her universiteden sonra otomatik kaydeder
# - Kaldigi yerden devam eder
# - Uygulamanin aktif JSON dosyalarina dokunmaz
# ============================================================


# ------------------------------------------------------------
# AYARLAR
# ------------------------------------------------------------

KLASOR = Path(__file__).resolve().parent
ONIZLEME = KLASOR / "onizleme"

GIRIS = ONIZLEME / "kampus_kaynaklari.json"
CIKTI = ONIZLEME / "kampus_sayfa_raporu.json"

# 205 universitenin tamamini tara
TEST_KURUM_SAYISI = 205

# Universiteler arasinda bekleme
BEKLEME_SANIYE = 1.5

# Bir site icin maksimum bekleme
ZAMAN_ASIMI = 10

# Indirilecek maksimum HTML boyutu
MAKSIMUM_HTML = 2_000_000

# Universite basina maksimum aday sayfa
MAKSIMUM_ADAY = 50

ANAHTAR_KELIMELER = [
    "kampus",
    "campus",
    "yerleske",
    "yerlesim",
    "iletisim",
    "contact",
    "ulasim",
    "location",
    "adres",
    "harita",
]


# ------------------------------------------------------------
# METIN VE URL YARDIMCILARI
# ------------------------------------------------------------

def sadelestir(metin):
    metin = str(metin or "")

    metin = metin.replace("İ", "i")
    metin = metin.replace("I", "i")
    metin = metin.replace("ı", "i")

    metin = unicodedata.normalize("NFKD", metin)

    return "".join(
        karakter
        for karakter in metin.lower()
        if not unicodedata.combining(karakter)
    )


def ilgili_mi(metin):
    temiz = sadelestir(metin)

    return any(
        kelime in temiz
        for kelime in ANAHTAR_KELIMELER
    )


def url_temizle(adres):
    """
    URL basindaki ve sonundaki bosluklari temizler.
    Alan adindaki gecersiz bosluklari reddeder.
    """

    adres = str(adres or "").strip()

    if not adres:
        return ""

    if not adres.startswith(("http://", "https://")):
        adres = "https://" + adres

    try:
        bolumler = urlsplit(adres)

        if not bolumler.hostname:
            return ""

        # Hakkari Universitesi hatasina benzer sorunlari onle
        if re.search(r"\s", bolumler.netloc):
            return ""

        if any(
            ord(karakter) < 32
            for karakter in adres
        ):
            return ""

        # Port degerini de denetle
        _ = bolumler.port

        return urlunsplit((
            bolumler.scheme,
            bolumler.netloc,
            bolumler.path,
            bolumler.query,
            ""
        ))

    except (ValueError, TypeError):
        return ""


def alan_adi(adres):
    try:
        host = urlparse(adres).hostname or ""
        host = host.lower().strip().rstrip(".")

        if host.startswith("www."):
            host = host[4:]

        return host

    except (ValueError, TypeError):
        return ""


def ayni_kurum_sitesi(kaynak, aday):
    ana = alan_adi(kaynak)
    diger = alan_adi(aday)

    if not ana or not diger:
        return False

    return (
        diger == ana
        or diger.endswith("." + ana)
    )


# ------------------------------------------------------------
# HTML BAGLANTI OKUYUCU
# ------------------------------------------------------------

class BaglantiOkuyucu(HTMLParser):

    def __init__(self):
        super().__init__(convert_charrefs=True)

        self.baglantilar = []
        self.aktif = None

    def handle_starttag(self, tag, attrs):
        if tag.lower() != "a":
            return

        ozellikler = dict(attrs)

        href = str(
            ozellikler.get("href") or ""
        ).strip()

        self.aktif = {
            "href": href,
            "metin": ""
        }

    def handle_data(self, data):
        if self.aktif is not None:
            self.aktif["metin"] += data

    def handle_endtag(self, tag):
        if tag.lower() != "a":
            return

        if self.aktif is not None:
            self.baglantilar.append(self.aktif)

        self.aktif = None


# ------------------------------------------------------------
# WEB SAYFASI INDIRME
# ------------------------------------------------------------

def sayfa_indir(adres):

    adres = url_temizle(adres)

    if not adres:
        raise ValueError("Gecersiz web adresi")

    istek = urllib.request.Request(
        adres,
        headers={
            "User-Agent": (
                "KampusBul-UniversityResearch/0.2 "
                "(public campus directory research)"
            ),
            "Accept": "text/html",
        }
    )

    with urllib.request.urlopen(
        istek,
        timeout=ZAMAN_ASIMI
    ) as cevap:

        son_adres = cevap.geturl()

        icerik_turu = (
            cevap.headers.get("Content-Type", "")
        ).lower()

        if "text/html" not in icerik_turu:
            raise ValueError(
                "HTML olmayan icerik: " + icerik_turu
            )

        icerik = cevap.read(MAKSIMUM_HTML + 1)

        if len(icerik) > MAKSIMUM_HTML:
            raise ValueError(
                "Sayfa 2 MB sinirini asti"
            )

        karakter_seti = (
            cevap.headers.get_content_charset()
            or "utf-8"
        )

        try:
            html = icerik.decode(karakter_seti)

        except (LookupError, UnicodeError):
            html = icerik.decode(
                "utf-8",
                errors="replace"
            )

        return son_adres, html


# ------------------------------------------------------------
# TEK UNIVERSITE TARAMA
# ------------------------------------------------------------

def siteyi_tara(kurum):

    adaylar = kurum.get("adayWebSiteleri") or []

    if not isinstance(adaylar, list):
        adaylar = []

    kaynak = url_temizle(
        kurum.get("seciliKaynak")
    )

    if not kaynak:
        if len(adaylar) == 1:
            kaynak = url_temizle(adaylar[0])

    sonuc = {
        "universiteId": kurum.get("universiteId", ""),
        "universite": kurum.get("universite", ""),
        "universiteYokKodu": kurum.get(
            "universiteYokKodu", ""
        ),
        "anaSayfa": kaynak,
        "durum": "",
        "adaySayfalar": [],
        "kampusBilgisiDogrulandi": False
    }

    if not kaynak:
        sonuc["durum"] = "kaynak_yok"
        return sonuc

    try:
        son_adres, html = sayfa_indir(kaynak)

        if not ayni_kurum_sitesi(
            kaynak,
            son_adres
        ):
            sonuc["durum"] = (
                "farkli_alana_yonlendirildi"
            )

            sonuc["yonlendirilenAdres"] = son_adres

            return sonuc

        okuyucu = BaglantiOkuyucu()
        okuyucu.feed(html)

        bulunan = {}

        for baglanti in okuyucu.baglantilar:

            href = str(
                baglanti.get("href") or ""
            ).strip()

            if not href:
                continue

            metin = " ".join(
                baglanti.get("metin", "").split()
            )

            try:
                adres = urljoin(
                    son_adres,
                    href
                )

                adres = url_temizle(adres)

                if not adres:
                    continue

                if not ayni_kurum_sitesi(
                    kaynak,
                    adres
                ):
                    continue

                if not ilgili_mi(
                    metin + " " + adres
                ):
                    continue

                if adres not in bulunan:
                    bulunan[adres] = {
                        "baslik": metin[:150],
                        "url": adres,
                        "durum": "incelenecek"
                    }

            except (
                ValueError,
                TypeError,
                UnicodeError
            ):
                continue

        sonuc["adaySayfalar"] = (
            list(bulunan.values())[:MAKSIMUM_ADAY]
        )

        sonuc["durum"] = "ana_sayfa_okundu"

    except Exception as hata:
        # Tek kurumun hatasi digerlerini durdurmasin.
        # Hata turu ve aciklamasi rapora yazilir.

        sonuc["durum"] = "hata"
        sonuc["hataTuru"] = type(hata).__name__
        sonuc["hata"] = str(hata)[:400]

    return sonuc


# ------------------------------------------------------------
# OTOMATIK KAYIT
# ------------------------------------------------------------

def rapor_kaydet(sonuclar):

    ONIZLEME.mkdir(
        parents=True,
        exist_ok=True
    )

    veri = {
        "tarananKurum": len(sonuclar),
        "sonuclar": sonuclar
    }

    # Once gecici dosyaya yaz.
    # Ardindan asil rapor dosyasini degistir.
    gecici = CIKTI.with_suffix(".json.tmp")

    with gecici.open(
        "w",
        encoding="utf-8"
    ) as dosya:

        json.dump(
            veri,
            dosya,
            ensure_ascii=False,
            indent=2
        )

    os.replace(gecici, CIKTI)


# ------------------------------------------------------------
# ESKI RAPORDAN DEVAM ETME
# ------------------------------------------------------------

def onceki_sonuclari_oku():

    if not CIKTI.exists():
        return {}

    try:
        with CIKTI.open(
            "r",
            encoding="utf-8-sig"
        ) as dosya:

            veri = json.load(dosya)

        kayitlar = veri.get("sonuclar", [])

        if not isinstance(kayitlar, list):
            return {}

        indeks = {}

        for kayit in kayitlar:

            if not isinstance(kayit, dict):
                continue

            kimlik = str(
                kayit.get("universiteYokKodu") or ""
            ).strip()

            if not kimlik:
                kimlik = str(
                    kayit.get("universiteId") or ""
                ).strip()

            if kimlik:
                indeks[kimlik] = kayit

        return indeks

    except (
        OSError,
        ValueError,
        TypeError
    ) as hata:

        print(
            "UYARI: Onceki rapor okunamadi:",
            hata
        )

        return {}


# ------------------------------------------------------------
# ANA PROGRAM
# ------------------------------------------------------------

def main():

    if not GIRIS.exists():
        print("HATA: Kaynak listesi bulunamadi.")
        print("Beklenen dosya:", GIRIS)
        return

    try:
        with GIRIS.open(
            "r",
            encoding="utf-8-sig"
        ) as dosya:

            kaynak_veri = json.load(dosya)

    except (
        OSError,
        ValueError
    ) as hata:

        print("HATA: Kaynak okunamadi:", hata)
        return

    kurumlar = kaynak_veri.get("kurumlar", [])

    if not isinstance(kurumlar, list):
        print("HATA: Kurum listesi gecersiz.")
        return

    kurumlar = kurumlar[:TEST_KURUM_SAYISI]

    eski_sonuclar = onceki_sonuclari_oku()

    yeni_sonuclar = []

    basarili = 0
    hatali = 0
    atlanan = 0
    toplam_aday = 0

    print("=" * 60)
    print("KAMPUSBUL - 205 UNIVERSITE TARAMA SISTEMI")
    print("=" * 60)

    print("Toplam kurum:", len(kurumlar))
    print(
        "Onceki raporda bulunan:",
        len(eski_sonuclar)
    )

    print("Otomatik kayit: AKTIF")
    print("Kaldigi yerden devam: AKTIF")

    print("=" * 60)

    try:
        for sira, kurum in enumerate(
            kurumlar,
            start=1
        ):

            kimlik = str(
                kurum.get("universiteYokKodu") or ""
            ).strip()

            if not kimlik:
                kimlik = str(
                    kurum.get("universiteId") or ""
                ).strip()

            ad = kurum.get(
                "universite",
                "Bilinmeyen universite"
            )

            print(
                f"\n[{sira}/{len(kurumlar)}] {ad}",
                flush=True
            )

            # Daha once tarandiysa yeniden indirme
            if kimlik in eski_sonuclar:

                sonuc = eski_sonuclar[kimlik]

                yeni_sonuclar.append(sonuc)
                atlanan += 1

                print(
                    "  Durum: onceki_kayittan_alindi",
                    flush=True
                )

            else:

                sonuc = siteyi_tara(kurum)

                yeni_sonuclar.append(sonuc)

                print(
                    "  Durum:",
                    sonuc["durum"],
                    flush=True
                )

                print(
                    "  Aday sayfa:",
                    len(sonuc["adaySayfalar"]),
                    flush=True
                )

                if sonuc["durum"] == "hata":

                    print(
                        "  Hata turu:",
                        sonuc.get("hataTuru", ""),
                        flush=True
                    )

                    print(
                        "  Hata:",
                        sonuc.get("hata", ""),
                        flush=True
                    )

                # Her yeni site taramasindan sonra bekle
                if sira < len(kurumlar):
                    time.sleep(BEKLEME_SANIYE)

            # Her universiteden sonra otomatik kaydet
            rapor_kaydet(yeni_sonuclar)

    except KeyboardInterrupt:
        print(
            "\nTarama kullanici tarafindan durduruldu."
        )

        print(
            "Tamamlanan kayitlar saklandi."
        )

    finally:

        # Tum kurumlarin sonucunu say
        for sonuc in yeni_sonuclar:

            durum = sonuc.get("durum", "")

            if durum == "ana_sayfa_okundu":
                basarili += 1

            elif durum:
                hatali += 1

            toplam_aday += len(
                sonuc.get("adaySayfalar", [])
            )

        if yeni_sonuclar:
            rapor_kaydet(yeni_sonuclar)

        print("\n" + "=" * 60)

        print("KAMPUSBUL - TARAMA OZETI")

        print("=" * 60)

        print(
            "Kaydedilen kurum:",
            len(yeni_sonuclar)
        )

        print(
            "Ana sayfasi okunan:",
            basarili
        )

        print(
            "Diger durumlar / hatalar:",
            hatali
        )

        print(
            "Onceki kayittan alinan:",
            atlanan
        )

        print(
            "Toplam aday sayfa:",
            toplam_aday
        )

        print("Rapor:", CIKTI)

        print(
            "Uygulama JSON dosyalari degistirilmedi."
        )

        print("=" * 60)


if __name__ == "__main__":
    main()
