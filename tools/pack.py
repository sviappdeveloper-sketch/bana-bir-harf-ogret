import requests,subprocess,os,re,json,time,html as H,urllib.parse,zipfile,unicodedata,sys
sys.path.insert(0,'tools')
S=requests.Session(); S.headers["User-Agent"]="BanaBirHarfOgret/0.1 (https://sviapp.com; iletisim@sviapp.com) requests"
C='https://commons.wikimedia.org/wiki/Special:FilePath/'
D,T,K,F,P='1 Dini','2 Tarih','3 Kültür ve edebiyat','4 Felsefe ve düşünce','5 Siyaset'
# (tur, ad, yazar, yil, kaynak dosya)
SCAN=[
(D,'Kur’an’dan Âyetler','Mehmet Âkif Ersoy (haz. Ömer Rıza Doğrul)','1944','ia:kurandanayetlert00mehm'),
(D,'Askere Din Kitabı','Ahmet Hamdi Akseki','1945','ia:McGillLibrary-isl_askere-din-kitabi_BP1883S6A41945-18890'),
(D,'Bektaşi Şairleri ve Nefesleri, Cilt 1-2','Sadeddin Nüzhet Ergun','','Bektaşi Şairleri ve Nefesleri 19 Asıra Kadar Cilt 1-2.pdf'),
(D,'Bektaşi-Kızılbaş Alevi Şairleri ve Nefesleri, Cilt 3','Sadeddin Nüzhet Ergun','','Bektaşi-Kızılbaş Alevi Şairleri ve Nefesleri cilt 3.pdf'),
(D,'Hatâyî Divanı','Şah İsmail (haz. Sadeddin Nüzhet Ergun)','','Hatayi Divani.pdf'),
(T,'Hicrî On Birinci Asırda İstanbul Hayatı','Ahmet Refik Altınay','1931','Hicri On Birinci Asırda İstanbul Hayatı (1000-1100).pdf'),
(T,'Hicrî On İkinci Asırda İstanbul Hayatı','Ahmet Refik Altınay','1930','Hicrî On İkinci Asırda İstanbul Hayatı (1100-1200).pdf'),
(T,'On Altıncı Asırda İstanbul Hayatı','Ahmet Refik Altınay','1935','On Altıncı Asırda İstanbul Hayatı.pdf'),
(T,'Anadolu’da Türk Aşiretleri','Ahmet Refik Altınay','1930','Anadolu\'da Türk Aşiretleri (966-1200).pdf'),
(T,'Osmanlı Devrinde Türkiye Madenleri','Ahmet Refik Altınay','1931','Osmanlı Devrinde Türkiye Madenleri.pdf'),
(T,'Naimâ','Ahmet Refik Altınay','1932','Naimâ.pdf'),
(T,'Tarih 1, Eski Zamanlar','Maarif Vekâleti','1931','Tarih I Tarihtenevelki Zamanlar ve Eski Zamanlar.pdf'),
(T,'Tarih 2, Orta Zamanlar','Maarif Vekâleti','1931','Tarih II Ortazamanlar.pdf'),
(T,'Tarih 3, Osmanlı-Türk Tarihi','Maarif Vekâleti','1931','Tarih III Yeni ve Yakın Zamanlarda Osmanlı-Türk Tarihi.pdf'),
(T,'Tarih 4, Türkiye Cumhuriyeti','Maarif Vekâleti','1931','Tarih IV Türkiye Cümhuriyeti.pdf'),
(T,'Mısır Tarihi','Yusuf Ziya Özer','','Mısır Tarihi.pdf'),
(T,'İstiklâl Harbimizin Esasları','Kâzım Karabekir','1951','İstiklal Harbimizin Esasları.pdf'),
(T,'Hâtıralarım 1872-1946','Ali Haydar Mithat','1946','Hatıralarım (1872-1946).pdf'),
(T,'Mehmet Ali Aynî’nin Hatıraları','Mehmet Ali Aynî','1945','Hatıralar (Mehmet Ali Ayni ).pdf'),
(T,'Zâlimâne Bir İdam Hükmü','Ebubekir Hâzım Tepeyran','1946','Zâlimâne Bir İdam Hükmü.pdf'),
(K,'Halk Edebiyatı Antolojisi','Sadeddin Nüzhet Ergun','1938','Halk Edebiyatı Antolojisi.pdf'),
(K,'Âşık Ömer, Hayatı ve Şiirleri','Sadeddin Nüzhet Ergun','','Aşık Ömer.pdf'),
(K,'Türk Şairleri, Cilt 1','Sadeddin Nüzhet Ergun','','Türk Şairleri 1.pdf'),
(K,'Türk Şairleri, Cilt 2','Sadeddin Nüzhet Ergun','','Türk Şairleri 2.pdf'),
(K,'Şeyh Galib, Hayatı ve Eserleri','Sadeddin Nüzhet Ergun','1935','Şeyh Galib.pdf'),
(K,'İstanbul Meşahirine Ait Mezar Kitabeleri','Sadeddin Nüzhet Ergun','1932','İstanbul Meşahirine Ait Mezar Kitabeleri.pdf'),
(K,'Namık Kemal','Ali Ekrem Bolayır','1930','Namık Kemal.pdf'),
(K,'Tiyatro Tarihi, Yunan ve Latin Tiyatrosu','Selim Nüzhet Gerçek','','Yunan ve Latin Tiyatrosu Tarihi.pdf'),
(F,'Felsefe ve Gramer Terimleri','Türk Dil Kurumu','1942','ia:felsefe-ve-gramer-terimleri-1942'),
(F,'İhtilâl mi İnkılâp mı','Ahmet Ağaoğlu','1942','ia:McGillLibrary-isl_ihtilal-mi-inkilap-mi_DR589A3261942-17969'),
(P,'Kamâlizm','Şeref Aykut','1936','Kamâlizm.pdf'),
(P,'Lozan, Cilt 1','M. Cemil Bilsel','1933','Lozan Cilt 1 01.pdf'),
(P,'Lozan, Cilt 2','M. Cemil Bilsel','1933','Lozan Cilt 2.pdf'),
(P,'Ankara’nın İlk Günleri','Yunus Nadi','1955','Ankara\'nın İlk Günleri.pdf'),
(P,'Birinci Büyük Millet Meclisi’nin Açılışı ve İsyanlar','Yunus Nadi','1955','Birinci Büyük Millet Meclisinin Açılışı ve İsyanlar.pdf'),
(P,'Ali Galip Hâdisesi','Yunus Nadi','1955','Ali Galip Hadisesi.pdf'),
(P,'Çerkes Ethem Kuvvetlerinin İhaneti','Yunus Nadi','1955','Çerkes Ethem Kuvvetlerinin İhaneti.pdf'),
(P,'C.H.P. On Beşinci Yıl Kitabı','Cumhuriyet Halk Partisi','1938','C.H.P. 15. Yıl Kitabı (1938).pdf'),
]
APP={'meal':D,'mevlid':D,'yunus':D,'mesnevi':D,'vaazlar':D,'safahat':K,'madonna':K,'seyfettin1':K,'seyfettin2':K,'hasim':K,'nutuk':P}
# Vikikaynak'tan yeni derlemeler: (tur, ad, yazar, sayfalar, siir)
WS=[
(T,'Orhun Yazıtları','Göktürk dönemi',['Orhun Yazıtları (Kül Tigin)','Orhun Yazıtları (Bilge Kağan)','Orhun Yazıtları (Tonyukuk)'],True),
(T,'Sefâretnâme-i Şâhî','',['Sefâretnâme-i Şâhî'],False),
(T,'Tarih-i Kamaniçe','',['Tarih-i Kamaniçe'],False),
(T,'Girid Cezire Tarihi','',['Girid Cezire Tarihi'],False),
(K,'Leylâ vü Mecnûn','Fuzûlî',['Leylâ vü Mecnûn/*'],True),
(K,'Rübâb-ı Şikeste','Tevfik Fikret',['Rübâb-ı Şikeste/*'],True),
(F,'Terkîb-i Bend ve Tercî-i Bend','Ziya Paşa',['Terkîb-i bend (Ziya Paşa)','Terci-i bend (Ziya Paşa)'],True),
(F,'Modern Devlet Anlayışının Felsefi Temelleri','',['Modern Devlet Anlayışının Felsefi Temelleri'],False),
(F,'Nietzsche ve Nihilizm','',['Nietzsche ve Nihilizm Tarihsel Bir Yazgı Olarak Nihilizm: Avrupa Nihilizminin Tarihi, Kökeni ve Egemen Olma Aşamaları'],False),
(P,'Osmanlı’dan Cumhuriyet’e Siyasi Belgeler','Derleme',['Sened-i İttifak','Tanzimat Fermanı','Islahat Fermanı','Kânûn-ı Esâsî','Kânûn-ı Esâsî/*','II. Abdülhamid\'in Meclis-i Mebusan\'ı açış nutku','Teşkîlât-ı Esâsîye Kanunu (1921)','Teşkîlât-ı Esâsîye Kanunu (1924)','Teşkîlât-ı Esâsîye Kanunu (1924)/*'],False),
]
src=open('tools/fetch_books.py',encoding='utf-8').read()
g={}; exec(src[:src.index('index = []')],g)
OUT='/tmp/pk'; log=[]; rows=[]
os.makedirs('out',exist_ok=True)
CSS='''@page{size:148mm 210mm;margin:16mm 15mm 18mm;@bottom-center{content:counter(page);font:9pt "Noto Serif"}}@page:first{@bottom-center{content:none}}
body{font:11pt/1.5 "Noto Serif",serif;hyphens:auto}.k{height:165mm;display:flex;flex-direction:column;justify-content:center;text-align:center;page-break-after:always}
.k h1{font-size:25pt;line-height:1.25;margin:0 0 8mm}.k p{margin:1mm 0;font-size:12pt}.n{font-size:9pt;color:#444;page-break-after:always}
.i a{color:#000;text-decoration:none;display:block;margin:1.2mm 0}.i a::after{content:leader(".") target-counter(attr(href),page)}h2{font-size:15pt;page-break-after:avoid;margin:0 0 5mm;hyphens:none}
section{page-break-before:always}p{margin:0 0 2.5mm;text-align:justify}.v p{text-align:left;hyphens:none;page-break-inside:avoid;margin-bottom:5mm}'''
def pdf(kind,title,author,ch,verse,note,path):
    e=H.escape; h=[f'<html lang=tr><meta charset=utf-8><style>{CSS}</style><div class=k><h1>{e(title)}</h1><p>{e(author)}</p></div><div class=n><p>{e(note)}</p></div>']
    if len(ch)>1: h.append('<div class=i><h2>İçindekiler</h2>'+''.join(f'<a href="#b{i}">{e(c["t"] or str(i+1))} </a>' for i,c in enumerate(ch))+'</div>')
    for i,c in enumerate(ch): h.append(f'<section id=b{i} class={"v" if verse else "d"}><h2>{e(c["t"])}</h2>'+''.join('<p>'+e(p).replace('\n','<br>')+'</p>' for p in c['p'])+'</section>')
    open('/tmp/a.html','w',encoding='utf-8').write(''.join(h)); subprocess.run(['weasyprint','-q','/tmp/a.html',path],check=True)
