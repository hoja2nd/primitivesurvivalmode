"""User-authored 3x3 forging positions; shared by existing resource builders."""
from copy import deepcopy
P='primitive_survival:'
def forged(material,slots,result,duration=320,tools=None):
 return dict(category='technology',station='large_hearth',materials=[dict(item=material,count=len(slots))],tools=[tools if tools is not None else dict(iron_hammer=1)],result=dict(item=P+result,count=1),duration=duration,completion_sound='minecraft:block.anvil.use',layouts=[[dict(slot=s,ingredient=0,count=1) for s in slots]])
def assembled(part,result):
 return dict(category='tools',station='hand',materials=[dict(item=P+part,count=1),dict(tag=P+'medium_branch_materials',count=1)],tools=[{}],result=dict(item=P+result,count=1),shapeless=True,layouts=[[dict(slot=1,ingredient=0,count=1),dict(slot=4,ingredient=1,count=1)]])
def patches():
 return {
 'weapons/iron_longsword':forged('minecraft:iron_ingot',[2,4,6],'iron_longsword',400),
 'weapons/bronze_longsword':forged(P+'bronze_ingot',[2,4,6],'bronze_longsword',400),
 'weapons/bronze_knife':forged(P+'bronze_ingot',[2,4],'bronze_knife'),
 'weapons/meteoric_iron_longsword':assembled('meteoric_iron_longsword_blade','meteoric_iron_longsword'),
 'meteoric_iron/knife':assembled('meteoric_iron_knife_blade','meteoric_iron_knife'),
 }
def additions(existing):
 rows={
 'meteoric_iron_knife_blade':forged(P+'meteoric_iron_chunk',[4],'meteoric_iron_knife_blade'),
 'meteoric_iron_longsword_blade':forged(P+'meteoric_iron_chunk',[2,4],'meteoric_iron_longsword_blade',400),
 'bronze_spear_head':forged(P+'bronze_ingot',[4],'bronze_spear_head',200,dict(hammer=2)),
 'bronze_axe_head':forged(P+'bronze_ingot',[0,1,3],'bronze_axe_head',300,dict(hammer=2)),
 'bronze_axe':assembled('bronze_axe_head','bronze_axe'),
 }
 rows['bronze_axe']['result']['item']=P+'bronze_axe'
 for metal in ['bronze','iron']:
  row=deepcopy(existing['stone_spear']);row['materials'][0]={'item':P+metal+'_spear_head','count':1};row['result']['item']=P+'bronze_spear' if metal=='bronze' else 'minecraft:iron_spear';rows[metal+'_spear']=row
 row=deepcopy(existing['iron_javelin']);row['materials'][-1]['item']=P+'bronze_spear';row['result']['item']=P+'bronze_javelin';rows['bronze_javelin']=row
 for name in ['bronze_axe','bronze_spear']:
  row=deepcopy(existing['sharpening/primitive_survival/iron_knife']);row['materials'][0]['item']=P+name;row['result']['item']=P+name;rows['sharpening/primitive_survival/'+name]=row
 return rows
