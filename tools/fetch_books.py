#!/usr/bin/env python3
"""Vikikaynak'taki kamu mali eserleri bolumlere ayirip app/src/main/assets/books altina yazar.
GitHub Actions icinde calisir (.github/workflows/books.yml)."""
import json, os, re, sys, time
import requests
from bs4 import BeautifulSoup, NavigableString

OUT = "app/src/main/assets/books"
API = "https://tr.wikisource.org/w/api.php"
S = requests.Session()
S.headers["User-Agent"] = "BanaBirHarfOgret/0.1 (https://sviapp.com; iletisim@sviapp.com) requests"
LIMIT = 9000  # yaklasik 8-10 dakikalik okuma
log = []


def api(**p):
    p.update(format="json", formatversion="2")
    for k in range(5):
        r = S.get(API, params=p, timeout=60)
        if r.status_code == 200:
            time.sleep(0.15)
            return r.json()
        time.sleep(5 * (k + 1))
    r.raise_for_status()


def html(title):
    r = api(action="parse", page=title, prop="text|displaytitle", redirects="1")
    if "error" in r:
        log.append(f"YOK {title}: {r['error']['code']}")
        return None
    return BeautifulSoup(r["parse"]["text"], "html.parser").select_one(".mw-parser-output")


def links(title, prefix=""):
    """Sayfadaki var olan ana alan baglantilari, sayfadaki sirayla."""
    root = html(title)
    seen = []
    for a in root.select("a[title]"):
        t = a["title"]
        if a.get("href", "").find("title=") >= 0 or "redlink" in a.get("href", "") or "new" in a.get("class", []) or ":" in t:
            continue
        if t.startswith(prefix) and t not in seen:
            seen.append(t)
    return seen


JUNK = ("#headerContainer, style, script, figure, .ombox, .ambox, .noprint, .ws-noexport, .mw-editsection, sup.reference, "
        ".references, .reflist, .pagenum, .ws-pagenum, .toc, .navbox, .catlinks, .mw-empty-elt, .licenseContainer, .pd-license")
