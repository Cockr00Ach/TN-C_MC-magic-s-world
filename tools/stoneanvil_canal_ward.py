"""Two-storey waterside homes below the Stoneanvil foundry. Y is the street floor."""

from stoneanvil_settlements import ROLES


# Feet coordinates, including both levels of the pedestrian circuit.
CANAL_LANDMARKS = (
    (-218, 127, -61), (-226, 128, -57), (-214, 137, -57),
    (-220, 137, -63), (-212, 137, -52),
)


def _towpath(c, x0, x1, z, y):
    for x in range(x0, x1 + 1):
        for offset in (-1, 0, 1):
            flag = 'andesite' if (x + offset) % 7 else 'mossy_stone_bricks'
            c.put(x, y, z + offset, 'polished_andesite' if offset == 1 else flag)


def _gallery(c, west, east, z, outer):
    for x in range(west, east + 1):
        for offset in (-1, 0, 1):
            c.put(x, 136, z + offset, 'stripped_dark_oak_log[axis=x]' if offset == outer else 'spruce_planks')
        if x not in range(-217, -211) and x < east - 1:
            c.put(x, 137, z + outer, 'dark_oak_slab[type=bottom]')
    for x in range(west + 1, east, 10):
        for h in range(127, 136):
            c.put(x, h, z + outer, 'chiseled_deepslate' if h in (127, 135) else 'polished_basalt[axis=y]')
        for side in (-1, 1):
            c.put(x + side, 135, z + outer, 'dark_oak_stairs[facing=' + ('east' if side < 0 else 'west') + ',half=top]')
        c.put(x, 134, z - outer, 'lantern[hanging=true]')
        c.put(x, 135, z - outer, 'chain[axis=y]')


def _canal(c):
    for x in range(-237, -194):
        for z in range(-60, -54):
            bank = x in (-237, -195) or z in (-60, -55)
            floor = 'ochre_froglight[axis=y]' if not bank and x % 10 == 0 and z == -57 else 'clay'
            c.put(x, 124, z, floor)
            c.put(x, 125, z, 'mossy_stone_bricks' if bank else 'water[level=0]')
            c.put(x, 126, z, 'polished_andesite' if bank else 'air')
    for x in (-226, -214, -201):
        for w in range(-61, -53):
            for u in (-1, 0, 1):
                if w == -61:
                    deck = 'stone_brick_stairs[facing=south]'
                elif w == -54:
                    deck = 'stone_brick_stairs[facing=north]'
                else:
                    deck = 'mossy_stone_bricks' if abs(u) else 'stone_bricks'
                c.put(x + u, 127, w, deck)
                if w in (-60, -55):
                    c.put(x + u, 126, w, 'chiseled_stone_bricks')
            if -60 <= w <= -55:
                c.put(x - 1, 128, w, 'polished_andesite_slab[type=bottom]')
                c.put(x + 1, 128, w, 'polished_andesite_slab[type=bottom]')
        for u in (-1, 1):
            c.put(x + u, 129, -59, 'lantern')
            c.put(x + u, 128, -59, 'chiseled_stone_bricks')
    # The wheel dips into the water; a wooden axle enters the north-bank mill.
    for u in range(-4, 5):
        for h in range(-4, 5):
            dist = u * u + h * h
            if 9 <= dist <= 18:
                c.put(-233 + u, 130 + h, -58, 'dark_oak_planks')
            elif max(abs(u), abs(h)) <= 3 and (u == 0 or h == 0 or abs(u) == abs(h)):
                c.put(-233 + u, 130 + h, -58, 'spruce_planks')
    for z in range(-62, -56):
        c.put(-233, 130, z, 'stripped_dark_oak_log[axis=z]')
    for x in (-235, -231):
        for h in range(127, 130):
            c.put(x, h, -60, 'mossy_stone_bricks')
    for x in range(-235, -230):
        c.put(x, 129, -60, 'stripped_spruce_log[axis=x]')


def add_canal_ward(c, survey):
    # Floors rise towards the shallow SE edge. Use the original island, before
    # excavation, to prove two-sided rock cover for every authored column.
    from stoneanvil_settlements import Settlement

    ward = Settlement(54813)
    ward.chamber(-215, 126, -56, 22, 19, 21)
    # Three shallow columns on the outer south-east lip graze the island's
    # underside. Let the natural rock rise through the unused edge of the hall.
    for point in tuple(ward.blocks):
        x, y, z = point
        if 126 < survey.bounds(x, z)[0] + 3:
            del ward.blocks[point]
    _towpath(ward, -236, -194, -62, 126)
    _towpath(ward, -237, -194, -53, 126)
    _canal(ward)
    # Boardwalks span over the shops, leaving the lower walkways open underneath.
    _gallery(ward, -237, -195, -63, 1)
    _gallery(ward, -235, -194, -52, -1)
    ward.passage([(-214, 136, -63), (-214, 136, -52)], 1, 3, 'bridge')
    # The outside stair follows the rock face and returns to both upper banks.
    ward.passage([(-194, 126, -62), (-194, 126, -60), (-194, 136, -50),
                  (-196, 136, -50), (-196, 136, -52)], 1, 3)
    for index, (x, y, z, d) in enumerate([
            (-232, 126, -65, 0), (-222, 126, -65, 0), (-202, 126, -65, 0),
            (-233, 127, -50, 2), (-223, 127, -50, 2), (-213, 127, -50, 2), (-203, 127, -50, 2),
            (-232, 136, -65, 0), (-222, 136, -65, 0), (-202, 136, -65, 0),
            (-225, 136, -50, 2), (-211, 136, -50, 2)]):
        ward.house(x, y, z, d, ROLES[index % len(ROLES)])
    # A rack of naturally dyed cloth hangs across the water, above the small bridges.
    for x in (-230, -208):
        for z in (-61, -54):
            for y in range(127, 134):
                ward.put(x, y, z, 'stripped_spruce_log[axis=y]')
        for z in range(-60, -54):
            ward.put(x, 133, z, 'chain[axis=z]')
        for z, cloth in ((-60, 'cyan_wool'), (-58, 'light_gray_wool'), (-56, 'brown_wool')):
            ward.put(x, 132, z, cloth)
            ward.put(x, 131, z, cloth)
    # The west approach runs south of the original home cut into the east wall.
    ward.passage([(-249, 131, -53), (-241, 131, -53), (-236, 126, -53)], 1, 4)
    # The central gap between the north houses is an open alley to the foundry.
    ward.passage([(-211, 122, -82), (-214, 122, -79), (-214, 126, -73),
                  (-214, 126, -62)], 1, 4)
    # Make the short approaches sheltered by ledges. Inside an elliptical cave
    # the extreme ends of the quay otherwise meet intact rock at the last home.
    for x in range(-236, -194):
        for z in (-64, -63, -54, -53, -52, -51):
            for y in (128, 129, 138, 139):
                ward.blocks.setdefault((x, y, z), 'air')
    limits = {}
    for x, y, z in ward.blocks:
        lo, hi = limits.get((x, z), (y, y))
        limits[x, z] = min(lo, y), max(hi, y)
    for (x, z), (low, high) in limits.items():
        bottom, top = survey.bounds(x, z)
        if low < bottom + 3 or high > top - 4:
            raise ValueError(('canal ward rock cover', (x, z), (low, high), (bottom, top)))
    c.blocks.update(ward.blocks)
    c.residents.extend(ward.residents)
