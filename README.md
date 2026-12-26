# Bana Bir Harf Öğret

Her gün 5 İngilizce kelime, 1 ayet, 1 hadis, 1 söz ve 1 tavsiyeyi tam ekran bildirimle gösteren Android uygulaması. Uygulamada yalnızca bugünün bilgileri ve detayları bulunur.

- Kod: `app/src/main/java`, içerik: `app/src/main/assets/content.json` (`tools/build_content.py` üretir)
- Arapça metin ve meal: [Tanzil](https://tanzil.net); sayfa düzeni 604 sayfalık mushafa göre (`tools/build_quran.py`). Hadis metinleri: [hadith-api](https://github.com/fawazahmed0/hadith-api).
- Yazı tipleri: Rubik ve Amiri (SIL Open Font License 1.1)
- `app/test.keystore` yalnızca test sürümleri içindir, mağaza imzası değildir.