def add(kind,title,author,year,make,lic,url):
    d=f'{OUT}/{kind}'; os.makedirs(d,exist_ok=True); fn=re.sub(r'[’\'/:]','',f'{title}{" - "+author if author else ""}')[:110].strip('. ')+'.pdf'; path=f'{d}/{fn}'
    try:
        make(path); n=int(re.search(r'Pages:\s+(\d+)',subprocess.run(['pdfinfo',path],capture_output=True,text=True).stdout)[1])
        rows.append(dict(kind=kind,title=title,author=author,year=year,pages=n,mb=round(os.path.getsize(path)/1e6,1),lic=lic,url=url,file=fn))
    except Exception as x:
        log.append(f'HATA {title}: {str(x)[:200]}')
        if os.path.exists(path): os.remove(path)
def get(u,path):
    for k in range(4):
        try:
            with S.get(u,stream=True,timeout=300) as r:
                r.raise_for_status()
                with open(path,'wb') as f:
                    for c in r.iter_content(1<<20): f.write(c)
            if open(path,'rb').read(5)!=b'%PDF-': raise ValueError('pdf degil')
            return
        except Exception as x: err=x; time.sleep(8)
    raise err
def scan(s):
    def m(path):
        if s.startswith('ia:'):
            i=s[3:]; fs=S.get(f'https://archive.org/metadata/{i}',timeout=60).json()['files']
            p=sorted([f for f in fs if f['name'].lower().endswith('.pdf') and '_bw' not in f['name']],key=lambda f:int(f.get('size',9e9)))
            get(f'https://archive.org/download/{i}/'+urllib.parse.quote(p[0]['name']),path)
        else: get(C+urllib.parse.quote(s),path)
        if os.path.getsize(path)>30e6:
            subprocess.run(['gs','-q','-dNOPAUSE','-dBATCH','-sDEVICE=pdfwrite','-dPDFSETTINGS=/ebook',f'-sOutputFile=/tmp/c.pdf',path],check=False)
            if os.path.exists('/tmp/c.pdf') and 1e5<os.path.getsize('/tmp/c.pdf')<os.path.getsize(path)*.8: os.replace('/tmp/c.pdf',path)
    return m
