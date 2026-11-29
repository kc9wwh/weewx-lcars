#!/usr/bin/env bash
# Render every LCARS page against a throwaway WeeWX simulator station and check the output.
# Needs WeeWX 5 on the PATH (pip install weewx). Leaves the station in $WORK for inspection.
#   scripts/test-render.sh            # uses a temp dir
#   WORK=/tmp/lcars-test scripts/test-render.sh
set -euo pipefail
cd "$(dirname "$0")/.."
REPO="$PWD"
WORK="${WORK:-$(mktemp -d)}"
STATION="$WORK/station"
DAYS="${DAYS:-3}"

echo "==> Creating simulator station in $STATION"
rm -rf "$STATION"
weectl station create "$STATION" --no-prompt --driver=weewx.drivers.simulator \
  --location="LCARS Test" --altitude=911,foot --latitude=44.81 --longitude=-91.50 \
  --units=us --register=n >/dev/null

python3 - "$STATION" "$DAYS" <<'PY'
import sys, datetime, configobj
station, days = sys.argv[1], int(sys.argv[2])
c = configobj.ConfigObj(f'{station}/weewx.conf', encoding='utf-8')
start = datetime.datetime.now() - datetime.timedelta(days=days)
c['Simulator'].update({'mode': 'generator', 'start': start.strftime('%Y-%m-%dT%H:%M'), 'loop_interval': '60'})
for k, v in c['StdReport'].items():
    if isinstance(v, dict) and 'skin' in v:
        v['enable'] = 'false'
c['Logging'] = {'root': {'handlers': ['console']}}
c.write()
PY

echo "==> Generating ~$DAYS days of simulated data"
timeout "${GEN_SECONDS:-60}" weewxd --config "$STATION/weewx.conf" >"$WORK/generate.log" 2>&1 || true
python3 - "$STATION" <<'PY'
import sys, sqlite3, time
db = sqlite3.connect(f'{sys.argv[1]}/archive/weewx.sdb')
db.execute('DELETE FROM archive WHERE dateTime > ?', (int(time.time()),)); db.commit()
n, = db.execute('SELECT COUNT(*) FROM archive').fetchone()
print(f'    {n} archive records')
if n < 100: sys.exit('Not enough simulated data; raise GEN_SECONDS')
PY
weectl database rebuild-daily --config "$STATION/weewx.conf" -y >/dev/null 2>&1

echo "==> Installing skin from working tree"
cp -r "$REPO/skins/LCARS" "$STATION/skins/"
python3 - "$STATION" <<'PY'
import sys, configobj
c = configobj.ConfigObj(f'{sys.argv[1]}/weewx.conf', encoding='utf-8')
c['StdReport']['LCARSReport'] = {'skin': 'LCARS', 'enable': 'true', 'HTML_ROOT': 'public_html/lcars'}
c.write()
PY

echo "==> Running LCARSReport"
rm -rf "$STATION/public_html/lcars"
weectl report run LCARSReport --config "$STATION/weewx.conf" >"$WORK/report.log" 2>&1
if grep -q "ERROR" "$WORK/report.log"; then grep -A20 ERROR "$WORK/report.log"; exit 1; fi

echo "==> Checking output"
python3 - "$STATION/public_html/lcars" <<'PY'
import sys, os, re, json, glob
out = sys.argv[1]
expected = ['index', 'radar', 'kiosk', 'yesterday', 'week', 'month', 'year', 'history']
fail = False

def check_html(rel_path):
    global fail
    path = os.path.join(out, rel_path)
    if not os.path.exists(path):
        print(f'    MISSING {rel_path}'); fail = True; return ''
    s = open(path, encoding='utf-8').read()
    blocks = re.findall(r'<script type="application/json" id="([^"]+)">(.*?)</script>', s, re.S)
    for bid, body in blocks:
        try:
            json.loads(body)
        except Exception as e:
            print(f'    {rel_path}: bad JSON in #{bid}: {e}'); fail = True
    leftovers = re.findall(r'\$[A-Za-z_][\w.]*', re.sub(r'<script.*?</script>', '', s, flags=re.S))
    if leftovers:
        print(f'    {rel_path}: unrendered Cheetah placeholders {sorted(set(leftovers))[:5]}'); fail = True
    print(f'    ok  {rel_path}  ({len(s)//1024} KB, {len(blocks)} JSON blocks)')
    return s

rendered_archive = []
for name in expected:
    s = check_html(f'{name}.html')
    if name == 'history' and s:
        rendered_archive.append(('history.html', s))

aj_path = os.path.join(out, 'archive.json')
if not os.path.exists(aj_path):
    print('    MISSING archive.json'); fail = True
else:
    try:
        aj = json.loads(open(aj_path, encoding='utf-8').read())
        if not aj.get('years') or not aj.get('months'):
            print(f'    archive.json: empty years/months: {aj}'); fail = True
        else:
            print(f'    ok  archive.json  ({len(aj["years"])} years, {len(aj["months"])} months)')
    except Exception as e:
        print(f'    archive.json: bad JSON: {e}'); fail = True

cj_path = os.path.join(out, 'current.json')
if not os.path.exists(cj_path):
    print('    MISSING current.json'); fail = True
