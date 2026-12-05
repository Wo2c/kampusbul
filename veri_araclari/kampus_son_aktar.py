
import argparse
import json
from pathlib import Path

import kampus_resmi_aktar as temel

ROOT = Path(__file__).resolve().parent.parent
VERI = ROOT / "veri_araclari"

ONIZLEME = VERI / "kampus_son_onizleme.json"

# Eksik kurumlar için derlenen yerleşkeler.
# Bazı adlar, resmî özel isim yerine
# yerleşkenin bulunduğu bölgeyi belirtir.

DATA = """
ACIBADEM MEHMET ALİ AYDINLAR ÜNİVERSİTESİ|Kerem Aydınlar Kampüsü
ADA KENT ÜNİVERSİTESİ|Gazimağusa Yerleşkesi
AKDENİZ KARPAZ ÜNİVERSİTESİ|Lefkoşa Yerleşkesi
ALANYA ÜNİVERSİTESİ|Merkez Kampüs
ANKARA BİLİM ÜNİVERSİTESİ|Maltepe Kampüsü
ANKARA MÜZİK VE GÜZEL SANATLAR ÜNİVERSİTESİ|Oran Yerleşkesi
ANTALYA BELEK ÜNİVERSİTESİ|Kadriye Yerleşkesi
ARKIN YARATICI SANATLAR VE TASARIM ÜNİVERSİTESİ|Ana Kampüs
ATAŞEHİR ADIGÜZEL MESLEK YÜKSEKOKULU|Ataşehir Yerleşkesi
AZERBAYCAN DEVLET PEDAGOJİ ÜNİVERSİTESİ|Sebail Ana Kampüsü
BAHÇEŞEHİR KIBRIS ÜNİVERSİTESİ|Alayköy Kampüsü
BİNGÖL ÜNİVERSİTESİ|Merkez Kampüsü
BİRUNİ ÜNİVERSİTESİ|Topkapı Yerleşkesi
DEMİROĞLU BİLİM ÜNİVERSİTESİ|Esentepe Merkez Kampüsü;Esentepe Hemşirelik Kampüsü
DOĞU AKDENİZ ÜNİVERSİTESİ|Gazimağusa Kampüsü
DİCLE ÜNİVERSİTESİ|Merkez Yerleşkesi
ERZURUM TEKNİK ÜNİVERSİTESİ|Merkez Yerleşkesi
ERZİNCAN BİNALİ YILDIRIM ÜNİVERSİTESİ|Yalnızbağ Yerleşkesi
FATİH SULTAN MEHMET VAKIF ÜNİVERSİTESİ|Haliç Yerleşkesi;Üsküdar Yerleşkesi;Fatih Yerleşkesi;Topkapı Yerleşkesi;Ayasofya Yerleşkesi
FENERBAHÇE ÜNİVERSİTESİ|Ataşehir Yerleşkesi
GAZİANTEP İSLAM BİLİM VE TEKNOLOJİ ÜNİVERSİTESİ|GİBTÜ Yerleşkesi
GİRNE AMERİKAN ÜNİVERSİTESİ|Karmi Kampüsü
GİRNE ÜNİVERSİTESİ|Girne Üniversitesi Kampüsü
HAKKARİ ÜNİVERSİTESİ|Zeynel Bey Yerleşkesi;Yüksekova Meslek Yüksekokulu Yerleşkesi
HOCA AHMET YESEVİ ULUSLARARASI TÜRK-KAZAK ÜNİVERSİTESİ (TÜRKİSTAN-KAZAKİSTAN)*|Merkez Kampüs
ISPARTA UYGULAMALI BİLİMLER ÜNİVERSİTESİ|Kılıçarslan Yerleşkesi
KAFKAS ÜNİVERSİTESİ|Merkez Kampüs
KAHRAMANMARAŞ SÜTÇÜ İMAM ÜNİVERSİTESİ|Avşar Yerleşkesi;Göksun Arslanbey Yerleşkesi;Afşin Aşık Mahzuni Şerif Yerleşkesi
KAHRAMANMARAŞ İSTİKLAL ÜNİVERSİTESİ|Karacasu Yerleşkesi;Yamaçtepe Yerleşkesi;Rektörlük Yerleşkesi;Türkoğlu Yerleşkesi;Elbistan Yerleşkesi
KAPADOKYA ÜNİVERSİTESİ|Mustafapaşa Yerleşkesi;Ürgüp Sağlık Yerleşkesi;Ürgüp Fabrika Yerleşkesi;Uçhisar Sanat Yerleşkesi;Sabiha Gökçen Yerleşkesi
KIBRIS AMERİKAN ÜNİVERSİTESİ|Alayköy Ana Kampüsü;Güzel Sanatlar Kampüsü
KIBRIS AYDIN ÜNİVERSİTESİ|Arapköy Kampüsü
KIBRIS BATI ÜNİVERSİTESİ|Gazimağusa Kampüsü
KIBRIS SAĞLIK VE TOPLUM BİLİMLERİ ÜNİVERSİTESİ|Güzelyurt Kampüsü
KIRGIZİSTAN-TÜRKİYE MANAS ÜNİVERSİTESİ (BİŞKEK-KIRGIZİSTAN)*|Cengiz Aytmatov Kampüsü;Merkez Kampüs
KOCAELİ SAĞLIK VE TEKNOLOJİ ÜNİVERSİTESİ|Başiskele Kampüsü
KONYA GIDA VE TARIM ÜNİVERSİTESİ|Merkez Kampüs
KTO KARATAY ÜNİVERSİTESİ|Merkez Kampüs
KÜTAHYA SAĞLIK BİLİMLERİ ÜNİVERSİTESİ|Evliya Çelebi Yerleşkesi
KİLİS 7 ARALIK ÜNİVERSİTESİ|Merkez Kampüs
LEFKE AVRUPA ÜNİVERSİTESİ|Lefke Kampüsü
MALATYA TURGUT ÖZAL ÜNİVERSİTESİ|Battalgazi Yerleşkesi;Yeşilyurt Yerleşkesi
MUDANYA ÜNİVERSİTESİ|Merkez Kampüs
MUŞ ALPARSLAN ÜNİVERSİTESİ|Muş Alparslan Üniversitesi Külliyesi
RAUF DENKTAŞ ÜNİVERSİTESİ|Ana Kampüs
SİNOP ÜNİVERSİTESİ|Kuzey Kampüs
SİVAS BİLİM VE TEKNOLOJİ ÜNİVERSİTESİ|Şehir Kampüsü
TEKİRDAĞ NAMIK KEMAL ÜNİVERSİTESİ|Değirmenaltı Yerleşkesi
TÜRK-JAPON BİLİM VE TEKNOLOJİ ÜNİVERSİTESİ|Or-An Kampüsü
TİRAN NEW YORK ÜNİVERSİTESİ|Ana Kampüs
ULUSLARARASI BALKAN ÜNİVERSİTESİ|Üsküp Kampüsü
ULUSLARARASI FİNAL ÜNİVERSİTESİ|Çatalköy Kampüsü
ULUSLARARASI KIBRIS ÜNİVERSİTESİ|Haspolat Kampüsü
ULUSLARARASI SARAYBOSNA ÜNİVERSİTESİ|Ilidža Kampüsü
YOZGAT BOZOK ÜNİVERSİTESİ|Erdoğan Akdağ Yerleşkesi
ZONGULDAK BÜLENT ECEVİT ÜNİVERSİTESİ|Farabi Kampüsü
ÇAĞ ÜNİVERSİTESİ|Yaşar Bayboğan Kampüsü
İBN HALDUN ÜNİVERSİTESİ|Başakşehir Yerleşkesi;Süleymaniye Yerleşkesi;Bakırköy Taş Mektep Yerleşkesi
İSTANBUL 29 MAYIS ÜNİVERSİTESİ|Ümraniye Elmalıkent Ana Yerleşkesi
İSTANBUL NİŞANTAŞI ÜNİVERSİTESİ|NeoTech Kampüsü
İSTANBUL SAĞLIK VE SOSYAL BİLİMLER MESLEK YÜKSEKOKULU|İstanbul Kampüsü
İSTANBUL ŞİŞLİ MESLEK YÜKSEKOKULU|Maslak Yerleşkesi;Esentepe Yerleşkesi
"""