for k,t,a,y,s in SCAN:
    u='https://archive.org/details/'+s[3:] if s.startswith('ia:') else 'https://commons.wikimedia.org/wiki/File:'+s.replace(' ','_')
    add(k,t,a,y,scan(s),'Telif süresi dolmuş',u); time.sleep(1)
NOTE='Metin Vikikaynak’tan alınmıştır (tr.wikisource.org), CC BY-SA 4.0. Dönemin yazımı korunmuştur.'
R='https://raw.githubusercontent.com/sviappdeveloper-sketch/bana-bir-harf-ogret/main/app/src/main/assets/books/'
for b in S.get(R+'index.json').json():
    ch=S.get(R+b['id']+'.json').json(); add(APP[b['id']],b['title'],b['author'],'',lambda p:pdf(None,b['title'],b['author'],ch,b.get('verse'),NOTE,p),'Telif süresi dolmuş, metin CC BY-SA 4.0','https://tr.wikisource.org')
for k,t,a,pp,v in WS:
    ch=[]; bad=''
    for q in pp:
        if q.endswith('/*'): names=sorted([x['title'] for x in g['api'](action='query',list='allpages',apprefix=q[:-1],aplimit='500')['query']['allpages']])
        else: names=[q]
        for n in names:
            root=g['html'](n)
            if root is None: continue
            raw=root.get_text(' '); m=re.search(r'(Creative Commons[^.]{0,80}|kamu malı[^.]{0,60}|telif[^.]{0,120})',raw,re.I); bad+=f' [{n[:30]}: {" ".join(m[0].split())[:90] if m else "ibare yok"} | {" ".join(raw.split())[:160]}]' if len(ch)<3 else ''
            x=g['tidy'](g['text'](n,v))
            if sum(map(len,x))>200: ch+=g['split'](n.split('/')[-1] if '/' in n else re.sub(r' \((Ziya Paşa)\)','',n),x)
    log.append(f'VK {t}: {len(ch)} bölüm'+bad)
    if ch: add(k,t,a,'',lambda p:pdf(None,t,a,ch,v,NOTE,p),'CC BY-SA 4.0','https://tr.wikisource.org/wiki/'+pp[0].replace('/*','').replace(' ','_'))