BLOCK = {"p", "div", "dl", "dd", "dt", "li", "ul", "ol", "table", "tr", "td", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote", "center", "tbody", "section", "hr"}


def text(title, verse):
    """Sayfanin paragraflari. Siirde satirlar korunur."""
    root = html(title)
    if root is None:
        return []
    for e in root.select(JUNK):
        e.decompose()
    for h in root.select("h2, h3"):
        if re.match(r"(Kaynak|Dış bağlantı|Ayrıca bak|Notlar|Dipnot)", h.get_text().strip()):
            for x in list(h.find_all_next()):
                x.extract()
            h.extract()
    out, buf = [], []

    def flush():
        t = "".join(buf).replace("\u00ad", "").replace("\u200b", "")
        buf.clear()
        t = re.sub(r"[ \t\r\f\u00a0]+", " ", t)
        t = re.sub(r" *\n *", "\n", t).strip()
        for part in re.split(r"\n{2,}" if verse else r"\n+", t):
            if part.strip(" \n“”⁂*·") and not re.match(r"Kaynak: Bu metnin", part):
                out.append(part.strip())

    def walk(n):
        for c in n.children:
            if isinstance(c, NavigableString):
                if type(c) is NavigableString:
                    buf.append(re.sub(r"\s+", " ", str(c)))
            elif c.name == "br":
                buf.append("\n")
            elif c.name in BLOCK:
                flush()
                walk(c)
                flush()
            else:
                walk(c)
    walk(root)
    flush()
    return out


TAIL = re.compile(r"(Dış Bağlantılar|Kaynak(ça)?:|Telif durumu|Public domain|Bu (eser|metin|çalışma|belge|sayfa)\b.*(kamu mal|telif|kaynak|Vikikaynak|lisans)|.*(kamu malıdır|koruma süresi|telif (hak|bilgi))|Vikikaynak)", re.I)


def tidy(paras):
    """Sayfa altindaki kaynak ve telif notlarini, susleri ve sablon kalintilarini atar."""
    out = []
    for i, p in enumerate(paras):
        if TAIL.match(p) and (i > len(paras) * .5 or len(paras) < 6):
            break
        p = re.sub(r"^Simdiye kadar", "Şimdiye kadar", p)  # kaynaktaki dizgi hatasi
        p = re.sub(r"\[düzenle\]|\{\{[^}]*\}?\}?|https?:\S+", "", p).strip()
        if re.search(r"\w", p):
            out.append(p)
    return out


def verses(paras):
    """Meali ayet ayet ayirir: '1 ... 2 ... 3 ...'. Kaynakta numarasi eksik olan ayet oncekine bitisik kalir."""
    t, marks, n, at = " ".join(paras), [0], 1, 0
    while True:
        best = None
        for k in range(1, 6):
            m = re.compile(rf"(?<!\S){n + k}(?=\s)").search(t, at + 1)
            if m and (best is None or m.start() < best[0]):
                best = (m.start(), n + k)
        if not best:
            break
        at, n = best
        marks.append(at)
    out = [t[i:j].strip() for i, j in zip(marks, marks[1:] + [len(t)])]
    return [re.sub(r"^(\d+) ", r"\1. ", x) for x in out]


def split(title, paras):
    """Uzun bolumu paragraf sinirindan okunabilir parcalara ayirir."""
    total = sum(map(len, paras))
    if total <= LIMIT * 1.5:
        return [dict(t=title, p=paras)]
    n = round(total / LIMIT)
    size, parts, cur, done = total / n, [], [], 0
    for p in paras:
        cur.append(p)
        done += len(p)
        if done >= size * (len(parts) + 1) and len(parts) < n - 1:
            parts.append(cur)
            cur = []
    if cur:
        parts.append(cur)
    return [dict(t=f"{title} ({i + 1})" if title else f"{i + 1}. kısım", p=x) for i, x in enumerate(parts)]


index = []


def book(id, title, author, kind, about, pages, verse=False, note=""):
    ch = []
    for name, page in pages:
        p = tidy(text(page, verse))
        if id == "meal":
            p = verses(p)
        if id == "madonna":
            p = p[next(i for i, x in enumerate(p) if "tesadüf ettiğim insanlardan" in x):]
        if p and p[0].strip().lower() == (name or "").lower():
            p = p[1:]
        if sum(map(len, p)) < 60:
            log.append(f"KISA {id}: {page}")
            continue
        ch += split(name, p)
    size = sum(len(x) for c in ch for x in c["p"])
    json.dump(ch, open(f"{OUT}/{id}.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    index.append(dict(id=id, title=title, author=author, kind=kind, about=about, note=note, chapters=len(ch), minutes=round(size / 900), verse=verse))
    log.append(f"TAMAM {id}: {len(ch)} bölüm, {size} harf")
    print(log[-1], flush=True)


os.makedirs(OUT, exist_ok=True)
clean = lambda t: re.sub(r" \((hikâye|Ömer Seyfettin|Mehmet Akif Ersoy|Ahmet Haşim)\)$", "", t).rstrip(".")
ISLAM, EDEB = "İslami eserler", "Edebiyat ve tarih"

# --- Islami ---
sure = {}
r = api(action="query", list="allpages", apprefix="Kur'an/", aplimit="500")
for t in [x["title"] for x in r["query"]["allpages"]]:
    root = html(t)
    m = re.search(r"Mushaf sırası, (\d+)", root.get_text() if root else "")
    if m:
        sure[int(m[1])] = t
    else:
        log.append(f"SIRA YOK {t}")
for i, t in {4: "Nisâ", 5: "Mâide", 6: "En'âm", 61: "Saf", 62: "Cuma"}.items():
    sure.setdefault(i, f"Kur'an/{t} Suresi")
log.append(f"sure {len(sure)} eksik {[i for i in range(1, 115) if i not in sure]}")
book("meal", "Kur'an-ı Kerim Meali", "Elmalılı Muhammed Hamdi Yazır", ISLAM, "Hak Dini Kur'an Dili tefsirindeki mealin özgün metni, sure sure.",
     [(sure[i][7:], sure[i]) for i in sorted(sure)])
book("mevlid", "Mevlid-i Şerif", "Süleyman Çelebi", ISLAM, "1409'da yazılan, asırlardır okunan mevlid.",
     [(t, t) for t in ["Münacat Bahri", "Vesilet'ün Necat", "Tevhid Bahri", "Veladet Bahri", "Merhaba Bahri", "Mirac Bahri", "Hikâye-i Kesikbaş"]], True)
y = [t for t in links("Kişi:Yunus Emre") if "/" not in t]
book("yunus", "Yunus Emre'den Şiirler", "Yunus Emre", ISLAM, "İlahi ve şiirlerden bir derleme.", [(clean(t), t) for t in y], True)
m = [x["title"] for x in api(action="query", list="allpages", apprefix="Mesnevi (Konuk)/1. Defter/", aplimit="500")["query"]["allpages"]]
num = lambda t: int(re.search(r"/(\d+)-", t)[1]) if re.search(r"/(\d+)-", t) else 0
m.sort(key=num)
have = {num(t) for t in m}
log.append(f"mesnevi eksik {[i for i in range(1, max(have), 50) if i not in have]}")
book("mesnevi", "Mesnevî-i Şerîf, 1. Defter", "Mevlânâ, çeviren Ahmed Avni Konuk", ISLAM, "Mesnevî'nin ilk defteri, beyit beyit çevirisi.",
     [("Dibâce" if num(t) == 0 else "Beyitler " + t.split("/")[-1], t) for t in m])
a = [t for t in links("Kişi:Mehmet Âkif Ersoy") if "Yönetmelik" not in t and "Ulusal Marşı" not in t]
book("vaazlar", "Balıkesir ve Kastamonu Vaazları", "Mehmet Âkif Ersoy", ISLAM, "Millî Mücadele yıllarında verdiği iki vaaz.", [(t, t) for t in ["Balıkesir Vaazı", "Kastamonu Vaazı"]])
# --- Edebiyat ve tarih ---
book("safahat", "Safahat'tan Seçmeler", "Mehmet Âkif Ersoy", EDEB, "Küfe, Seyfi Baba, Bülbül ve başka şiirler.", [(clean(t), t) for t in a if "Vaazı" not in t], True)
book("madonna", "Kürk Mantolu Madonna", "Sabahattin Ali", EDEB, "1943 ilk baskısının metni, dönemin yazımıyla.", [("", "Kürk Mantolu Madonna")])
o = links("Kişi:Ömer Seyfettin")
hero = ["Forsa", "Pembe İncili Kaftan", "Başını Vermeyen Şehit", "Topuz", "Vire", "Teselli", "Ferman", "Kütük", "Diyet", "Büyücü", "Teke Tek", "Kızıl Elma Neresi?", "Yalnız Efe", "Üç Nasihat"]
life = ["Kaşağı", "Falaka", "And", "İlk Namaz", "İlk Cinayet", "Kesik Bıyık", "Yüksek Ökçeler", "Perili Köşk", "Keramet", "Kurbağa Duası", "Külah", "Rüşvet", "Nasıl Kurtarmış?", "Niçin Zengin Olmamış?", "Havyar", "Yüzakı", "Binecek Şey", "Çakmak", "Müjde", "Yeni Bir Hediye", "Tos", "Velinimet"]
book("seyfettin1", "Kahramanlık Hikâyeleri", "Ömer Seyfettin", EDEB, "Forsa, Pembe İncili Kaftan, Diyet ve başka tarihî hikâyeler.", [(t, t) for t in hero])
book("seyfettin2", "Çocukluk ve Hayat Hikâyeleri", "Ömer Seyfettin", EDEB, "Kaşağı, Falaka, Yüksek Ökçeler ve başka hikâyeler.", [(t, t) for t in life])
n = []
for i in range(1, 20):
    base = f"Nutuk/{i}. bölüm"
    sub = links(base, base + "/")
    if not sub:
        log.append(f"BOLUM BOS {base}")
    n += [(f"{i}. bölüm: {t.split('/')[-1]}", t) for t in sub]
book("nutuk", "Nutuk", "Mustafa Kemal Atatürk", EDEB, "1927'de okunan metin, dönemin diliyle. Belgeler bölümü hariç.", n)
h = [t for t in links("Kişi:Ahmet Haşim") if "Nurullah" not in t]
book("hasim", "Şiirler ve Yazılar", "Ahmet Haşim", EDEB, "Merdiven, O Belde ve Bize Göre'den yazılar.", [(clean(t).replace("Bize Göre/", "Bize Göre: "), t) for t in h], True)

json.dump(index, open(f"{OUT}/index.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
open("tools/books_log.txt", "w", encoding="utf-8").write("\n".join(log) + "\n")
print("\n".join(log))
