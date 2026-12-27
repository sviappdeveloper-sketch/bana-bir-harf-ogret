#!/usr/bin/env python3
"""Icerigi kaynak veri dosyalarindan (Tanzil / hadith-api) alip content.json uretir.
Arapca metinler ve mealler elle yazilmaz, kaynaktan okunur."""
import json, os, re, sys

SRC, OUT = sys.argv[1], sys.argv[2]
load = lambda n: json.load(open(f"{SRC}/{n}.json", encoding="utf-8"))
ar = {(q["chapter"], q["verse"]): q["text"] for q in load("ara-quransimple")["quran"]}
tr = {(q["chapter"], q["verse"]): q["text"] for q in load("tur-elmalilihamdiya")["quran"]}
hd = {c: {h["hadithnumber"]: h["text"] for h in load(f"h-ara-{c}")["hadiths"]} for c in ("bukhari", "muslim", "tirmidhi")}
MEAL = "Meal: Elmalılı Hamdi Yazır (sadeleştirilmiş, tanzil.net)"
TEFSIR = "Özetlenen kaynaklar: İbn Kesîr, Tefsîru'l-Kur'âni'l-Azîm; Sa'dî, Teysîru'l-Kerîmi'r-Rahmân"


def ayet(sure, ad, vs, baslik, tefsir, dusun, kaynak=TEFSIR):
    a = [ar[(sure, v)] for v in vs]
    if vs[0] == 1:  # veri kaynagi besmeleyi ilk ayete ekliyor; ilk dort kelimeyi ayir
        bare = re.sub("[\u064b-\u0652\u0670]", "", a[0])
        assert bare.startswith("بسم الله الرحمن الرحيم ")
        a[0] = " ".join(a[0].split(" ")[4:])
    ref = f"{ad} Suresi, {vs[0]}" + (f"-{vs[-1]}" if len(vs) > 1 else "") + ". ayet"
    return dict(arabic=" ۝ ".join(a), text=". ".join(tr[(sure, v)].rstrip(".") for v in vs) + ("?" if re.search(r"m[iıuü](dir)?$", tr[(sure, vs[-1])]) else "." + ('"' if sum(tr[(sure, v)].count('"') for v in vs) % 2 else "")),
                ref=ref, title=baslik, tefsir=tefsir, dusun=dusun, source=MEAL + "\n" + kaynak)


def hadis(c, no, start, end, text, ref, yorum, uygula):
    t = re.sub("[\u200e\u200f\"]", "", hd[c][no])
    t = re.sub(r"\s+", " ", t)
    # Hareke sirasi kaynaktan kaynaga degisir: harekesiz ara, harekeli kes.
    bare = lambda x: re.sub("[\u064b-\u0652\u0670]", "", x).translate(str.maketrans("أإآى", "اااي"))
    pos = [k for k, ch in enumerate(t) if bare(ch)]
    b = bare(t)
    i0 = b.index(bare(start))
    j0 = b.index(bare(end), i0) + len(bare(end))
    i, j = pos[i0], pos[j0] if j0 < len(pos) else len(t)
    return dict(arabic=t[i:j].strip(), text=text, ref=ref, yorum=yorum, uygula=uygula)


def w(en, oku, tur, tr_, *s):
    return dict(en=en, oku=oku, tur=tur, tr=tr_, s=[dict(en=a, tr=b) for a, b in s])


def tavsiye(baslik, kisa, hazirlik, adimlar, neden, ipucu):
    return dict(title=baslik, text=kisa, hazirlik=hazirlik, adimlar=adimlar, neden=neden, ipucu=ipucu)


def soz(text, kim, anlam, hayat):
    return dict(text=text, ref=kim, anlam=anlam, hayat=hayat)


