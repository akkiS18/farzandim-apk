"""Maket (03-1, 04-2, 05-1, 06-2, 10-1, 11-1) asosida ilova ekranlari -> raw/01..06.png.
Yozuv va tartib Compose kodiga moslangan. Ma'lumotlar namunaviy. Ishga tushirish: python screens.py"""
import subprocess, tempfile
from pathlib import Path
from PIL import Image
SRC = Path(__file__).resolve().parent; RAW = SRC.parent / "raw"
EDGE = next(p for p in (r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe", r"C:\Program Files\Google\Chrome\Application\chrome.exe") if Path(p).exists())
def ic(d, c="", st=""): return f'<svg class="i {c}" style="{st}" viewBox="0 0 24 24"><path d="{d}"/></svg>'
CAL="M3 6h18v15H3zM3 10h18M8 3v4M16 3v4"; BOOK="M4 19.5A2.5 2.5 0 0 1 6.5 17H20V3H6.5A2.5 2.5 0 0 0 4 5.5zM4 19.5A2.5 2.5 0 0 0 6.5 22H20v-5"
HOME="M3 10l9-7 9 7v10a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z"; CHK="M20 6L9 17l-5-5"; DN="M7 10l5 5 5-5"; RT="M9 6l6 6-6 6"; LT="M15 6l-6 6 6 6"
PLUS="M12 5v14M5 12h14"; PEN="M17 3a2.8 2.8 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5z"; CLK="M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20zM12 6v6l4 2"
BACK="M19 12H5M12 19l-7-7 7-7"; MSG="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"; TUNE="M4 7h10M18 7h2M4 17h4M12 17h8M16 4v6M10 14v6"
PASTE="M9 2h6v4H9zM16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"; MERGE="M12 21v-9M12 12l-6-6M12 12l6-6M9 3h6"
EYE="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7-10-7-10-7zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"; FOOD="M7 2v8a2 2 0 0 0 2 2v10M5 2v6M9 2v6M17 2c-2 1-3 4-3 7v4h3v9"
BELL="M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0"; LOCK="M5 11h14v10H5zM8 11V7a4 4 0 0 1 8 0v4"
BAR='<div class="sbar"><span>09:41</span><svg width="38" height="12" viewBox="0 0 38 12"><path d="M0 11L12 11 12 0z" fill="#334155"/><rect x="18" y="1" width="18" height="10" rx="2" fill="#334155"/></svg></div>'
def top(t): return BAR+f'''<div class="appbar"><span class="ib">{ic("M4 6h16M4 12h16M4 18h16")}</span><div class="ab-t"><b>{t}</b><small>12-umumta'lim maktabi</small></div>
<span class="sync">{ic(CHK,"xs")}Sinxron</span><span class="ib" style="width:44px;height:44px">{ic(BELL)}<span class="nb">7</span></span><span class="av" style="margin-right:8px">DK</span></div>'''
def sub(t,s,a=""): return BAR+f'<div class="appbar"><span class="ib">{ic(BACK)}</span><div class="ab-t"><b>{t}</b><small>{s}</small></div>{a}</div>'
def nav(n): return '<nav class="bnav">'+"".join(f'<a class="bn {"on" if i==n else ""}">{ic(d)}{l}</a>' for i,(l,d) in enumerate((("Bosh sahifa",HOME),("Jurnal",BOOK),("Jadval",CAL))))+'</nav>'
def tag(t,c,pre=""): return f'<span class="tag {c}">{pre}{t}</span>'
FONT = "@import url('https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700;800&family=Roboto+Mono:wght@400;500;700&family=Noto+Serif:wght@400;700&display=swap');"
CSS='''body{margin:0;overflow:hidden}.ph{font-family:Roboto!important}.mono,.lbl,.M{font-family:'Roboto Mono'!important}.serif,.ab-t b,.ttl,.h3{font-family:'Noto Serif'!important;font-weight:700!important}
svg{display:block}.sbar{height:28px;background:#fff;display:flex;justify-content:space-between;align-items:center;padding:0 24px;font-size:12px;font-weight:500;color:#334155;flex:none}
.box{background:#fff;border:1px solid #E5E5E5;border-radius:16px;overflow:hidden;flex:none}.lbl{letter-spacing:.06em}.bx{background:#fff;border-bottom:1px solid #E5E5E5;flex:none}.ct{overflow:hidden}.ct>*{flex:none}
.pill{height:36px;border-radius:99px;border:1px solid #E5E5E5;background:#fff;display:flex;align-items:center;gap:4px;padding:0 12px;font-size:12px;font-weight:600;color:#334155;white-space:nowrap;flex:none}
.fc2{height:34px;border:1px solid #E5E5E5;background:#fff;display:flex;align-items:center;padding:0 12px;font-size:12px;font-weight:600;color:#334155;white-space:nowrap;flex:none}.fc2.on{background:#1E2B42;color:#fff;border-color:#1E2B42}
.inp2{height:52px;background:#fff;border:1px solid #79747E;display:flex;align-items:center;padding:0 14px;font-size:15px}.rnd{border-radius:8px;border:1px solid;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:13px;height:32px}'''
ck=ic(CHK,"xs"); dot='<span class="dot"></span>'
# 1. Bosh sahifa
def les(n,c,s,t,g): return f'''<div class="box" style="padding:14px;display:flex;flex-direction:column;gap:10px"><div class="row sb"><span class="row M" style="gap:6px;font-size:11px;font-weight:700;color:#334155">{ic(CLK,"xs muted")}{n}-SOAT DARSI</span>{tag(c+" sinfi","t-s")}</div>
<div class="row sb"><div><h3 class="h3">{s}</h3><div class="mono sm muted">{t}</div></div>{ic(RT,"s muted")}</div><div class="hr"></div><div class="row sb">{g}<span class="xs b" style="color:#1E2B42;letter-spacing:.05em">JURNAL →</span></div></div>'''
def cl(n,m,s): return f'<div class="box" style="padding:14px;width:156px;display:flex;flex-direction:column;gap:6px"><div class="row sb M" style="font-size:9px;font-weight:700;color:#64748B;height:22px;gap:2px;white-space:nowrap">MAKTAB SINFI{tag("Rahbar","t-o") if m else ""}</div><div class="serif crim" style="font-size:19px">{n} sinfi</div><div class="sm">{s}</div></div>'
P1=top("Bosh sahifa")+f'''<div class="ct" style="gap:14px"><div class="box" style="padding:16px;display:flex;flex-direction:column;gap:12px"><div class="lbl" style="font-size:10px">O'QITUVCHI BOSHQARUV PANELI</div><div class="ttl">Xush kelibsiz, Dilnoza!</div>
<div class="row g8"><div class="row f1" style="height:42px;border:1px solid #D4D4D4;border-radius:12px;background:#F8FAFC;padding:0 10px;gap:6px;font-size:12px;font-weight:700">{ic(CAL,"s")}Sana: 26-Noyabr</div><div class="btn sm b-ox f1" style="height:42px;padding:0">{ic(BOOK,"s")}JURNALGA O'TISH</div></div></div>
<div class="col g8"><div class="row sb"><span class="lbl" style="color:#1E2B42">BUGUNGI DARSLAR (3 TA)</span><span class="xs b crim">HAFTALIK REJA →</span></div><div class="row g8">{tag("2 ta kutilmoqda","t-c")}{tag("1 ta bajarildi","t-g")}</div></div>
{les(1,"8-B","Geometriya","08:30 – 09:15",tag("Bajarildi (26/26)","t-g",ck))}{les(3,"7-A","Algebra","10:10 – 10:55",tag("Kiritilmagan (0/28)","t-r",dot))}{les(4,"9-A","Algebra","11:05 – 11:50",tag("Qisman (12/30)","t-a"))}
<div class="lbl" style="color:#1E2B42">BOSHQARAYOTGAN SINFLARIM (3 TA)</div><div class="row g10">{cl("7-A",1,"Algebra")}{cl("8-B",0,"Geometriya")}{cl("9-A",0,"Algebra")}</div></div>'''+nav(0)
# 2. Jurnal
A={"+":"#ECFDF5;color:#047857;border-color:#A7F3D0","−":"#FEF2F2;color:#B91C1C;border-color:#FECACA","k":"#FFFBEB;color:#B45309;border-color:#FDE68A"}
SM="width:9px;height:9px;stroke-width:3"
def st(i,n,d,a,b,g,lk=0,sn=0):
    gg=f'<span class="gb gb{g or 0}" style="width:36px;height:36px;border-style:solid">{g or "—"}'
    if lk: gg+=f'<span class="lk">{ic(LOCK,"",SM)}</span>'
    if sn: gg+=f'<span class="sn">{ic(CHK,"",SM)}</span>'
    gg+='</span>'
    bc="#64748B" if b=="—" else "#0F172A"; mc="#1E2B42" if g or a!="+" else "#D4D4D4"
    return f'''<div class="row" style="gap:0;padding:8px;background:#fff;border-bottom:1px solid #F1F1F1"><span class="M sm b muted" style="width:26px;text-align:center">{i}</span><div class="f1" style="padding:0 4px"><div class="trunc b" style="font-size:13px">{n}</div><div class="muted" style="font-size:10px">{d}</div></div>
<div style="width:48px;display:flex;justify-content:center"><span class="rnd" style="width:40px;background:{A[a]}">{a}</span></div><div style="width:44px;display:flex;justify-content:center"><span class="rnd" style="width:36px;border-color:#E5E5E5;background:#fff;color:{bc}">{b}</span></div><div style="width:48px;display:flex;justify-content:center">{gg}</div><div style="width:34px;display:flex;justify-content:center">{ic(MSG,"s","color:"+mc)}</div></div>'''
def dd(t,f,s=12): return f'<div class="row sb" style="flex:{f};min-width:0;height:40px;border:1px solid #D4D4D4;border-radius:12px;background:#F8FAFC;padding:0 10px;font-size:{s}px;font-weight:700">{t}{ic(DN,"s muted")}</div>'
ROWS=[("Abdullayev Kamron","2 kun oldin","+",2,5),("Bakirova Sevara","5 kun oldin","+",2,4,0,1),("G'aniyev Jasur","9 kun oldin","−","—",""),("Ismoilova Madina","3 kun oldin","+",2,5,1),("Karimov Bekzod","1 kun oldin","+",1,3),("Mirzayeva Nilufar","17 kun oldin","k","—",""),("Nazarov Otabek","baho yo'q","+","—",""),("Olimova Shahzoda","6 kun oldin","+",2,4),("Qodirov Sardor","4 kun oldin","+","—",""),("Rahimova Laylo","8 kun oldin","+","—","")]
P2=top("Sinf jurnali")+f'''<div class="bx col g8" style="padding:8px 12px"><div class="row g8">{dd("7-A",.9,13)}{dd("3-soat: Algebra",1.4)}</div>
<div style="height:42px;border:1px solid #D4D4D4;border-radius:12px;background:#F8FAFC;padding:3px;display:flex;gap:3px;font-size:12px;font-weight:600;color:#64748B;text-align:center;line-height:34px"><span class="f1 b" style="background:#1E2B42;color:#fff;border-radius:9px">Kundalik</span><span class="f1">Choraklik</span><span class="f1">Imtihon</span></div>
<div class="row sb" style="height:38px;background:#F1F5F9;border:1px solid #E5E5E5;border-radius:12px;padding:0 10px;color:#1E2B42"><span class="row g6">{ic(TUNE,"s")}<span class="xs muted">Baho tizimi:</span><b class="sm">5 ballik sistema</b></span><span class="row g4"><span class="tag t-s" style="background:#fff">1–5</span>{ic(DN,"s")}</span></div>
<div class="row" style="gap:0;height:42px;background:#FFFBEB;border:1px solid #FCD34D;border-radius:12px;color:#78350F;padding:0 10px">{ic(LT)}<span class="f1 row g8" style="justify-content:center"><span class="b" style="background:#D97706;color:#fff;font-size:9px;padding:2px 6px">PAYSHANBA</span><b class="sm">26-Noy · Kundalik</b></span>{ic(RT)}</div></div>
<div class="bx row g8" style="padding:8px 12px"><div class="f1"><div class="sm sb6">Mavzu: Kvadrat tenglamalar. Viyet teoremasi</div><div class="xs" style="color:#334155">Uyga vazifa: 45-bet, 20-22 mashqlar</div></div>{ic(PEN,"s crim")}</div>
<div class="row M" style="gap:0;padding:8px;background:#F8FAFC;border-bottom:1px solid #E5E5E5;font-size:10px;font-weight:700;color:#64748B;text-align:center;flex:none"><span style="width:26px">№</span><span class="f1" style="text-align:left;padding:0 4px">O'QUVCHI ISMI</span><span style="width:48px">DAV</span><span style="width:44px">XULQ</span><span style="width:48px">BAHO</span><span style="width:34px">IZOH</span></div>
<div style="flex:1;min-height:0;overflow:hidden;background:#fff">{"".join(st(i+1,*r) for i,r in enumerate(ROWS))}</div>
<div class="row sb" style="padding:10px 12px;background:#fff;border-top:1px solid #E5E5E5;flex:none;position:relative"><div class="f1"><div class="sm b">O'quvchilar: 28 ta · Kiritildi: 5</div><div class="xs muted trunc">Saqlash tasdiqlanmagan baholarni yuboradi</div></div><div class="btn sm b-cr">{ic(CHK,"s")}SAQLASH</div></div>'''+nav(1)
# 3. Jadval
def sl(n,t,s,w,x=0):
    bg="background:#FFFBEB;border-color:#FDE68A" if x else ""
    ex='<div class="xs" style="color:#78350F">Almashtirildi</div>' if x else ""
    return f'''<div class="box row" style="padding:14px;{bg}"><div style="width:44px;text-align:center"><div style="width:34px;height:34px;margin:0 auto 2px;border-radius:8px;background:#D97706;color:#fff;font:700 15px/34px Roboto">{n}</div><span class="M muted" style="font-size:9px">{t}</span></div>
<div class="f1"><div class="serif" style="font-size:16px">{s}</div><div class="sm muted">{w}</div>{ex}</div>{tag("O'zgarish","t-a") if x else ic(RT,"s muted")}</div>'''
def day(d):
    c="#D97706;background:#D97706;color:#fff" if d=="Pa" else "#E5E5E5"
    return f'<span class="f1 b" style="height:42px;line-height:40px;text-align:center;font-size:12px;border-radius:12px;border:1px solid {c}">{d}</span>'
P3=top("Dars jadvali")+f'''<div class="bx" style="padding:12px"><div style="display:flex;gap:8px;overflow:hidden;margin-right:-12px"><span class="pill">Mening jadvalim</span><span class="pill" style="background:#1E2B42;color:#fff;border-color:#1E2B42">7-A{ic(DN,"s")}</span><span class="pill M" style="font-size:11px;font-weight:400;padding:0 10px">2026-11-03..2026-12-28{ic(DN,"s muted")}</span></div>
<div style="display:flex;gap:6px;margin-top:10px">{"".join(day(d) for d in "Du Se Ch Pa Ju Sh".split())}</div></div>
<div class="ct" style="gap:10px"><div class="M b xs" style="color:#D97706">PAYSHANBA · 6 TA DARS</div>{sl(1,"08:30","Ona tili","Rahimova G. · 204-xona")}{sl(2,"09:20","Ingliz tili","Tursunov A. · 311-xona")}{sl(3,"10:10","Algebra","Karimova D. · 207-xona")}{sl(4,"11:05","Fizika","Yusupov B.",1)}{sl(5,"11:55","Geometriya","Karimova D. · 207-xona")}{sl(6,"12:45","Jismoniy tarbiya","Qodirov S.")}</div>
<div style="padding:12px;background:#fff;border-top:1px solid #E5E5E5;flex:none;position:relative"><div class="btn b-ol w">{ic(PLUS,"s")}KUNLIK O'ZGARISH QO'SHISH</div></div>'''+nav(2)
# 4. Mavzular
def lp(n,d,l,t,h,sel=0):
    c,bg,bd=("crim","#FDF2F4","#F5C2CB") if sel else ("muted","#fff","#F1F1F1")
    hw=f'<div class="xs trunc" style="color:#1D4ED8">{h}</div>' if h else ""
    return f'''<div class="row" style="gap:10px;padding:10px 12px;background:{bg};border:1px solid {bd}"><span class="M sm b {c}" style="width:24px">{n}</span><div style="width:72px"><div class="sm b">{d}</div><div class="M muted" style="font-size:10px">{l}-s</div></div><div class="f1"><div style="font-size:13px;line-height:1.3;{"font-weight:600" if t else "color:#64748B"}">{t or "Mavzu kiritilmagan"}</div>{hw}</div><span style="width:60px;display:flex;justify-content:space-around">{ic(PLUS,"s")}{ic(MERGE,"s muted")}</span></div>'''
LP=[("03.11.2026","S · 2","Arifmetik kvadrat ildiz","18-bet, 4-mashq"),("05.11.2026","P · 3","Kvadrat ildizning xossalari","22-bet, 1-3 mashqlar"),("10.11.2026","S · 2","Ildizli ifodalarni soddalashtirish","28-bet, 6-mashq"),("12.11.2026","P · 3","Kvadrat tenglama tushunchasi","34-bet, 3-5 mashqlar"),("17.11.2026","S · 2","To'la bo'lmagan kvadrat tenglamalar","37-bet, 8-mashq"),("19.11.2026","P · 3","Diskriminant / Ildizlar formulasi","40-bet, 12-mashq"),("24.11.2026","S · 2","Masalalar yechish","43-bet, 15-18 mashqlar"),("26.11.2026","P · 3","Kvadrat tenglamalar. Viyet teoremasi","45-bet, 20-22 mashqlar"),("01.12.2026","S · 2","Ratsional tenglamalar","48-bet, 2-mashq"),("03.12.2026","P · 3","",""),("08.12.2026","S · 2","",""),("10.12.2026","P · 3","","")]
P4=sub("Algebra · 7-A","2-chorak · 16 dars · 9 ta mavzu",f'<span class="ib" style="color:#A51C30">{ic(PASTE)}</span>')+f'''<div style="padding:12px;background:#F1F5F9;border-bottom:1px solid #E5E5E5;flex:none" class="col g6"><div class="M b" style="font-size:10px;color:#1E2B42">TEZKOR TAHRIRLASH · 8-DARS (26.11.2026 · P · 3-soat)</div><div class="inp2">Kvadrat tenglamalar. Viyet teoremasi</div><div class="inp2">45-bet, 20-22 mashqlar</div></div>
<div class="ct np">{"".join(lp(i+1,*r,sel=int(i==7)) for i,r in enumerate(LP))}</div>
<div class="row sb" style="padding:10px 14px;background:#fff;border-top:1px solid #E5E5E5;flex:none;position:relative"><div><div class="sm b" style="color:#B45309">Saqlanmagan o'zgarishlar bor</div><div class="xs muted">Bitta tranzaksiyada saqlanadi</div></div><div class="btn sm b-cr">SAQLASH</div></div>'''
# 5. Izohlar
def fb(g,a,d,s,m,u=0):
    bar='<span style="width:4px;background:#A51C30"></span>' if u else ""
    dt='<span class="dot crim" style="width:8px;height:8px"></span>' if u else ""
    badge=f'<span class="gb gb{g}">{g}</span>' if g else f'<span class="av lt" style="width:38px;height:38px">{ic(FOOD,"s")}</span>'
    bg="background:#FEF9FA;border-color:#DFA9B1" if u else ""
    return f'''<div class="box" style="display:flex;{bg}">{bar}<div class="row f1" style="padding:12px 14px">{badge}<div class="f1 col" style="gap:2px"><div class="row sb"><b>{a}</b><span class="row g6 M muted" style="font-size:10px">{dt}{d}</span></div><div class="xs sb6 crim">{s}</div><div style="font-size:13px;color:#334155;font-weight:{600 if u else 400}">{m}</div></div></div></div>'''
P5=sub("Izoh va fikrlar","2 ta o'qilmagan")+f'''<div class="bx row g8" style="padding:8px 12px"><span class="fc2 on">Hammasi</span><span class="fc2">Baholar</span><span class="fc2">Taomnoma</span></div><div class="ct" style="padding:12px;gap:8px">
{fb(3,"Karimova Malika","2026-11-26","Karimov Bekzod · Algebra","Assalomu alaykum, ustoz. Bekzod mavzuni uyda yaxshi tushuntirib berdi.",1)}{fb(4,"Nazarova Gulchehra","2026-11-25","Nazarov Otabek · Geometriya","Qayta topshirish imkoniyati bormi?",1)}{fb(0,"Abdullayeva Dildora","2026-11-25","Taomnoma · 2026-11-25","Bugungi tushlik uchun rahmat, bolalarga yoqibdi.")}{fb(5,"Bakirova Nodira","2026-11-22","Bakirova Sevara · Algebra","Siz: Rahmat, Sevara juda faol qatnashdi.")}{fb(4,"Ismoilov Sherzod","2026-11-20","Ismoilova Madina · Geometriya","Siz: Albatta, keyingi darsda tushuntirib beraman.")}{fb(5,"Olimova Zilola","2026-11-19","Olimova Shahzoda · Algebra","Uyga vazifani birga tekshirdik, rahmat.")}{fb(4,"Abdullayev Anvar","2026-11-18","Abdullayev Kamron · Geometriya","Siz: Kamron bugun doskada yaxshi javob berdi.")}{fb(5,"Rahimova Nargiza","2026-11-17","Rahimova Laylo · Algebra","Siz: Laylo bu hafta juda yaxshi tayyorlandi.")}</div>'''
# 6. E'lonlar
def an(tags,v,d,t,p,b): return f'<div class="box col g8" style="padding:14px"><div class="row sb"><span class="row g6">{tags}</span><span class="row g8 M muted" style="font-size:10px"><span class="row g4">{ic(EYE,"xs")}{v}</span>{d}</span></div><div class="serif" style="font-size:17px">{t}</div><div style="font-size:13px;color:#334155">{p}</div>{b}</div>'
def pb(t,v): return f'<div><div class="row sb sm"><span style="font-weight:500">{t}</span><b class="M">{v}%</b></div><div style="height:5px;background:#E5E5E5;margin-top:2px"><div style="height:5px;width:{v}%;background:#1E2B42"></div></div></div>'
def by(n): return f'<div class="row sb"><span class="xs muted">{n}</span><span class="row g4">{tag("Web","t-s")}{tag("TG","t-g")}</span></div>'
EL=tag("E'lon","t-s"); RO='<span class="tag" style="background:#F8FAFC;color:#64748B;border-color:#E5E5E5">Faqat kuzatuv</span>'
P6=sub("E'lonlar","E'lonlar va so'rovnomalar")+'<div class="bx" style="padding:8px 12px;display:flex;gap:8px;overflow:hidden"><span class="fc2 on">Barchasi</span><span class="fc2">Mening e\'lonlarim</span><span class="fc2">So\'rovnomalar</span><span class="fc2">Qoralamalar (0)</span></div><div class="ct" style="padding:12px 16px;gap:12px">'
P6+=an(tag("So'rovnoma","t-b"),36,"2026-11-26","Ekskursiya kunini tanlaymiz","Sinf ekskursiyasi uchun qulay kunni belgilang.",pb("Shanba, 5-dekabr",61)+pb("Yakshanba, 6-dekabr",38)+'<div class="row sb"><span class="xs muted">21 ta ovoz</span><span class="xs b crim">NATIJALAR →</span></div>')
P6+=an(EL,34,"2026-11-25","Ota-onalar majlisi","Hurmatli ota-onalar! 28-noyabr kuni soat 17:00 da 207-xonada sinf majlisi bo'lib o'tadi.",by("Dilnoza Karimova"))
P6+=an(EL+RO,212,"2026-11-23","Qishki ta'til jadvali","Qishki ta'til 29-dekabrdan 7-yanvargacha.",by("Maktab ma’muriyati"))
P6+=an(EL,31,"2026-11-20","Kitobxonlik haftaligi","Har bir o'quvchi dushanba kuni o'qigan kitobi haqida qisqa taqdimot tayyorlab keladi.",by("Dilnoza Karimova"))
P6+=f'</div><div class="fab ext" style="bottom:16px;font-size:12px;border-radius:16px">{ic(PLUS)}YANGI E\u2019LON</div>'

RAW.mkdir(exist_ok=True)
for n,p in (("01_home",P1),("02_jurnal",P2),("03_jadval",P3),("04_mavzular",P4),("05_izohlar",P5),("06_elonlar",P6)):
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as t:
        f=Path(t)/"s.html"; o=Path(t)/"o.png"
        f.write_text(f'<!doctype html><meta charset=utf-8><style>{FONT}</style><link rel=stylesheet href="{(SRC/"maket.css").as_uri()}"><style>{CSS}</style><div class=ph>{p}</div>',encoding="utf8")
        subprocess.run([EDGE,"--headless=new","--disable-gpu","--hide-scrollbars","--no-first-run",f"--user-data-dir={t}/p","--force-device-scale-factor=3","--window-size=600,1100","--virtual-time-budget=8000",f"--screenshot={o}",f.as_uri()],check=True,timeout=90,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        Image.open(o).convert("RGB").crop((0,0,1236,2745)).save(RAW/f"{n}.png"); print(n)
