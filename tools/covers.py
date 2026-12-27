import requests,subprocess,os,urllib.parse,time
from PIL import Image,ImageDraw
S=requests.Session(); S.headers["User-Agent"]="BanaBirHarfOgret/0.1 (https://sviapp.com; iletisim@sviapp.com) requests"
C=[l.strip() for l in open('tools/cand.txt') if l.strip()]
sheet=None; W,H=300,430; log=[]
for i,n in enumerate(C):
    if i%10==0: sheet=Image.new('RGB',(W*10,H*2),'white')
    f='/tmp/p/a.pdf'; x=i%10
    try:
        with S.get('https://commons.wikimedia.org/wiki/Special:FilePath/'+urllib.parse.quote(n),stream=True,timeout=300) as r:
            r.raise_for_status(); open(f,'wb').write(r.content)
        for k in (1,3):
            subprocess.run(['pdftoppm','-f',str(k),'-l',str(k),'-scale-to','420','-jpeg','-singlefile',f,f'/tmp/p/{k}'],check=True)
            im=Image.open(f'/tmp/p/{k}.jpg'); im.thumbnail((W-6,H-24)); sheet.paste(im,(x*W,(k==3)*H+18))
        t=subprocess.run(['pdftotext','-f','1','-l','6',f,'-'],capture_output=True,text=True).stdout
        log.append(f"{i} {n} {os.path.getsize(f)//10**6}MB | "+' '.join(t.split())[:500])
    except Exception as e: log.append(f'{i} {n} HATA {str(e)[:100]}')
    ImageDraw.Draw(sheet).text((x*W+4,2),str(i),fill='red')
    if x==9 or i==len(C)-1: sheet.save(f'out/kapak{i//10}.jpg',quality=75)
    time.sleep(1)
open('out/kapak.txt','w').write('\n'.join(log))
