"""Editable copies of all four materials using the exact returned user's geometry and UVs."""
from pathlib import Path
import base64,copy,hashlib,json

ROOT=Path(__file__).resolve().parents[1]
def main():
    source=json.loads((ROOT/'art/blockbench/user-armor-0.15.5/brass_armor.bbmodel').read_text(encoding='utf-8'))
    version=next(line.split('=',1)[1] for line in (ROOT/'gradle.properties').read_text().splitlines() if line.startswith('version='))
    out=ROOT/f'art/blockbench/armor-{version}';out.mkdir(parents=True,exist_ok=True);manifest={}
    for metal,label in [('bronze','청동'),('brass','황동'),('iron','철'),('gold','금')]:
        model=copy.deepcopy(source);model['name']=metal+'_armor';model['model_identifier']=metal+'_worn_armor'
        raw=(ROOT/f'src/main/resources/assets/primitive_survival/textures/entity/equipment/humanoid/{metal}.png').read_bytes()
        model['textures'][0]['name']=metal+'_armor.png';model['textures'][0]['source']='data:image/png;base64,'+base64.b64encode(raw).decode()
        model['groups'][0]['name']=label+' 갑옷 — 사용자 공통 형태'
        # None of the user cuboids, UVs, pivots, alpha cutouts or hidden states change.
        assert model['elements']==source['elements'] and model['outliner']==source['outliner']
        target=out/(metal+'_armor.bbmodel');target.write_text(json.dumps(model,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
        (out/(metal+'_armor.png')).write_bytes(raw)
        manifest[metal]=dict(textureSHA256=hashlib.sha256(raw).hexdigest(),exactUserGeometry=True,project=target.name)
    (out/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    (out/'사용법.ko.md').write_text('''# 네 금속 갑옷 편집본

반환해 주신 철 갑옷의 픽셀 무늬·투명 영역을 네 금속에 똑같이 적용했습니다.
철 그림은 원본 그대로이며 청동·황동·금은 금속 색상만 다릅니다.
기존 형태·크기·UV·숨김 상태와 참고 인체는 유지했습니다.
착용 참고 인체는 별도 잠금 스킨이며 게임 장비로 수입하지 않습니다.
Blockbench에서 원하는 .bbmodel을 열고 첫 번째 금속_armor.png를 선택해 Paint 모드로 편집하세요.
투구·흉갑의 표시 우선순위는 In Front입니다. 기존에 열려 있는 편집 탭은 덮어쓰지 않았습니다.
File → Save Project (Ctrl+Alt+S)로 저장한 .bbmodel을 보내주세요. 갑옷 PNG도 받을 수 있습니다.
장비 UV는 64×32를 유지하세요. 게임 아이콘은 별도의 32×32 그림입니다.
''',encoding='utf-8')
    print('REDESIGNED_ARMOR_EXPORT_OK four texture-embedded projects; every original element/UV/visibility exact')

if __name__=='__main__':main()
