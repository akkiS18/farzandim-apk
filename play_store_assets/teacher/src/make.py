"""Play uchun rasmlar. raw/ dagi skrinshotlar tartib bilan (01_, 02_, ...) bezaladi.
Ishga tushirish: python make.py [raw_papka] [chiqish_papka]"""
import subprocess, sys, tempfile, html
from pathlib import Path
from PIL import Image
SRC = Path(__file__).resolve().parent; OUT = SRC.parent
RAW = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else OUT / "raw"
DST = Path(sys.argv[2]).resolve() if len(sys.argv) > 2 else OUT
EDGE = next(p for p in (r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe", r"C:\Program Files\Google\Chrome\Application\chrome.exe") if Path(p).exists())
CAP = [("Bugungi darslar bir joyda", "Qaysi sinf, qaysi fan, qaysi soat"),
       ("Elektron jurnal", "Baho, davomat va xulq bitta jurnalda"),
       ("Dars jadvali", "Sinflar va hafta kunlari bo‘yicha"),
       ("Dars mavzulari va ish reja", "Mavzular jurnalda ham ko‘rinadi"),
       ("Ota-onalar bilan aloqa", "Baho bo‘yicha izohlarga javob bering"),
       ("Sinf rahbari uchun", "Ota-onalar uchun e’lon va so‘rovnomalar")]
def shot(page, out, w, h):
    with tempfile.TemporaryDirectory() as t:
        png = Path(t) / "o.png"
        subprocess.run([EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--no-first-run", f"--user-data-dir={t}/p", "--force-device-scale-factor=1",
                        f"--window-size={w},{h+200}", f"--screenshot={png}", page.as_uri()], check=True, timeout=60, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        Image.open(png).convert("RGB").crop((0, 0, w, h)).save(out, optimize=True)
    print(out.name, Image.open(out).size, out.stat().st_size // 1024, "KB")
def main():
    DST.mkdir(exist_ok=True)
    shot(SRC / "feature.html", DST / "feature_graphic_1024x500.png", 1024, 500)
    raws = sorted(p for p in RAW.glob("*") if p.suffix.lower() in (".png", ".jpg", ".jpeg"))[:6]
    for i, r in enumerate(raws):
        t, s = CAP[i]
        with tempfile.TemporaryDirectory() as d:
            f = Path(d) / "s.html"
            f.write_text(f"""<!doctype html><meta charset=utf-8><style>*{{box-sizing:border-box;margin:0}}
body{{width:1080px;height:1920px;overflow:hidden;background:{'#1E2B42' if i%2==0 else '#A51C30'};text-align:center;color:#fff}}
h1{{font:700 66px/1.12 Georgia,serif;padding:84px 60px 0}}p{{font:34px/1.3 'Segoe UI',sans-serif;padding:18px 60px 0;opacity:.9}}
.f{{position:absolute;top:340px;left:170px;width:740px;height:1640px;background:#0F172A;border-radius:52px;padding:14px;box-shadow:0 30px 70px #0008}}
.f div{{width:100%;height:100%;border-radius:40px;overflow:hidden;background:#F8FAFC}}img{{width:100%;display:block}}</style>
<h1>{html.escape(t)}</h1><p>{html.escape(s)}</p><div class=f><div><img src="{r.as_uri()}"></div></div>""", encoding="utf8")
            shot(f, DST / f"screenshot_{i+1}.png", 1080, 1920)
    if not raws: print("raw/ bo'sh: skrinshot yasalmadi")
main()
