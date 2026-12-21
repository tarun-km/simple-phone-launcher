"""Writes a demo config.json and events.csv for screenshots.
Usage: seed.py OUT_DIR [--preset MEMORY] [--needs lowVision,tremor] [--lang hi] [--now EPOCH_MS] [--trial]
Everything here is invented: the numbers use the +91 00000 range, which cannot be dialled."""
import argparse, datetime as dt, json, os, random, time

a = argparse.ArgumentParser()
a.add_argument('out'); a.add_argument('--preset', default='MEMORY'); a.add_argument('--needs', default='')
a.add_argument('--lang', default=''); a.add_argument('--now', type=int, default=int(time.time() * 1000)); a.add_argument('--trial', action='store_true')
o = a.parse_args()
NAMES = {
    'hi': dict(me='अम्मा', priya='प्रिया', ravi='रवि', meera='मीरा', plan=['दवा', 'नाश्ता', 'टहलना', 'खाना', 'आराम', 'पूजा', 'सोना']),
    'kn': dict(me='ಅಮ್ಮ', priya='ಪ್ರಿಯಾ', ravi='ರವಿ', meera='ಮೀರಾ', plan=['ಔಷಧಿ', 'ತಿಂಡಿ', 'ನಡಿಗೆ', 'ಊಟ', 'ವಿಶ್ರಾಂತಿ', 'ಪೂಜೆ', 'ನಿದ್ರೆ']),
}.get(o.lang, dict(me='Amma', priya='Priya', ravi='Ravi', meera='Meera', plan=['Medicine', 'Breakfast', 'Walk', 'Lunch', 'Rest', 'Prayer', 'Sleep']))
call = lambda i, n: dict(id=i, kind='CALL', label=NAMES[i], phone='+91000000000' + str(n), photo=f'tile-{i}.jpg')
tiles = [call('priya', 1), call('ravi', 2), dict(id='photos', kind='PHOTOS'), dict(id='sos', kind='SOS')]
if o.preset in ('PICTURE', 'SIMPLE'):
    tiles = [call('priya', 1), call('ravi', 2), call('meera', 3), dict(id='photos', kind='PHOTOS'), dict(id='camera', kind='CAMERA'), dict(id='sos', kind='SOS')]
times = [8 * 60, 8 * 60 + 30, 10 * 60, 13 * 60, 15 * 60, 18 * 60 + 30, 21 * 60]
today = dt.date.fromtimestamp(o.now / 1000)
epoch_day = (today - dt.date(1970, 1, 1)).days
cfg = dict(schema=1, personName=NAMES['me'], preset=o.preset, needs={n: True for n in o.needs.split(',') if n}, languageTag=o.lang,
           tiles=tiles, sos=dict(contacts=[dict(name=NAMES['priya'], phone='+910000000001'), dict(name=NAMES['ravi'], phone='+910000000002')]),
           dayPlan=[dict(minuteOfDay=m, label=l, symbol=s) for m, l, s in zip(times, NAMES['plan'], ['💊', '🍳', '🚶', '🍛', '😴', '🙏', '🛏️'])], setupDone=True)
if o.trial:
    cfg['trial'] = dict(startEpochDay=epoch_day - 12, days=14, a={}, b=dict(layout='LIST'))
rnd, ev = random.Random(7), []
for back in range(29, -1, -1):
    day = today - dt.timedelta(days=back)
    arm = ('A' if (12 - back) % 2 == 0 else 'B') if o.trial and back <= 12 else ''
    for _ in range(rnd.choice([1, 2, 2, 3, 3, 4])):
        t = int(dt.datetime.combine(day, dt.time(rnd.choice([9, 10, 11, 17, 18, 18, 19]), rnd.randrange(60))).timestamp() * 1000)
        if t > o.now: t = o.now - 60_000
        who = rnd.choice(['priya', 'priya', 'priya', 'ravi'])
        ev += [(t, 'hs', '', arm, 0), (t + 9000, 'to', who, arm, 0), (t + 9000, 'cs', who, arm, int(rnd.triangular(9, 85, 24) * 1000 * (0.75 if arm == 'B' else 1)))]
        if rnd.random() < (.12 if arm == 'B' else .3): ev.append((t + 4000, rnd.choice(['dt', 'tf']), '', arm, 0))
    for _ in range(rnd.randrange(3)): ev += [(t + 100000, 'to', 'photos', arm, 0), (t + 110000, 'pv', '', arm, 0)]
    if rnd.random() < .35: ev.append((t + 50000, 'eb', '', arm, 0))
ev.append((o.now - 29 * 86400000, 'sd', '', '', 402000))
os.makedirs(o.out, exist_ok=True)
json.dump(cfg, open(os.path.join(o.out, 'config.json'), 'w', encoding='utf-8'), ensure_ascii=False)
open(os.path.join(o.out, 'events.csv'), 'w', newline='\n').writelines(','.join(map(str, e)) + '\n' for e in sorted(ev))
