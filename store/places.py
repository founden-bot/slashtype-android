"""Where the app stands in Google Play's own search, and what people type there.
python3 store/places.py US:en-US:"text expander" SA:ar:"نسخ ولصق"      our place (- when not among those shown)
python3 store/places.py suggest US:en-US:"copy pa" TR:tr:kopyala        what Play suggests after these letters
A title that holds the exact words brought a one-day-old app to 1st to 9th place at once (26 Dec 2026); other words brought none."""
import concurrent.futures as cf, json, re, sys, urllib.parse, urllib.request
APP, UA = "co.slashtype.android", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0 Safari/537.36"
def ask(url, lang, data=None):
    h = {"User-Agent": UA, "Accept-Language": lang, **({"Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"} if data else {})}
    return urllib.request.urlopen(urllib.request.Request(url, data=data, headers=h), timeout=25).read().decode()
def place(a):
    c, l, w = a.split(":", 2)
    ids = list(dict.fromkeys(re.findall(r"/store/apps/details\?id=([\w.]+)", ask(f"https://play.google.com/store/search?q={urllib.parse.quote(w)}&c=apps&hl={l}&gl={c}", l))))
    return f"{c} {w} | place {ids.index(APP) + 1 if APP in ids else '-'} of {len(ids)}"
def suggest(a):
    c, l, w = a.split(":", 2)
    q = json.dumps([[["IJ4APc", json.dumps([[None, [w], [10], [2], 4]]), None, "generic"]]])
    t = ask(f"https://play.google.com/_/PlayStoreUi/data/batchexecute?rpcids=IJ4APc&hl={l}&gl={c}", l, ("f.req=" + urllib.parse.quote(q)).encode())
    row = json.loads(json.JSONDecoder().raw_decode(t[t.index('[["wrb.fr"'):])[0][0][2] or "null")
    return f"{c} {w} | " + (" ; ".join(x[0] for x in row[0][0]) if row and row[0] and row[0][0] else "-")
args = sys.argv[1:]; what = place
if args[:1] == ["suggest"]: what, args = suggest, args[1:]
def safe(a):
    try: return what(a)
    except Exception as e: return f"{a} | no answer ({str(e)[:60]})"
with cf.ThreadPoolExecutor(3) as p: print(*p.map(safe, args), sep="\n")