# Bu iki kayda uydurma kampüs eklemiyoruz.
HARIC = {
    "İZMİR KONAK MESLEK YÜKSEKOKULU":
        "Ayrı bir kampüs adı henüz doğrulanamadı.",

    "İÇİŞLERİ BAKANLIĞI VE MİLLİ SAVUNMA BAKANLIĞI ADINA SAĞLIK BİLİMLERİ ÜNİVERSİTESİNDE EĞİTİM ALACAKLAR":
        "Ayrı bir üniversite değil, ÖSYM yerleştirme kategorisi."
}

# Adı yerleşim yerine göre tanımlanan,
# resmî özel adı ayrıca kontrol edilecek kayıtlar.
KONUM_ADLARI = {
    "ADA KENT ÜNİVERSİTESİ",
    "AKDENİZ KARPAZ ÜNİVERSİTESİ",
    "ANKARA MÜZİK VE GÜZEL SANATLAR ÜNİVERSİTESİ",
    "ANTALYA BELEK ÜNİVERSİTESİ",
    "DOĞU AKDENİZ ÜNİVERSİTESİ",
    "ERZURUM TEKNİK ÜNİVERSİTESİ",
    "KIBRIS SAĞLIK VE TOPLUM BİLİMLERİ ÜNİVERSİTESİ",
    "ULUSLARARASI KIBRIS ÜNİVERSİTESİ",
    "ULUSLARARASI SARAYBOSNA ÜNİVERSİTESİ"
}


