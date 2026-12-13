"""Constrain Beta 1 changes against the shipped 0.19.0, including every old pixel."""
from pathlib import Path
from zipfile import ZipFile
import hashlib, json

ROOT = Path(__file__).resolve().parents[1]
OLD, VERSION = '0.19.0', '0.20.0'
CODE = 'dev/primitivesurvival/'
DATA = 'data/primitive_survival/'
ART = 'assets/primitive_survival/'
FAMILIES = set('''PrimitiveSurvival ModMenus StoneItem ToolWear carcass/CarcassAppearance
carcass/CarcassEntity carcass/Carcasses crafting/HandCrafting entities/AnimalBrain
metallurgy/FacilityBlockEntity mixin/AnimalPlayerDamageMixin mixin/ToolStackMixin
mixin/ContainerActionSyncMixin mixin/DropInventorySyncMixin mixin/MountCargoMixin
mixin/MountHorseMixin mixin/MountMenuMixin mixin/MountMenuTransferMixin
mixin/TribeAiSleepMixin client/PrimitiveSurvivalClient client/TribeRenderer
client/appearance/AppearanceTextures client/CapturedBolaLayer client/HeldCandleFlame
client/MountVisualState client/TribeTradeScreen client/mixin/MountRenderStateMixin
client/mixin/MountRendererMixin client/mixin/MountScreenMixin client/mixin/SaddleBagsModelMixin
mounts/MountRules mounts/MountAccess mounts/Mounts mounts/BolaEntity mounts/MountState
tribes/TribeConfig tribes/TribeNpc tribes/Tribes tribes/BetaCampFeature tribes/CampLedger
tribes/CampStandard tribes/TradeMenu tribes/TribeData tribes/TribeTrade'''.split())


def code_allowed(name):
    return name.startswith(CODE) and name.endswith('.class') and name[len(CODE):-6].split('$')[0] in FAMILIES


def main():
    previous = ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not previous.exists():
        previous = ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar = ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    changed_resources = {'fabric.mod.json', 'META-INF/MANIFEST.MF', 'primitive_survival.mixins.json',
        'primitive_survival.client.mixins.json', DATA+'creative/order.json', DATA+'recipe_book/order.json',
        ART+'items/torch.json', ART+'models/item/torch_flame.json',
        ART+'lang/ko_kr.json', ART+'lang/en_us.json'}
    removed_resources = {DATA+'tribes/default.json'}
    names = ['woodland', 'river', 'steppe', 'arid', 'neanderthal']
    added_resources = {DATA+'mounts/default.json', DATA+'tribal_beta1/default.json',
        DATA+'hand_recipes/bola.json', DATA+'tags/item/wooden_tool_remains.json',
        DATA+'worldgen/feature/beta_camp.json', DATA+'worldgen/placed_feature/beta_camp.json',
        DATA+'loot_table/blocks/camp_standard.json', ART+'blockstates/camp_standard.json',
        ART+'items/bola.json', ART+'items/camp_standard.json', ART+'models/item/bola.json',
        ART+'models/item/camp_standard.json', ART+'textures/item/bola.png',
        ART+'textures/entity/neanderthal.png', ART+'textures/entity/bola_binding.png',
        ART+'textures/gui/sprites/container/slot/reins.png', 'assets/minecraft/textures/item/saddle.png'} | {
        ART+f'{folder}/camp_standard_{n}.{extension}' for n in names for folder, extension in
        [('models/block', 'json'), ('textures/block', 'png')]}
    with ZipFile(previous) as a, ZipFile(jar) as b:
        before = {n for n in a.namelist() if not n.endswith('/')}
        after = {n for n in b.namelist() if not n.endswith('/')}
        changed = {n for n in before & after if a.read(n) != b.read(n)}
        added, removed = after-before, before-after
        for actual, allowed in [(changed, changed_resources), (added, added_resources), (removed, removed_resources)]:
            assert {n for n in actual if not code_allowed(n)} == allowed, sorted({n for n in actual if not code_allowed(n)} ^ allowed)
        pngs = {n for n in before if n.endswith('.png')}
        assert len(pngs) == 365 and all(n in after and a.read(n) == b.read(n) for n in pngs)
        assert len([n for n in added if n.endswith('.png')]) == 10
        for language in ['ko_kr', 'en_us']:
            name = ART+f'lang/{language}.json'
            x, y = json.loads(a.read(name)), json.loads(b.read(name))
            assert all(y.get(k) == v for k, v in x.items())
        x, y = json.loads(a.read('fabric.mod.json')), json.loads(b.read('fabric.mod.json'))
        assert x.pop('version') == OLD and y.pop('version') == VERSION and x == y
        # Every old species profile and terrain/noise/carver resource is covered by the exact diff.
        assert a.read(DATA+'animal_ai/default.json') == b.read(DATA+'animal_ai/default.json')
        assert not any(n.startswith('dev/primitivesurvival/test/') or '/atlases/' in n for n in after)
        untouched_classes = len([n for n in before & after if n.endswith('.class') and n not in changed])
    pack = ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a, ZipFile(pack) as b:
        x, y = json.loads(a.read('modrinth.index.json')), json.loads(b.read('modrinth.index.json'))
        assert x['files'] == y['files'] and x['dependencies'] == y['dependencies']
        skip = {'modrinth.index.json', 'overrides/ENTITIES.md', 'overrides/BETA1.ko.md'}
        aa = set(a.namelist()) - skip - {f'overrides/mods/primitive-survival-{OLD}.jar'}
        bb = set(b.namelist()) - skip - {f'overrides/mods/primitive-survival-{VERSION}.jar'}
        assert aa == bb and all(a.read(n) == b.read(n) for n in aa)
        assert b.read('overrides/mods/'+jar.name) == jar.read_bytes()
        for name in ['ENTITIES.md', 'BETA1.ko.md']:
            assert b.read('overrides/'+name) == (ROOT/name).read_bytes()
    report = dict(version=VERSION, unchangedPreviousPNGs=len(pngs), unchangedOtherClasses=untouched_classes,
        allAnimalProfilesAndUnrelatedTerrainDataExact=True, externalPackPayloadExact=True,
        changed=sorted(changed), added=sorted(added), removed=sorted(removed),
        jarBytes=jar.stat().st_size, jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),
        packBytes=pack.stat().st_size, packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/beta1-distribution-{VERSION}.json').write_text(json.dumps(report, indent=2)+'\n', encoding='utf8')
    print('BETA1_DISTRIBUTION_OK', json.dumps({k: v for k, v in report.items() if k not in ['changed', 'added', 'removed']}))


if __name__ == '__main__':
    main()
