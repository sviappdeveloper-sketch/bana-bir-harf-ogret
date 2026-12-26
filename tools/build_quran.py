#!/usr/bin/env python3
"""604 sayfalik mushaf duzenine gore sayfa dosyalari uretir. Metin Tanzil'den oldugu gibi alinir."""
import json, os, re, sys
SRC, OUT = sys.argv[1], sys.argv[2]
load = lambda n: json.load(open(f"{SRC}/{n}.json", encoding="utf-8"))
ar = [(q["chapter"], q["verse"], q["text"].strip()) for q in load("ara-quransimple")["quran"]]
tr = {(q["chapter"], q["verse"]): q["text"].strip() for q in load("tur-elmalilihamdiya")["quran"]}
S = """Fâtiha Bakara Âl-i_İmrân Nisâ Mâide En'âm A'râf Enfâl Tevbe Yûnus Hûd Yûsuf Ra'd İbrâhîm Hicr Nahl İsrâ Kehf Meryem Tâhâ Enbiyâ Hac Mü'minûn Nûr Furkân Şuarâ Neml Kasas Ankebût Rûm Lokmân Secde Ahzâb Sebe' Fâtır Yâsîn Sâffât Sâd Zümer Mü'min Fussilet Şûrâ Zuhruf Duhân Câsiye Ahkâf Muhammed Fetih Hucurât Kâf Zâriyât Tûr Necm Kamer Rahmân Vâkıa Hadîd Mücâdele Haşr Mümtehine Saf Cum'a Münâfikûn Tegâbün Talâk Tahrîm Mülk Kalem Hâkka Meâric Nûh Cin Müzzemmil Müddessir Kıyâme İnsân Mürselât Nebe' Nâziât Abese Tekvîr İnfitâr Mutaffifîn İnşikâk Bürûc Târık A'lâ Gâşiye Fecr Beled Şems Leyl Duhâ İnşirâh Tîn Alak Kadir Beyyine Zilzâl Âdiyât Kâria Tekâsür Asr Hümeze Fîl Kureyş Mâûn Kevser Kâfirûn Nasr Tebbet İhlâs Felak Nâs""".split()
assert len(S) == 114 and len(ar) == 6236
refs = load("info")["pages"]["references"]
assert len(refs) == 604
bare = lambda x: re.sub("[\u064b-\u0652\u0670]", "", x)
os.makedirs(OUT, exist_ok=True)
seen = 0
for r in refs:
    a, b = (r["start"]["chapter"], r["start"]["verse"]), (r["end"]["chapter"], r["end"]["verse"])
    parts = []
    for c, v, t in ar:
        if not a <= (c, v) <= b:
            continue
        seen += 1
        if not parts or parts[-1]["n"] != c:
            parts.append(dict(n=c, ad=S[c - 1].replace("_", " "), v=[]))
        if v == 1 and c not in (1, 9):  # kaynak besmeleyi ilk ayetin basina ekliyor
            assert bare(t).startswith("بسم الله الرحمن الرحيم "), c
            w = t.split(" ")
            parts[-1]["b"], t = " ".join(w[:4]), " ".join(w[4:])
        parts[-1]["v"].append([v, t, tr[(c, v)]])
    json.dump(parts, open(f"{OUT}/{r['page']:03d}.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
assert seen == 6236, seen
print("tamam", seen)
