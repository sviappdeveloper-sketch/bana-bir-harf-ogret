import requests,time,json,collections
S=requests.Session(); S.headers["User-Agent"]="BanaBirHarfOgret/0.1 (https://sviapp.com; iletisim@sviapp.com) requests"
def api(host,**p):
    p.update(format="json",formatversion="2",maxlag="5")
    for k in range(6):
        r=S.get(f"https://{host}/w/api.php",params=p,timeout=60)
        if r.status_code==200 and 'error' not in r.json(): time.sleep(.1); return r.json()
        time.sleep(4*(k+1))
    return {}
def allp(host,key,**p):
    c={}
    while True:
        r=api(host,**p,**c); yield from r.get('query',{}).get(key,[])
        if 'continue' not in r: break
        c=r['continue']
W='tr.wikisource.org'
# ana alan: ust sayfa basina alt sayfa sayisi ve toplam boyut
tot=collections.Counter(); n=collections.Counter()
for p in allp(W,'pages',action='query',generator='allpages',gaplimit='500',gapfilterredir='nonredirects',prop='info'):
    b=p['title'].split('/')[0]; tot[b]+=p.get('length',0); n[b]+=1
open('out/wikisource.txt','w').write('\n'.join(f'{v}\t{n[k]}\t{k}' for k,v in tot.most_common(700)))
a=[p['title'] for p in allp(W,'allpages',action='query',list='allpages',apnamespace='100',aplimit='500')]
ns=api(W,action='query',meta='siteinfo',siprop='namespaces').get('query',{})
open('out/ns.txt','w').write(json.dumps({k:v.get('name') for k,v in ns.get('namespaces',{}).items()},ensure_ascii=False))
C='commons.wikimedia.org'
rows=[]; seen=set(); cats=['Category:PDF files in Turkish','Category:Books in Turkish','Category:PDF files in Ottoman Turkish','Category:Scanned Turkish texts in PDF','Category:Turkish-language books']
def cat(t,d):
    if t in seen or d>3: return
    seen.add(t)
    for m in allp(C,'categorymembers',action='query',list='categorymembers',cmtitle=t,cmlimit='500',cmtype='file|subcat'):
        if m['ns']==14: cat(m['title'],d+1)
        elif m['title'].lower().endswith(('.pdf','.djvu')): rows.append((t,m['title']))
for c in cats: cat(c,0)
open('out/commons_cats.txt','w').write('\n'.join(sorted(seen)))
fs=sorted({r[1] for r in rows}); info=[]
for i in range(0,len(fs),50):
    r=api(C,action='query',titles='|'.join(fs[i:i+50]),prop='imageinfo',iiprop='size|extmetadata|url',iiextmetadatafilter='LicenseShortName|Artist|DateTimeOriginal|ImageDescription')
    for p in r.get('query',{}).get('pages',[]):
        q=(p.get('imageinfo') or [{}])[0]; e=q.get('extmetadata',{})
        g=lambda k: ' '.join(__import__('re').sub('<[^>]+>',' ',str(e.get(k,{}).get('value',''))).split())[:90]
        info.append(f"{q.get('size',0)//1000000}MB\t{q.get('pagecount')}s\t{g('LicenseShortName')}\t{p['title'][5:]}\t{g('Artist')}\t{g('DateTimeOriginal')}")
open('out/commons.txt','w').write('\n'.join(info))
print(len(tot),len(fs))