else:
    try:
        cj_raw = open(cj_path, encoding='utf-8').read()
        leftovers = re.findall(r'\$[A-Za-z_][\w.]*', cj_raw)
        if leftovers:
            print(f'    current.json: unrendered Cheetah placeholders {sorted(set(leftovers))[:5]}'); fail = True
        cj = json.loads(cj_raw)
        for req_k in ('station', 'updated', 'primary', 'secondary', 'sensors'):
            if req_k not in cj:
                print(f'    current.json: missing {req_k}'); fail = True
        prim = cj.get('primary', {})
        for req_p in ('outTemp', 'outHumidity', 'windSpeed', 'rain'):
            if req_p not in prim:
                print(f'    current.json: missing primary.{req_p}'); fail = True
        print(f'    ok  current.json  ({cj.get("sensors", {}).get("reporting")}/{cj.get("sensors", {}).get("total")} sensors)')
    except Exception as e:
        print(f'    current.json: bad JSON: {e}'); fail = True

yr_pages = sorted(os.path.basename(p) for p in glob.glob(os.path.join(out, 'year-[0-9][0-9][0-9][0-9].html')))
mo_pages = sorted(os.path.basename(p) for p in glob.glob(os.path.join(out, 'month-[0-9][0-9][0-9][0-9]-[0-9][0-9].html')))
if not yr_pages:
    print('    MISSING year-YYYY.html pages'); fail = True
if not mo_pages:
    print('    MISSING month-YYYY-MM.html pages'); fail = True
for rel in yr_pages + mo_pages:
    s = check_html(rel)
    if s:
        rendered_archive.append((rel, s))

yr_noaa = sorted(os.path.relpath(p, out) for p in glob.glob(os.path.join(out, 'NOAA', 'NOAA-[0-9][0-9][0-9][0-9].txt')))
mo_noaa = sorted(os.path.relpath(p, out) for p in glob.glob(os.path.join(out, 'NOAA', 'NOAA-[0-9][0-9][0-9][0-9]-[0-9][0-9].txt')))
if not yr_noaa:
    print('    MISSING NOAA/NOAA-YYYY.txt'); fail = True
if not mo_noaa:
    print('    MISSING NOAA/NOAA-YYYY-MM.txt'); fail = True
for rel in yr_noaa + mo_noaa:
    txt = open(os.path.join(out, rel), encoding='utf-8').read()
    if not txt.strip():
        print(f'    {rel}: empty'); fail = True; continue
    leftovers = re.findall(r'\$[A-Za-z_][\w.]*', txt)
    if leftovers:
        print(f'    {rel}: unrendered Cheetah placeholders {sorted(set(leftovers))[:5]}'); fail = True
    print(f'    ok  {rel}  ({len(txt)} bytes)')

link_re = re.compile(r'href="(year-\d{4}\.html|month-\d{4}-\d{2}\.html|NOAA/NOAA-\d{4}(?:-\d{2})?\.txt)"')
for src_rel, body in rendered_archive:
    for target in sorted(set(link_re.findall(body))):
        if not os.path.exists(os.path.join(out, target)):
            print(f'    {src_rel}: broken link -> {target}'); fail = True

for asset in ['lcars.css', 'lcars.js', 'sw.js', 'vendor/apexcharts.min.js', 'vendor/leaflet.js', 'fonts/antonio-latin-400-normal.woff2']:
    p = os.path.join(out, asset)
    if not os.path.exists(p) or os.path.getsize(p) == 0:
        print(f'    MISSING or empty {asset}'); fail = True

png_icons = ['icons/icon-192.png', 'icons/icon-512.png', 'icons/icon-maskable-512.png', 'icons/apple-touch-icon.png']
for rel in png_icons:
    p = os.path.join(out, rel)
    if not os.path.exists(p):
        print(f'    MISSING {rel}'); fail = True
    elif open(p, 'rb').read(4) != b'\x89PNG':
        print(f'    {rel}: invalid PNG signature'); fail = True

mf_path = os.path.join(out, 'manifest.webmanifest')
if not os.path.exists(mf_path):
    print('    MISSING manifest.webmanifest'); fail = True
else:
    try:
        mf_raw = open(mf_path, encoding='utf-8').read()
        leftovers = re.findall(r'\$[A-Za-z_][\w.]*', mf_raw)
        if leftovers:
            print(f'    manifest.webmanifest: unrendered Cheetah placeholders {sorted(set(leftovers))[:5]}'); fail = True
        mf = json.loads(mf_raw)
        for req_k in ('name', 'short_name', 'start_url'):
            if not str(mf.get(req_k, '')).strip():
                print(f'    manifest.webmanifest: missing {req_k}'); fail = True
        if mf.get('display') != 'standalone':
            print(f'    manifest.webmanifest: display != standalone ({mf.get("display")})'); fail = True
        for ic in mf.get('icons', []):
            src = ic.get('src', '')
            if not src or not os.path.exists(os.path.join(out, src)):
                print(f'    manifest.webmanifest: missing icon {src}'); fail = True
        print(f'    ok  manifest.webmanifest  ({mf.get("short_name")})')
    except Exception as e:
        print(f'    manifest.webmanifest: bad JSON: {e}'); fail = True
sys.exit(1 if fail else 0)
PY
echo "==> All pages rendered. Output: $STATION/public_html/lcars"
echo "    Preview: python3 -m http.server -d $STATION/public_html/lcars 8000"