def hazirla():

    katalog = temel.oku(temel.KATALOG)
    yerel = temel.oku(temel.YEREL)

    if not isinstance(katalog, dict):
        raise SystemExit(
            "Katalog biçimi geçersiz."
        )

    if (
        not isinstance(yerel, dict)
        or not isinstance(
            yerel.get("kampusler"),
            list
        )
    ):
        raise SystemExit(
            "Yerel kampüs dosyası geçersiz."
        )

    okul_index = {
        temel.norm(kayit["ad"]): (uid, kayit)
        for uid, kayit in katalog.items()
        if isinstance(kayit, dict)
        and isinstance(kayit.get("ad"), str)
    }

    mevcut = {
        uid: {
            temel.norm(ad)
            for ad in kayit.get("kampusler", [])
            if isinstance(ad, str)
        }
        for uid, kayit in katalog.items()
        if isinstance(kayit, dict)
    }

    for satir in yerel["kampusler"]:

        if not isinstance(satir, dict):
            continue

        okul = temel.norm(
            satir.get("universite", "")
        )

        if okul not in okul_index:
            continue

        uid, _ = okul_index[okul]

        mevcut.setdefault(uid, set()).add(
            temel.norm(satir.get("ad", ""))
        )

    oneriler = {}
    gorulen_okullar = set()
    eslesmeyen = []
    tekrar = 0

    for satir in DATA.strip().splitlines():

        okul, ayrac, kampusler = satir.partition("|")

        okul = okul.strip()

        if not ayrac:
            raise SystemExit(
                "Hatalı veri satırı: " + satir
            )

        okul_norm = temel.norm(okul)

        if okul_norm in gorulen_okullar:
            raise SystemExit(
                "Tekrarlanan okul: " + okul
            )

        gorulen_okullar.add(okul_norm)

        if okul_norm not in okul_index:
            eslesmeyen.append(okul)
            continue

        uid, kayit = okul_index[okul_norm]

        yeni = {}

        for ham in kampusler.split(";"):

            ad = ham.strip()
            anahtar = temel.norm(ad)

            if not 3 <= len(ad) <= 120:
                raise SystemExit(
                    "Geçersiz kampüs adı: " + ad
                )

            if anahtar in mevcut.get(uid, set()):
                tekrar += 1
                continue

            yeni[anahtar] = ad

        if yeni:
            oneriler[uid] = {
                "universite": kayit["ad"],
                "kampusler": sorted(
                    yeni.values(),
                    key=temel.norm
                )
            }

    return (
        katalog,
        yerel,
        oneriler,
        eslesmeyen,
        tekrar,
        len(gorulen_okullar)
    )


