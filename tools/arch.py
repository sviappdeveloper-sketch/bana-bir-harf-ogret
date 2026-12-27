import requests,time
S=requests.Session(); out=[]
Q=['creator:(elmalılı OR elmalili)','title:("hak dini")','creator:(akseki)','title:(islam ahlak esasları)','creator:("ahmed naim" OR "ahmet naim" OR babanzade)','title:(tecrid sarih)','creator:("rıza tevfik" OR "riza tevfik")','creator:(gökalp OR gokalp)','title:("türkçülüğün esasları" OR "turkculugun esaslari")','creator:("yusuf akçura" OR "yusuf akcura")','title:("üç tarzı siyaset" OR "üç tarz-ı siyaset")','creator:("ahmet ağaoğlu" OR agaoglu)','creator:("mehmet ali ayni" OR "mehmed ali ayni")','creator:("said halim")','creator:(filibeli OR "ahmed hilmi")','creator:("mehmet akif" OR "mehmed akif")','creator:("izmirli")','creator:("fuad köprülü" OR köprülü)','title:(felsefe) AND language:(tur OR Turkish)','title:(filozof) AND language:(tur OR Turkish)','title:(tefsir) AND language:(tur OR Turkish)','title:(siyasetname OR "siyaset") AND language:(tur OR Turkish)','title:(peygamber) AND language:(tur OR Turkish)','creator:("cevdet paşa" OR "cevdet pasa")','title:("kısas-ı enbiya" OR "kisas")','title:(mesnevi) AND language:(tur OR Turkish)','title:("dede korkut")','title:(evliya çelebi seyahatname)','title:(kutadgu bilig)','title:(tarih) AND language:(tur OR Turkish) AND date:[1928-01-01 TO 1950-01-01]','language:(tur OR Turkish) AND date:[1929-01-01 TO 1945-12-31]']
for q in Q:
    out.append('## '+q)
    try:
        r=S.get('https://archive.org/advancedsearch.php',params={'q':f'({q}) AND mediatype:texts','fl[]':['identifier','title','creator','date','item_size','language','licenseurl','downloads'],'rows':60,'output':'json','sort[]':'downloads desc'},timeout=60).json()['response']
        out.append(str(r['numFound']))
        for d in r['docs']: out.append(f"{d['identifier'][:60]} | {str(d.get('title'))[:80]} | {str(d.get('creator'))[:40]} | {str(d.get('date'))[:4]} | {d.get('item_size',0)//10**6}MB | {str(d.get('licenseurl',''))[-25:]}")
    except Exception as e: out.append('HATA '+str(e)[:80])
    time.sleep(1)
open('out/archive.txt','w').write('\n'.join(out))
