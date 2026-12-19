"""One shared large-hearth layout for plate and meteoric greaves."""
def greaves_recipe(metal):
    meteor = metal == "meteoric_iron"
    base = "primitive_survival:" + metal
    return dict(category="technology", station="large_hearth",
                materials=[dict(item=base + ("_chunk" if meteor else "_plate"), count=4),
                           dict(item="minecraft:lead", count=2)],
                tools=[dict(iron_hammer=1)], result=dict(item=base+"_greaves", count=1),
                duration=480 if meteor else 280, allow_translation=not meteor,
                completion_sound="minecraft:block.anvil.use",
                layouts=[[dict(slot=i, ingredient=int(i % 3 == 1), count=1) for i in range(6)]])