log+=g['log']
rows.sort(key=lambda r:(r['kind'],r['title']))
kay='BU PAKETTEKİ KİTAPLAR VE KAYNAKLARI\n\n'+'\n\n'.join(f"{r['title']}\n{r['author']} {r['year']}\nBölüm: {r['kind'][2:]}, {r['pages']} sayfa\nDurum: {r['lic']}\nKaynak: {r['url']}" for r in rows)
open(f'{OUT}/KAYNAKLAR.txt','w',encoding='utf-8').write(kay)
json.dump(rows,open('out/kitaplar.json','w'),ensure_ascii=False,indent=1); open('out/log.txt','w').write('\n'.join(log))
Z='/tmp/Kitap-Paketi.zip'
with zipfile.ZipFile(Z,'w',zipfile.ZIP_STORED) as z:
    for r,_,fs in os.walk(OUT):
        for f in sorted(fs): z.write(f'{r}/{f}',os.path.relpath(f'{r}/{f}',OUT))
print(len(rows),sum(r['mb'] for r in rows))
# kontrol sayfasi: her kitabin ilk ve orta sayfasi
from PIL import Image
N=12; W=Image.new('RGB',(N*2*110,((len(rows)-1)//N+1)*160),'white')
for i,r in enumerate(rows):
    for j,pg in enumerate((1,max(2,r['pages']//2))):
        subprocess.run(['pdftoppm','-f',str(pg),'-l',str(pg),'-scale-to','156','-jpeg','-singlefile',f"{OUT}/{r['kind']}/{r['file']}",'/tmp/x'])
        try: W.paste(Image.open('/tmp/x.jpg').convert('RGB'),((i%N*2+j)*110,i//N*160))
        except Exception as e: pass
W.save('out/kontrol.jpg',quality=80)
