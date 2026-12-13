from pathlib import Path
import json
ROOT=Path(__file__).resolve().parents[1]
def main():
    for locale in ['ko_kr','en_us']:
        path=ROOT/f'src/main/resources/assets/primitive_survival/lang/{locale}.json';lang=json.loads(path.read_text(encoding='utf-8'))
        values={'vinegar':'식초를 담은 토기','vinegar_gauge':'식초 발효','vinegar_progress':'식초 발효: %s / %s 틱','vinegar_uses':'남은 식초: %s회분'} if locale=='ko_kr' else {'vinegar':'Pot of Vinegar','vinegar_gauge':'Vinegar fermentation','vinegar_progress':'Vinegar fermentation: %s / %s ticks','vinegar_uses':'Vinegar remaining: %s uses'}
        lang.update({'primitive.pot.'+k:v for k,v in values.items()});path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
if __name__=='__main__':main()