def kapsam_hesapla(katalog, yerel):

    olan = {
        temel.norm(k.get("universite", ""))
        for k in yerel["kampusler"]
        if isinstance(k, dict)
        and k.get("ad")
    }

    eksikler = sorted(
        v["ad"]
        for v in katalog.values()
        if isinstance(v, dict)
        and temel.norm(v.get("ad", "")) not in olan
    )

    return len(katalog) - len(eksikler), eksikler


def main():

    parser = argparse.ArgumentParser()

    parser.add_argument(
        "--yukle",
        action="store_true",
        help="Yedek alarak Firebase'e yükle"
    )

    args = parser.parse_args()

    (
        katalog,
        yerel,
        oneriler,
        eslesmeyen,
        tekrar,
        toplam_okul
    ) = hazirla()

    toplam_kampus = sum(
        len(k["kampusler"])
        for k in oneriler.values()
    )

    durum = {
        "kaynak_notu":
            "Resmî üniversite sayfaları ve "
            "yerleşke konum bilgilerinden derleme.",

        "durum":
            "Bazı konumsal adlandırmalar "
            "ayrıca kontrol gerektirir.",

        "paketteki_okul": toplam_okul,

        "yeni_kampus_eklencek_okul": len(oneriler),

        "yeni_kampus": toplam_kampus,

        "tekrar": tekrar,

        "eslesmeyen": eslesmeyen,

        "konumsal_adlandirma": sorted(
            KONUM_ADLARI
        ),

        "haric_kalan": HARIC,

        "oneriler": {
            kayit["universite"]: kayit["kampusler"]
            for kayit in oneriler.values()
        }
    }

    temel.yaz(
        ONIZLEME,
        durum
    )

    print(
        "Son paketteki kurum:",
        toplam_okul
    )

    print(
        "Yeni kampüs eklenecek kurum:",
        len(oneriler)
    )

    print(
        "Yeni kampüs kaydı:",
        toplam_kampus
    )

    print(
        "Eşleşmeyen üniversite:",
        len(eslesmeyen)
    )

    print(
        "Zaten kayıtlı olan kampüs:",
        tekrar
    )

    print(
        "Önizleme:",
        ONIZLEME
    )

    if eslesmeyen:
        print(
            "Eşleşmeyenler:",
            eslesmeyen
        )

        if args.yukle:
            raise SystemExit(
                "Ad eşleşmesi hatası nedeniyle "
                "Firebase değiştirilmedi."
            )

    if args.yukle:

        if not oneriler:
            raise SystemExit(
                "Yüklenecek yeni kampüs kalmadı."
            )

        # Önceki başarılı aktarım modülünü kullan.
        # Yedek alır, yalnızca kampüsler alanına yazar.
        temel.KAYNAK = (
            "Son kampüs paketi: resmi sayfalar "
            "ve konum bilgilerinden derleme"
        )

        temel.publish(
            oneriler,
            yerel
        )

        guncel_yerel = temel.oku(
            temel.YEREL
        )

        sayi, eksikler = kapsam_hesapla(
            katalog,
            guncel_yerel
        )

        print(
            "Kampüsü bulunan kurum:",
            sayi,
            "/",
            len(katalog)
        )

        print(
            "Kampüs bilgisi eksik:",
            len(eksikler)
        )

        for ad in eksikler:
            print(
                "KALAN:",
                ad
            )

    else:

        print(
            "Firebase DEĞİŞTİRİLMEDİ."
        )


if __name__ == "__main__":
    main()
