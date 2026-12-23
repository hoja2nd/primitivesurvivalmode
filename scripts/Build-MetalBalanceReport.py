"""Build the checked-in equipment tables from Metal324GameTests (Python 3.10+)."""
import csv
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REPORT = ROOT / 'reports/metal-0.31.24'
LANG = json.loads((ROOT / 'src/main/resources/assets/primitive_survival/lang/ko_kr.json').read_text(encoding='utf-8'))
ARMOR = dict(none='맨몸', gold='금', brass='황동', bronze='청동', iron='철', meteoric_iron='운철', netherite='네더라이트')
MODES = dict(melee='일반 공격', sweep='장검 휩쓸기 주변 피해', charge='창 돌진', throw='완충 투창')
SLOTS = dict(HEAD='투구', CHEST='흉갑', LEGS='각반', set='세트')
lines = []


def read(name):
    with (REPORT / f'{name}.csv').open(encoding='utf-8', newline='') as file:
        return list(csv.DictReader(file))


def name(key):
    if key.startswith('minecraft:'):
        mat, kind = key.split(':')[1].split('_')
        return {'wooden':'나무', 'stone':'돌', 'iron':'철', 'netherite':'네더라이트'}[mat] + ' ' + {
            'shovel':'삽', 'spear':'창', 'axe':'도끼', 'pickaxe':'곡괭이', 'sword':'검 (바닐라 ID)'}[kind]
    return LANG['item.' + key.replace(':', '.')]


def fmt(value):
    return f'{float(value):.4f}'.rstrip('0').rstrip('.')


def row(*cells):
    lines.append('| ' + ' | '.join(map(str, cells)) + ' |')


def header(*cells):
    lines.append('')
    row(*cells)
    row(*(['---'] + ['---:'] * (len(cells) - 1)))


tools = read('tools')
hits = {}
for r in read('damage'):
    group = hits.setdefault((r['weapon'], r['sharp'], r['mode']), {})
    assert r['armor'] not in group and float(r['damage']) > 0, r
    group[r['armor']] = r
assert len(hits) == 87 and all(set(group) == set(ARMOR) for group in hits.values())
lines.append("""# 0.31.24 장비 수치와 무기별 피해 실측

아래 표는 Minecraft 26.3 서버에서 `Metal324GameTests`를 실행한 결과다. 도구 50종, 공격 조건 87가지, 방어구 조합 7가지로 총 609건의 피해를 측정했다. 획득 제한이 있는 바닐라 네더라이트 검도 별도로 검사했다.

## 방어구

서버 플레이어에게 실제로 입힌 세트의 최종 속성과 각 부위의 장착 속성을 기록했다. 방어점 20을 넘으면 윗줄에 초과분만 그린다. 철은 반 칸, 운철은 한 칸 반, 네더라이트는 두 칸이 추가된다. 단단한 갑옷 판정에는 네더라이트 투구와 흉갑만 추가했다.""")
header('재질', '부위', '방어점', '강도', '밀림 저항', '최대 내구도')
for r in read('armor'):
    if r['set'] != 'none':
        row(ARMOR[r['set']], SLOTS[r['slot']], fmt(r['defense']), fmt(r['toughness']),
            fmt(float(r['knockback']) * 100) + '%', r['durability'] if r['slot'] != 'set' else '—')

lines.append("""
## 기본 공격과 마모

피해와 공속은 무기를 든 플레이어의 최종 기본 속성이다. 완충은 공격 게이지를 초기화하고 매 틱 부분 시간 0에서 처음 100%가 되는 시점이다. 간격은 완충과 동일 피해 재허용 실측값 중 긴 쪽이다. 20틱이 1초다. 공속 속성의 부동소수점 오차로 네더라이트 도끼는 이 기준에서 26틱이 걸렸다. 실제 조작 지연이나 돌진·투창 재준비 시간은 포함하지 않는다.

공격 마모는 맨몸과 네더라이트 세트를 한 번 타격한 결과다. 채굴은 돌에 대해 `mineBlock`을 한 번 호출한 값이며 채굴 허용 여부와는 별개다. 제작은 금속 도구의 실제 제작법 태그와 비용을 분리해 제작 엔진으로 한 번씩 실행했다. 복수 비용은 제작법에 따라 다르다. 연마는 새 도구의 유지량이다. —는 해당 기록이 없음을 뜻한다.""")
header('도구', '피해', '초당 공격', '내구도', '완충 틱', '간격 틱', '공격 마모 맨몸/네라', '채굴', '제작', '연마')
for r in tools:
    key = r['weapon']
    g = hits[key, 'false', 'melee']
    row(name(key), fmt(r['damage']), fmt(r['speed']), r['durability'] if int(r['durability']) else '—',
        r['recharge'], r['interval'], g['none']['wear'] + '/' + g['netherite']['wear'],
        r['mining'], r['craft'] or '—', r['edge'] if int(r['edge']) else '—')

