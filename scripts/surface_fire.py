"""Keep every ground-cover orientation visible under either type of bottle fire."""
def with_fire(variants):
    parts = [
        dict(when=dict(pair.split('=') for pair in key.split(',')), apply=model)
        for key, model in variants.items()
    ]
    for flame, prefix in [('1', 'fire'), ('2', 'soul_fire')]:
        for y in range(0, 360, 90):
            parts.append(dict(when=dict(flame=flame), apply=dict(model=f'minecraft:block/{prefix}_side0', y=y)))
    return dict(multipart=parts)