days = [
 dict(tema="Okumak",
  words=[
   w("Knowledge", "nolıç", "isim", "Bilgi", ("Knowledge grows when you share it.", "Bilgi paylaştıkça artar."), ("She has a good knowledge of history.", "Tarih bilgisi iyidir.")),
   w("Read", "riid", "fiil", "Okumak", ("I read ten pages every night.", "Her gece on sayfa okurum."), ("Can you read this sign?", "Bu tabelayı okuyabiliyor musun?")),
   w("Pen", "pen", "isim", "Kalem", ("May I borrow your pen?", "Kalemini ödünç alabilir miyim?"), ("He always carries a pen in his pocket.", "Cebinde hep bir kalem taşır.")),
   w("Teach", "tiiç", "fiil", "Öğretmek", ("My mother taught me to read.", "Bana okumayı annem öğretti."), ("They teach English at this school.", "Bu okulda İngilizce öğretiyorlar.")),
   w("Letter", "ledır", "isim", "Harf, mektup", ("The word 'book' has four letters.", "'Book' kelimesinde dört harf var."), ("I wrote a letter to my teacher.", "Öğretmenime bir mektup yazdım."))],
  ayet=ayet(96, "Alak", [1, 2, 3, 4, 5], "İlk emir: Oku",
   ["Bu ayetler Kur'an'dan ilk inen ayetlerdir. Hz. Âişe'nin rivayetine göre Hira mağarasında melek üç defa “Oku” demiş, Peygamber Efendimiz (s.a.v.) “Ben okuma bilmem” karşılığını vermiş, ardından bu ayetler inmiştir.",
    "İbn Kesîr bu ayetleri Allah'ın kullarına ilk rahmeti ve ilk nimeti olarak anlatır. İnsan küçücük bir başlangıçtan yaratılmış, bilmediklerini öğrenme kabiliyetiyle değer kazanmıştır.",
    "Kalemin anılması yazının önemine işaret eder. İbn Kesîr bilginin zihinde, dilde ve yazıda bulunduğunu, yazının diğer ikisini de içine aldığını söyler."],
   "Bugün okuduğun bir şeyden tek bir cümleyi kendi el yazınla bir yere yaz."),
  hadis=hadis("muslim", 6853, "مَنْ سَلَكَ طَرِيقًا", "إِلَى الْجَنَّةِ",
   "Kim ilim öğrenmek için bir yola girerse, Allah o sebeple ona cennete giden bir yolu kolaylaştırır.", "Müslim, Zikir, 2699",
   ["Hadis, öğrenmenin sonucunu değil yola çıkmayı övüyor. Hedefe henüz varmamış olmak kişiyi bu müjdenin dışında bırakmaz.",
    "“Yol” hem gerçek yolculuk hem de öğrenmek için tutulan her yöntem olarak anlaşılabilir: derse gitmek, kitap açmak, bilene sormak."],
   "Uzun süredir merak ettiğin bir konuda bugün bir adım at: bir kitap seç ya da bilen birine sor."),
  soz=soz("İlim ilim bilmektir, ilim kendin bilmektir.", "Yunus Emre",
   "Yunus Emre'ye göre bilgi, insanı kendini tanımaya götürdüğünde yerini bulur. Şiirin devamında, kendini bilmeyenin okumasının boşa gideceğini söyler.",
   "Bugün öğrendiğin bir şeyin ardından kendine sor: Bu bende neyi değiştiriyor?"),
  tavsiye=tavsiye("Günde 10 dakika kitap oku", "Bugün yalnızca 10 dakika kitap oku. Süre dolunca istersen bırak.",
   ["Elinin altında duran bir kitap seç, yeni kitap aramaya zaman harcama.", "Telefonunu sessize alıp başka bir odaya bırak.", "Her gün zaten yaptığın bir işin hemen sonrasını okuma vakti yap: çaydan sonra ya da yatmadan önce."],
   ["10 dakikalık bir süre kur.", "Kaldığın yerden başla, geri dönüp tekrar okuma.", "Süre bitince okuduğun yerden aklında kalan tek cümleyi söyle.", "Kitabı yarın göreceğin yere bırak."],
   "Kısa ve sabit bir süre başlamayı kolaylaştırır. Günde 10 dakika, yılda yaklaşık 60 saat okuma demektir.",
   "Bir günü kaçırırsan ertesi gün süreyi iki katına çıkarma, yine 10 dakika oku.")),

 dict(tema="Kolaylık",
  words=[
   w("Easy", "iizi", "sıfat", "Kolay", ("The first step is easy.", "İlk adım kolaydır."), ("This recipe is quick and easy.", "Bu tarif hızlı ve kolay.")),
   w("Difficult", "difikılt", "sıfat", "Zor", ("The exam was more difficult than I expected.", "Sınav beklediğimden zordu."), ("It is difficult to say goodbye.", "Vedalaşmak zordur.")),
   w("Patience", "peyşıns", "isim", "Sabır", ("Teaching children takes patience.", "Çocuklara bir şey öğretmek sabır ister."), ("Thank you for your patience.", "Sabrınız için teşekkür ederim.")),
   w("Hope", "houp", "isim / fiil", "Umut, ummak", ("I hope you feel better soon.", "Umarım yakında iyileşirsin."), ("There is always hope.", "Her zaman umut vardır.")),
   w("Begin", "bigin", "fiil", "Başlamak", ("Let's begin with a simple question.", "Basit bir soruyla başlayalım."), ("The lesson begins at nine.", "Ders dokuzda başlar."))],
  ayet=ayet(94, "İnşirah", [5, 6], "Zorlukla beraber kolaylık",
   ["Ayet kolaylığın zorluktan sonra değil, zorlukla beraber olduğunu bildirir ve bu haber hemen ardından bir kez daha tekrarlanır. İbn Kesîr bu tekrarın haberi pekiştirdiğini söyler.",
    "Müfessirler ince bir dil özelliğine dikkat çeker: Arapçada “zorluk” iki ayette de belirli, “kolaylık” ise belirsiz gelir. Bundan, tek bir zorluğa karşı iki kolaylık anlamı çıkarılmıştır. Hasan-ı Basrî “Bir zorluk iki kolaylığa galip gelemez” sözünü nakleder.",
    "Sa'dî, zorluk ne kadar büyük olursa olsun kolaylığın ona eşlik ettiğini, bunun büyük bir müjde olduğunu belirtir."],
   "Şu an zorlandığın bir konuyu düşün. Onunla birlikte gelen küçük bir kolaylık ya da destek var mı?"),
  hadis=hadis("bukhari", 69, "يَسِّرُوا", "وَلاَ تُنَفِّرُوا",
   "Kolaylaştırın, zorlaştırmayın; müjdeleyin, nefret ettirmeyin.", "Buhârî, İlim, 69",
   ["Buhârî bu hadisi ilimle ilgili bölümde nakleder. Bir şeyi anlatırken karşıdakini bıktırmamak, öğretmenin de parçasıdır.",
    "Kolaylaştırmak işi önemsizleştirmek değildir. Kişinin taşıyabileceği yerden başlamak ve ona umut vermektir."],
   "Bugün birine bir şey anlatırken önce en kolay yerinden başla ve iyi yaptığı şeyi söyle."),
  soz=soz("Başlayan, işin yarısını bitirmiştir.", "Horatius, Epistulae I, 2",
   "Romalı şair Horatius'un Latince “Dimidium facti, qui coepit, habet” dizesinin çevirisidir. Aynı mısranın devamında bilge olmaya cesaret etmeyi ve başlamayı öğütler.",
   "Ertelediğin işin yalnızca ilk iki dakikasını şimdi yap."),
  tavsiye=tavsiye("Zor bir işi küçük parçalara böl", "Gözünde büyüyen bir işi seç ve onu 15 dakikalık parçalara ayır.",
   ["Seni en çok bekleten tek bir iş seç.", "Bir kâğıt ve kalem al.", "Bugün bu işe ayırabileceğin süreyi gerçekçi biçimde belirle."],
   ["İşin bittiğinde nasıl görüneceğini bir cümleyle yaz.", "Oraya götüren adımları alt alta sırala.", "15 dakikadan uzun sürecek her adımı ikiye böl.", "Yalnızca birinci adımı bugün yap ve üstünü çiz."],
   "Belirsiz ve büyük bir iş nereden başlanacağını göstermez. Küçük ve net bir adım ise hemen yapılabilir.",
   "Adımları fiille yaz: “Sunum” yerine “Sunumun başlıklarını yaz”.")),

 dict(tema="Emek",
  words=[
   w("Effort", "efırt", "isim", "Çaba, emek", ("Your effort will pay off.", "Emeğinin karşılığını alacaksın."), ("Learning a language takes effort.", "Dil öğrenmek çaba ister.")),
   w("Success", "sıkses", "isim", "Başarı", ("Success comes with practice.", "Başarı pratikle gelir."), ("The project was a great success.", "Proje büyük bir başarıydı.")),
   w("Achieve", "ıçiiv", "fiil", "Başarmak, ulaşmak", ("She achieved her goal this year.", "Bu yıl hedefine ulaştı."), ("You can achieve more with a plan.", "Bir planla daha fazlasını başarabilirsin.")),
   w("Habit", "hebit", "isim", "Alışkanlık", ("Reading is a good habit.", "Okumak iyi bir alışkanlıktır."), ("I am trying to change this habit.", "Bu alışkanlığı değiştirmeye çalışıyorum.")),
   w("Improve", "impruuv", "fiil", "Geliştirmek", ("I want to improve my English.", "İngilizcemi geliştirmek istiyorum."), ("His writing improved in a month.", "Yazısı bir ayda gelişti."))],
  ayet=ayet(53, "Necm", [39, 40], "İnsana çalıştığı vardır",
   ["Ayetler, Hz. İbrahim ve Hz. Musa'ya verilen sahifelerde de bulunan ilkeleri hatırlatır. Hemen önceki ayette kimsenin başkasının günahını yüklenmeyeceği bildirilir.",
    "İbn Kesîr bu ikisini birlikte açıklar: İnsana başkasının günahı yüklenmediği gibi, kazandığı karşılık da kendi emeğindendir.",
    "İbn Kesîr ayrıca faydalanılan ilim, süregelen sadaka ve hayırlı evladın da kişinin kendi emeğinden sayıldığını, dua ile sadakanın ölüye ulaştığında ise görüş birliği bulunduğunu belirtir."],
   "Bugün sonucunu hemen göremeyeceğin hangi emeği verdin?"),
  hadis=hadis("bukhari", 6465, "أَدْوَمُهَا", "وَإِنْ قَلَّ",
   "Peygamberimize “Allah'a en sevimli amel hangisidir?” diye soruldu. “Az da olsa devamlı olanıdır” buyurdu.", "Buhârî, Rikâk, 6465",
   ["Hadisi Hz. Âişe nakleder. Rivayetin devamında, amellerden güç yetirilebilecek kadarının üstlenilmesi öğütlenir.",
    "Ölçü çokluk değil sürekliliktir. Birkaç gün çok yapıp bırakmaktansa az yapıp sürdürmek teşvik edilir."],
   "Her gün yapabileceğin kadar küçük bir iyilik ya da çalışma seç ve bugün başla."),
  soz=soz("Allah'a dayan, sa'ye sarıl, hikmete râm ol; yol varsa budur, bilmiyorum başka çıkar yol.", "Mehmet Âkif Ersoy, Safahat",
   "“Sa'y” çalışmak, “hikmete râm olmak” ise hikmete uymaktır. Âkif güvenmeyi, çalışmayı ve bilgiyle hareket etmeyi birbirinden ayırmaz.",
   "Bugünkü bir işinde üçünü birlikte dene: niyet et, çalış, bilene danış."),
  tavsiye=tavsiye("25 dakika tek işe odaklan", "Bugün bir işi 25 dakika bölünmeden yap, ardından 5 dakika mola ver.",
   ["Yapacağın tek işi önceden seç.", "Masanda yalnızca o iş için gerekenleri bırak.", "Yanına boş bir kâğıt koy, aklına gelen başka işleri oraya yazacaksın."],
   ["Süreyi 25 dakikaya kur.", "Aklına başka bir şey gelirse kâğıda yaz ve işine dön.", "Süre dolunca dur, kalk ve 5 dakika ekrandan uzaklaş.", "Gücün varsa bir tur daha yap."],
   "Pomodoro tekniği olarak bilinen bu yöntem, işin başını ve sonunu belli ettiği için dikkati toplamayı kolaylaştırır.",
   "25 dakika uzun geliyorsa 15 dakikayla başla.")),

 dict(tema="Bilgi",
  words=[
   w("Learn", "lörn", "fiil", "Öğrenmek", ("We learn from our mistakes.", "Hatalarımızdan öğreniriz."), ("I am learning five words a day.", "Günde beş kelime öğreniyorum.")),
   w("Wisdom", "vizdım", "isim", "Bilgelik, hikmet", ("Wisdom comes with experience.", "Bilgelik tecrübeyle gelir."), ("My grandfather was a man of wisdom.", "Dedem bilge bir insandı.")),
   w("Mind", "maynd", "isim", "Akıl, zihin", ("Reading keeps your mind active.", "Okumak zihnini canlı tutar."), ("I changed my mind.", "Fikrimi değiştirdim.")),
   w("Understand", "andırstend", "fiil", "Anlamak", ("I don't understand this sentence.", "Bu cümleyi anlamıyorum."), ("She understands both languages.", "İki dili de anlıyor.")),
   w("Question", "kvesçın", "isim", "Soru", ("That is a good question.", "Bu güzel bir soru."), ("Ask a question if you are not sure.", "Emin değilsen soru sor."))],
  ayet=ayet(39, "Zümer", [9], "Bilenle bilmeyen bir olmaz",
   ["Ayet, geceleyin secde ederek ve ayakta durarak Rabbine yönelen, ahiretten çekinen ve rahmet uman kişiyi anlatır, sonra bilenlerle bilmeyenlerin bir olup olmadığını sorar.",
    "Sa'dî bu soruyu aklın da kabul ettiği açık bir farkın hatırlatılması olarak yorumlar: Geceyle gündüz, ışıkla karanlık nasıl bir değilse bu ikisi de bir değildir.",
    "Ayette bilginin ibadet, sorumluluk ve umutla birlikte anılması dikkat çeker. Sa'dî akıl sahiplerini, bilgiyi bilgisizliğe tercih eden ve işin sonunu düşünen kişiler olarak açıklar."],
   "Bildiğin hâlde henüz hayatına geçirmediğin bir şey var mı?"),
  hadis=hadis("bukhari", 5027, "خَيْرُكُمْ", "وَعَلَّمَهُ",
   "Sizin en hayırlınız, Kur'an'ı öğrenen ve öğretendir.", "Buhârî, Fedâilü'l-Kur'ân, 5027",
   ["Hadisi Hz. Osman nakleder. Öğrenmek ve öğretmek yan yana anılır, bilginin kişide kalmayıp aktarılması istenir.",
    "Rivayetin devamında tâbiînden Ebû Abdurrahman es-Sülemî, uzun yıllar Kur'an öğretmesinin sebebinin bu hadis olduğunu söyler."],
   "Bildiğin bir sureyi, duayı ya da anlamını bugün evden biriyle paylaş."),
  soz=soz("İnsan öğretirken öğrenir.", "Seneca, Ahlak Mektupları, 7",
   "Latince aslı “Homines dum docent discunt” sözüdür. Seneca bu mektupta, insanı daha iyi kılacak kişilerle birlikte olmayı ve bunun iki yönlü işlediğini anlatır.",
   "Bugün öğrendiğin bir şeyi bir başkasına iki cümleyle anlat."),
  tavsiye=tavsiye("Öğrendiğini birine anlat", "Bugün öğrendiğin tek bir şeyi, hiç bilmeyen birine anlatır gibi anlat.",
   ["Anlatacağın tek bir konu seç, küçük olsun.", "Bir kâğıda konunun adını yaz.", "Dinleyecek biri yoksa sesli olarak kendine anlatmaya hazırlan."],
   ["Nota bakmadan, basit kelimelerle anlat.", "Takıldığın yeri işaretle, bilmediğin yer orasıdır.", "Kaynağa dönüp yalnızca o kısmı yeniden oku.", "Bir örnek ekleyerek baştan anlat."],
   "Anlatmak, bildiğini sandığın ama açıklayamadığın yerleri ortaya çıkarır. Hatırlamaya çalışmak da bilginin kalıcılığını artırır.",
   "Çocuklara anlatmak en iyi denemedir, anlamadıklarını hemen söylerler.")),

 dict(tema="Zaman",
  words=[
   w("Time", "taym", "isim", "Zaman", ("Time passes quickly.", "Zaman çabuk geçer."), ("I don't have time today.", "Bugün vaktim yok.")),
   w("Today", "tıdey", "zarf", "Bugün", ("What did you learn today?", "Bugün ne öğrendin?"), ("Today is a new beginning.", "Bugün yeni bir başlangıç.")),
   w("Waste", "veyst", "fiil / isim", "Boşa harcamak, israf", ("Don't waste your time.", "Vaktini boşa harcama."), ("It was a waste of money.", "Para israfıydı.")),
   w("Plan", "plen", "isim / fiil", "Plan, planlamak", ("We need a simple plan.", "Basit bir plana ihtiyacımız var."), ("I plan my week on Sundays.", "Haftamı pazar günleri planlarım.")),
   w("Early", "örli", "sıfat / zarf", "Erken", ("I wake up early.", "Erken kalkarım."), ("We arrived ten minutes early.", "On dakika erken vardık."))],
  ayet=ayet(103, "Asr", [1, 2, 3], "Zamana yemin",
   ["İbn Kesîr “asr” kelimesini, insanların iyi ve kötü işlerinin içinde gerçekleştiği zaman olarak açıklar. İkindi vakti olduğunu söyleyenler de vardır.",
    "Sure, insanın ziyanda olduğunu bildirir ve dört özelliği taşıyanları bunun dışında tutar: iman, iyi işler, hakkı tavsiye etmek ve sabrı tavsiye etmek.",
    "Sa'dî bu dördünü ikiye ayırır: İlk ikisiyle insan kendini, son ikisiyle başkalarını olgunlaştırır. İmam Şâfiî'nin, insanların bu sure üzerinde düşünmelerinin onlara yeteceğini söylediği nakledilir."],
   "Bugünün hangi saatini, geriye dönüp baktığında iyi ki öyle geçirmişim diyeceğin şekilde kullanabilirsin?"),
  hadis=hadis("muslim", 6774, "احْرِصْ", "وَلاَ تَعْجِزْ",
   "Sana fayda veren şeye gayret et, Allah'tan yardım iste ve acze düşme.", "Müslim, Kader, 2664",
   ["Bu cümle, güçlü mümin ile zayıf müminin anlatıldığı daha uzun bir hadisin parçasıdır. Hadiste her ikisinde de hayır bulunduğu söylenir.",
    "Üç öğüt birbirini tamamlar: faydalı olanı seçmek, yardım istemek ve vazgeçmemek. Hadisin devamında başa gelen bir şeyin ardından “keşke şöyle yapsaydım” deyip durmaktan sakındırılır."],
   "Bugün “keşke” dediğin bir şeyi “bundan sonra” ile başlayan bir cümleye çevir."),
  soz=soz("Bugünün işini yarına bırakma.", "Türk atasözü",
   "Ertelenen iş ortadan kalkmaz, yarının işine eklenir. Atasözü, vakti gelen işi vaktinde yapmayı öğütler.",
   "İki dakikadan kısa sürecek bir işi şimdi bitir."),
  tavsiye=tavsiye("Yarının üç işini akşamdan yaz", "Bu akşam yatmadan önce yarının en önemli üç işini kâğıda yaz.",
   ["Yatağının ya da masanın yanına küçük bir defter koy.", "Yarın sabit olan saatlerini düşün: iş, okul, randevu.", "Yazmak için sabit bir an seç, örneğin dişlerini fırçaladıktan sonra."],
   ["Aklındaki bütün işleri hızlıca yaz.", "Yalnızca birini yapabilsen hangisini seçerdin? Onu bir numara yap.", "İki iş daha seç, geri kalanını başka bir güne bırak.", "Birinci işin yanına başlayacağın saati yaz."],
   "Sabah neyle başlayacağını düşünmek zorunda kalmazsın. Üç işle sınırlamak da listeyi bitirilebilir tutar.",
   "Üçü biterse yenisini ekleyebilirsin, ama listeye baştan dördüncüyü yazma.")),

 dict(tema="İyilik",
  words=[
   w("Kindness", "kayndnıs", "isim", "Nezaket, iyilik", ("Kindness costs nothing.", "Nezaket bedavadır."), ("I will never forget your kindness.", "İyiliğini asla unutmayacağım.")),
   w("Smile", "smayl", "fiil / isim", "Gülümsemek, gülümseme", ("She smiled at me.", "Bana gülümsedi."), ("A smile can change someone's day.", "Bir gülümseme birinin gününü değiştirebilir.")),
   w("Help", "help", "fiil / isim", "Yardım etmek, yardım", ("Can you help me, please?", "Bana yardım eder misin lütfen?"), ("Thank you for your help.", "Yardımın için teşekkürler.")),
   w("Neighbor", "neybır", "isim", "Komşu", ("Our neighbor brought us soup.", "Komşumuz bize çorba getirdi."), ("I know all my neighbors.", "Bütün komşularımı tanırım.")),
   w("Grateful", "greytfıl", "sıfat", "Minnettar", ("I am grateful for my family.", "Ailem için şükrediyorum."), ("We are grateful to our teachers.", "Öğretmenlerimize minnettarız."))],
  ayet=ayet(55, "Rahmân", [60], "İyiliğin karşılığı",
   ["Ayet cevabı içinde olan bir sorudur. İbn Kesîr bunu, dünyada güzel iş yapanın ahirette göreceği karşılığın da güzellik olduğu şeklinde açıklar.",
    "Sa'dî iyiliği iki yönüyle anlatır: Allah'a kulluğu güzel yapmak ve O'nun kullarına faydalı olmak.",
    "Rahmân suresinde bu ayet cennet nimetlerinin anlatıldığı bölümde geçer. İbn Kesîr bu nimetlerin hiçbir amelin tam karşılığı olmadığını, Allah'ın lütfu olduğunu hatırlatır."],
   "Sana iyilik yapan ve henüz teşekkür etmediğin biri var mı?"),
  hadis=hadis("muslim", 6690, "لاَ تَحْقِرَنَّ", "طَلْقٍ",
   "Hiçbir iyiliği küçük görme, kardeşini güler yüzle karşılaman bile olsa.", "Müslim, Birr, 2626",
   ["Peygamber Efendimiz (s.a.v.) bu sözü Ebû Zer'e söylemiştir. İyiliğin ölçüsü büyüklüğü ya da masrafı değildir.",
    "Güler yüz herkesin verebileceği bir şeydir. Hadis, imkânı az olanın da iyilik yapabileceğini gösterir."],
   "Bugün karşılaştığın ilk kişiye önce sen selam ver ve gülümse."),
  soz=soz("İyilik eden iyilik bulur.", "Türk atasözü",
   "İyilik çoğu zaman beklenmedik bir yerden geri döner. Atasözü hesap yapmayı değil, iyiliğin boşa gitmeyeceğine güvenmeyi anlatır.",
   "Bugün karşılığını beklemeden, kimseye anlatmadan küçük bir iyilik yap."),
  tavsiye=tavsiye("Birine teşekkür mesajı yaz", "Hayatında izi olan birine bugün üç cümlelik bir teşekkür yaz.",
   ["Kime yazacağına karar ver: bir öğretmen, akraba ya da eski bir arkadaş.", "Onun yaptığı belirli bir şeyi hatırla.", "Mesajla mı, arayarak mı, yüz yüze mi söyleyeceğini seç."],
   ["Birinci cümlede ne yaptığını söyle.", "İkinci cümlede bunun sende neyi değiştirdiğini anlat.", "Üçüncü cümlede teşekkür et.", "Çok düzeltmeden gönder."],
   "Genel bir “sağ ol” yerine belirli bir anıyı söylemek, karşıdaki kişiye emeğinin fark edildiğini gösterir.",
   "Cevap gelmezse üzülme, amacın teşekkür etmekti.")),

 dict(tema="Huzur",
  words=[
   w("Peace", "piis", "isim", "Huzur, barış", ("I find peace in nature.", "Doğada huzur bulurum."), ("They live in peace.", "Barış içinde yaşıyorlar.")),
   w("Heart", "hart", "isim", "Kalp", ("He has a kind heart.", "İyi bir kalbi var."), ("I learned the poem by heart.", "Şiiri ezberledim.")),
   w("Calm", "kaam", "sıfat", "Sakin", ("Stay calm and breathe.", "Sakin ol ve nefes al."), ("The sea is calm this morning.", "Deniz bu sabah sakin.")),
   w("Remember", "rimembır", "fiil", "Hatırlamak", ("I remember my first teacher.", "İlk öğretmenimi hatırlıyorum."), ("Remember to call your mother.", "Anneni aramayı unutma.")),
   w("Silence", "saylıns", "isim", "Sessizlik", ("We sat in silence.", "Sessizce oturduk."), ("I enjoy the silence of the morning.", "Sabahın sessizliğini severim."))],
  ayet=ayet(13, "Ra'd", [28], "Kalplerin yatışması",
   ["İbn Kesîr ayeti, müminlerin kalplerinin Allah'ı anmakla hoşnut olup sükûnet bulduğu şeklinde açıklar.",
    "Sa'dî buradaki “zikir” için iki anlam aktarır: Birincisi kulun tesbih, tehlil ve tekbirle Rabbini anmasıdır. İkincisi Allah'ın indirdiği kitap, yani Kur'an'dır.",
    "İkinci anlama göre kalp, Kur'an'ın anlamlarını tanıdıkça yatışır, çünkü kalpler ancak kesin bilgiyle huzur bulur."],
   "Bugün beş dakikanı sessizce zikre ya da Kur'an'dan birkaç ayeti anlamıyla okumaya ayır."),
  hadis=hadis("bukhari", 13, "لا يُؤْمِنُ أَحَدُكُمْ", "لِنَفْسِهِ",
   "Hiçbiriniz, kendisi için sevdiğini kardeşi için de sevmedikçe iman etmiş olmaz.", "Buhârî, Îmân, 13",
   ["Hadisi Enes b. Mâlik nakleder. Buradaki ifade, âlimlerin çoğunca “kâmil mânada iman etmiş olmaz” şeklinde anlaşılmıştır.",
    "Hadis ölçüyü kişinin kendisinden alır: Kendine yapılmasını istediğin iyiliği başkası için de istemek."],
   "Bugün bir karar verirken karşındakinin yerinde olsan ne isteyeceğini düşün."),
  soz=soz("Hoşça bak zâtına kim zübde-i âlemsin sen, merdüm-i dîde-i ekvân olan âdemsin sen.", "Şeyh Gâlib",
   "Bugünkü dille: “Kendine iyi gözle bak, çünkü sen âlemin özüsün; varlıkların göz bebeği olan insansın sen.” Şair insana kendi değerini hatırlatır.",
   "Bugün kendinle konuşurken, sevdiğin birine kullanacağın dili kullan."),
  tavsiye=tavsiye("Yarım saat telefonsuz kal", "Bugün 30 dakikayı telefonsuz geçir: yürü, sohbet et ya da sessizce otur.",
   ["Uygun bir saat seç ve seni arayabilecek yakınlarına haber ver.", "Bu sürede ne yapacağını önceden belirle.", "Telefonu başka bir odaya bırak, ulaşılman gerekiyorsa sesini açık tut."],
   ["Saati başka bir saatten takip et.", "Seçtiğin şeyi yap, elin telefona giderse fark et ve devam et.", "Süre bitince nasıl hissettiğini bir kelimeyle söyle.", "Hoşuna gittiyse yarın için aynı saati ayır."],
   "Telefon görünürde olmadığında bakma isteği azalır ve yaptığın şeye dikkatini vermek kolaylaşır.",
   "Ailece yapmak daha kolaydır: bütün telefonları aynı kutuya koyun.")),
]

exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "days_08_30.py"), encoding="utf-8").read())
days += more
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "days_31_90.py"), encoding="utf-8").read())
assert len(AY) == len(HD) == len(SZ) == len(TV) == 60, (len(AY), len(HD), len(SZ), len(TV))
assert len(days) == 90 and all(len(d["words"]) == 5 for d in days)
allw = [x["en"].lower() for d in days for x in d["words"]]
assert len(set(allw)) == 450, [x for x in set(allw) if allw.count(x) > 1]
for key in ("ayet", "hadis"):
    refs = [d[key]["ref"] for d in days]
    assert len(set(refs)) == 90, [r for r in refs if refs.count(r) > 1]
assert len({d["soz"]["text"] for d in days}) == len({d["tavsiye"]["title"] for d in days}) == 90
rare = [l.split("|") for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "rare_words.txt"), encoding="utf-8").read().strip().split("\n")]
rare += extra("rare_31_90.txt")
assert len({r[0] for r in rare}) == 450 and all(len(r) == 3 for r in rare)
for i, d in enumerate(days):
    d["rare"] = [dict(en=a, tr=b, s=[dict(en=c, tr="")]) for a, b, c in rare[i * 5:i * 5 + 5]]
json.dump(dict(days=days), open(OUT, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
for d in days:
    print(d["tema"], "|", d["ayet"]["ref"], "|", d["ayet"]["text"][-70:], "|", d["hadis"]["arabic"])