lines.append("""
## 무기와 방어구 조합별 피해

각 칸은 **실제 피해 / 맨몸 대비 감소율(%) / 체력 20 기준 타수** 순서다. 매번 새 철 골렘에 세 부위를 입히고 체력 변화를 측정했다. 감소율에는 재질 상성이 포함된다. 타수는 실측 피해를 소수 넷째 자리까지 반올림한 뒤 20을 나눠 올림했다. 모든 명중에서 장비·연마·방어 상태가 같다고 가정한 계산값이며 무기 파손, 방어구 손상, 회복은 반영하지 않는다.

일반 공격은 비치명 완충 공격, 휩쓸기는 두 번째 대상, 돌진은 초당 12블록 속도의 운동 무기 판정, 투창은 탑재 창으로 생성한 발사체의 실제 명중 처리다. 마모 열은 맨몸과 네더라이트 세트에 대한 마모다. 휩쓸기는 최초 타격 외의 추가 비용이며 투창은 발사 비용을 제외한 명중 시점의 값이다. 발사 때는 탑재 창의 일반 마모량에 1.5배를 적용하고 반 단위를 이월한다.""")
for mode, label in MODES.items():
    for sharp in ('false', 'true'):
        group = [(k, v) for k, v in hits.items() if k[1:] == (sharp, mode)]
        if not group:
            continue
        lines.append('\n### ' + label + (' · 연마' if sharp == 'true' else ' · 기본'))
        header('무기', *ARMOR.values(), '마모')
        for (key, _, _), g in group:
            base = float(g['none']['damage'])
            cells = []
            for material in ARMOR:
                damage = float(g[material]['damage'])
                reduction = round(100 * (1 - damage / base), 2)
                count = math.ceil(20 / round(damage, 4) - 1e-8)
                cells.append(f'{fmt(damage)} / {fmt(reduction)}% / {count}')
            row(name(key), *cells, g['none']['wear'] + '/' + g['netherite']['wear'])

lines.append("""
## 생성 장비

고정 시드 3242026을 사용했다. 피글린과 브루트는 각각 10만 UUID를 실제 추첨 함수에 넣었고, 부위별 성공 사례는 별도로 구조물 생성과 저장·복원까지 검사했다. 금 각반은 10% 기본 판정에서 네더라이트 각반으로 대체된 경우를 제외한 수다. 복수는 희귀 장비 두 부위 이상이다.""")
header('종류', '표본', '네더라이트 장검', '흉갑', '각반', '금 각반', '복수')
for r in read('spawns'):
    if r['population'] in ('piglin','brute'):
        row('피글린' if r['population']=='piglin' else '브루트', *list(r.values())[1:])
lines.append("""
일반·창백한 부족민, 야만인, 상인 장비 후보군은 각각 1만 회에서 네더라이트 0건이었다. 일반 부족민 표본은 고용 전후도 확인했다. 야만인은 금속 장비 추첨에서 빠진다. 상인은 시작 무기와 방어구 후보군을 표본 추출하고 예비 상품 목록도 검사했다. 이 수치는 별개 엔티티를 모두 월드에 소환한 결과는 아니다.

성체가 희귀 장비 한 부위 이상을 입을 이론 확률은 1 − 0.995³ ≈ 1.4925%다. 사체에 남은 장비를 회수하면 주조법을 배우기 전에 사용 가능하다. 희귀 목록에 곡괭이와 망치는 없어 이 경로로 고대 잔해를 바로 캘 수는 없다.

서버 테스트를 실행한 뒤 `python scripts/Build-MetalBalanceReport.py`로 이 문서를 갱신할 수 있다.""")
(ROOT / 'EQUIPMENT_BALANCE.ko.md').write_text('\n'.join(lines) + '\n', encoding='utf-8', newline='\n')
