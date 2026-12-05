"""Stoneanvil civic buildings. Coordinates name the centre of a carved chamber's floor.

The front of each building is south (+Z). Galleries, stairs, stalls and workbenches
are ordinary Minecraft blocks. Each design leaves a clear pedestrian approach.
"""
from math import sqrt


def _local(city, x, floor, z):
    def put(u, v, w, state):
        city.put(x + u, floor + v, z + w, state)
    return put


def _arch(put, w, span, spring, rise, shaft, trim):
    """Rib seen in elevation. Cornices and voussoirs follow the arch intrados."""
    for side in (-1, 1):
        for h in range(1, spring + 1):
            put(side * span, h, w, shaft)
            if h in (1, spring):
                put(side * (span - 1), h, w, trim)
        previous = spring
        for u in range(span - 1, -1, -1):
            crown = spring + round(rise * sqrt(1 - (u / span) ** 2))
            for h in range(previous, crown + 1):
                put(side * u, h, w, trim if u in (0, span - 1) else shaft)
            previous = crown


def _pendant(put, u, ceiling, w, drop=2):
    for i in range(1, drop):
        put(u, ceiling - i, w, 'chain[axis=y]')
    put(u, ceiling - drop, w, 'lantern[hanging=true]')


def council_hall(city, x, floor, z):
    """27 × 31, highest stone at +15. Approach (0,+1,+14), dais (0,+4,-8).

    Two outer stairways reach the side galleries from the main floor. The lower
    assembly benches and the sovereign's seat overlook the same central aisle.
    """
    put = _local(city, x, floor, z)
    for w in range(-14, 16):
        for u in range(-12, 13):
            border = abs(u) == 4 or (abs(u) > 4 and w in (-11, 0, 10))
            stone = 'polished_basalt[axis=y]' if border else 'polished_andesite'
            if abs(u) < 4:
                stone = 'polished_deepslate' if (abs(u) == 3 or w % 5 == 0) else 'deepslate_tiles'
            put(u, 0, w, stone)
    # A low, shallow staircase across the whole dais gives a clear view of the throne.
    for w in range(-14, -3):
        height = min(3, -3 - w)
        for u in range(-7, 8):
            for h in range(1, height + 1):
                stone = 'deepslate_bricks'
                if h == height:
                    stone = 'polished_blackstone' if w < -6 else 'polished_blackstone_brick_stairs[facing=north]'
                put(u, h, w, stone)
    for w in (-9, 0, 9):
        _arch(put, w, 9, 8, 6, 'deepslate_bricks', 'chiseled_polished_blackstone')
        put(0, 15, w, 'waxed_cut_copper')
        for side in (-1, 1):
            for h in range(2, 8):
                put(side * 9, h, w + 1, 'polished_basalt[axis=y]')
            put(side * 8, 8, w + 1, 'waxed_exposed_cut_copper')
            _pendant(put, side * 8, 8, w + 1)
    for side in (-1, 1):
        # The balconies taper into the pair of northbound stairs at the entrance.
        for w in range(-12, 15):
            h = max(0, min(5, 14 - w))
            if not h:
                continue
            for u in range(10, 14):
                surface = 'polished_blackstone_brick_stairs[facing=north]' if w >= 9 else 'deepslate_tiles'
                put(side * u, h, w, surface)
                if w >= 9 or w in (-12, -9, 0):
                    for low in range(1, h):
                        put(side * u, low, w, 'deepslate_bricks')
            if w < 8:
                put(side * 10, h + 1, w, 'polished_blackstone_brick_slab[type=bottom]')
                if w % 5 == 0:
                    put(side * 10, h + 1, w, 'chiseled_polished_blackstone')
                    put(side * 10, h + 2, w, 'lantern')
        # Six rows of clan seats face across the speaking floor.
        facing = 'east' if side > 0 else 'west'
        for w in (-2, 2, 5):
            for seat_z in (w, w + 1):
                put(side * 6, 1, seat_z, f'dark_oak_stairs[facing={facing}]')
                put(side * 7, 1, seat_z, 'stripped_dark_oak_log[axis=z]')
        # Each woven standard carries a copper-coloured anvil on a separate field.
        for h in range(4, 13):
            put(side * 6, h, -14, 'polished_basalt[axis=y]')
        for u in range(-2, 3):
            put(side * 6 + u, 12, -13, 'waxed_exposed_cut_copper')
            for row in range(6):
                if row == 5 and abs(u) == 2:
                    continue
                emblem = (row == 1 and u in (-2, -1, 0, 1)) or (row in (2, 3) and u == 0) or (row == 4 and abs(u) < 2)
                cloth = 'cyan_wool' if side < 0 else 'red_wool'
                put(side * 6 + u, 11 - row, -13, 'yellow_terracotta' if emblem else cloth)
    # Backstone and canted crown taper to a copper keystone above the sovereign.
    for u in range(-3, 4):
        height = 13 - 2 * abs(u)
        for h in range(4, height + 1):
            state = 'polished_basalt[axis=y]' if abs(u) % 2 else 'chiseled_deepslate'
            put(u, h, -13, 'waxed_cut_copper' if h == height else state)
    for u in range(-1, 2):
        put(u, 4, -11, 'polished_blackstone')
        put(u, 5, -11, 'red_wool' if not u else 'waxed_exposed_cut_copper_slab[type=bottom]')
        put(u, 5, -12, 'red_wool')
        put(u, 6, -12, 'red_wool' if not u else 'polished_blackstone_brick_slab[type=bottom]')
    for u in (-3, 3):
        put(u, 4, -9, 'chiseled_polished_blackstone')
        put(u, 5, -9, 'ochre_froglight[axis=y]')
        put(u, 6, -9, 'waxed_exposed_cut_copper_slab[type=bottom]')


def great_foundry(city, x, floor, z):
    """29 × 27, height +14. Entry (0,+1,+12), furnace viewing line (0,+1,-3)."""
    put = _local(city, x, floor, z)
    for w in range(-12, 14):
        for u in range(-14, 15):
            if abs(u) > 10 and abs(w) > 9:
                continue
            state = 'deepslate_tiles' if abs(u) < 5 else 'polished_andesite'
            if abs(u) == 5:
                state = 'waxed_exposed_cut_copper'
            put(u, 0, w, state)
    # Broad clinker shell, tapered shoulder and narrow flue, with copper hoops.
    for h in range(1, 15):
        width = 5 if h < 7 else max(2, 5 - (h - 6) // 2)
        for u in range(-width, width + 1):
            for dw in range(-width, width + 1):
                if abs(u) + abs(dw) > width * 2 - 2:
                    continue
                w = -8 + dw
                if w < -13 or w >= -3:
                    continue
                if h in (2, 6, 11, 14):
                    state = 'waxed_exposed_cut_copper'
                else:
                    state = 'deepslate_bricks' if (abs(u) + dw + h) % 5 else 'cracked_deepslate_bricks'
                put(u, h, w, state)
    for u in range(-3, 4):
        top = 5 if abs(u) < 2 else 4 if abs(u) == 2 else 3
        for h in range(1, top + 1):
            state = 'shroomlight' if h < top else 'magma_block'
            put(u, h, -5, state)
            put(u, h, -4, 'orange_stained_glass' if abs(u) % 2 else 'iron_bars[east=true,west=true]')
    for u in (-5, 5):
        for w in range(-11, -4):
            put(u, 2, w, 'waxed_cut_copper')
        for h in range(1, 8):
            put(u, h, -5, 'polished_basalt[axis=y]')
        put(u, 8, -5, 'waxed_cut_copper')
    # Three hoist frames share a gantry; they support a real rail receiving line.
    for w in (-8, 0, 8):
        for u in (-13, -6):
            for h in range(1, 7):
                put(u, h, w, 'polished_basalt[axis=y]' if h < 6 else 'waxed_exposed_cut_copper')
        for u in range(-13, -5):
            put(u, 7, w, 'stripped_dark_oak_log[axis=x]')
        _pendant(put, -7, 7, w)
        put(-11, 6, w, 'chain[axis=y]')
        put(-11, 5, w, 'grindstone[face=ceiling,facing=north]')
    for w in range(-8, 11):
        put(-10, 0, w, 'stripped_dark_oak_log[axis=x]')
        put(-10, 1, w, 'rail[shape=north_south]')
        put(-13, 7, w, 'stripped_dark_oak_log[axis=z]')
    for w in (-9, 11):
        put(-10, 1, w, 'waxed_cut_copper')
    for u, w in ((-12, 4), (-12, 5), (-11, -5), (-12, -5)):
        put(u, 1, w, 'raw_iron_block' if w < 0 else 'coal_block')
    # Quenching trough is contained and recessed into masonry. Its centre is
    # a solid blue-glass cover over a lamp, so no running fluid reaches the aisle.
    for w in range(-6, 5):
        for u in range(8, 13):
            edge = u in (8, 12) or w in (-6, 4)
            put(u, 0, w, 'deepslate_bricks' if edge else 'sea_lantern')
            put(u, 1, w, 'waxed_weathered_cut_copper_slab[type=bottom]' if edge else 'cyan_stained_glass')
    for u, w, prop in ((7, 8, 'anvil[facing=west]'), (10, 8, 'smithing_table'), (12, 8, 'blast_furnace[facing=north,lit=true]')):
        put(u, 1, w, prop)
    for u in (-4, 4):
        for w in range(0, 13, 4):
            put(u, 0, w, 'ochre_froglight[axis=y]')
            put(u, 1, w, 'dark_oak_trapdoor[half=bottom,open=false]')


def market_street(city, x, floor, z, *, guild=False):
    """27 × 29, height +10. Pedestrian through-route between (0,+1,±14).

    The guild version seats a communal mess under the side awnings. The public
    version has four open trade counters differentiated by their actual goods.
    """
    put = _local(city, x, floor, z)
    for w in range(-14, 15):
        for u in range(-12, 13):
            state = 'tuff' if abs(u) > 4 else 'stone_bricks'
            if abs(u) == 4 or (w in (-10, 0, 10) and abs(u) <= 4):
                state = 'polished_andesite'
            put(u, 0, w, state)
    for w in (-12, 0, 12):
        _arch(put, w, 5, 4, 4, 'stone_bricks', 'chiseled_stone_bricks')
        put(0, 9, w, 'waxed_weathered_cut_copper')
        _pendant(put, 0, 8, w)
    fabrics = ('cyan_wool', 'brown_wool', 'red_wool', 'green_wool')
    wares = ('smithing_table', 'barrel', 'loom', 'stonecutter[facing=west]')
    for bay, (side, w) in enumerate(((-1, -6), (1, -6), (-1, 6), (1, 6))):
        for edge in (-3, 3):
            for u in (6, 12):
                for h in range(1, 5):
                    put(side * u, h, w + edge, 'stripped_spruce_log[axis=y]')
        for offset in range(-3, 4):
            for u in range(6, 13):
                h = 5 if u < 8 or u > 11 else 6
                cloth = 'light_gray_wool' if (offset + 3) % 3 == 0 else fabrics[bay]
                put(side * u, h, w + offset, 'dark_oak_planks' if guild else cloth)
            put(side * 6, 4, w + offset, 'dark_oak_slab[type=top]')
        _pendant(put, side * 9, 6, w, 1)
        if guild:
            for offset in range(-1, 2):
                put(side * 9, 1, w + offset, 'dark_oak_planks')
                put(side * 9, 2, w + offset, 'spruce_slab[type=bottom]')
                for u in (7, 11):
                    facing = 'west' if side * (u - 9) < 0 else 'east'
                    put(side * u, 1, w + offset, f'spruce_stairs[facing={facing}]')
            put(side * 12, 1, w, 'barrel')
            put(side * 12, 2, w, 'lantern')
        else:
            for offset in (-2, -1, 0):
                put(side * 7, 1, w + offset, 'stripped_dark_oak_log[axis=z]')
                put(side * 7, 2, w + offset, 'spruce_slab[type=bottom]')
            put(side * 11, 1, w + 1, wares[bay])
            put(side * 12, 1, w - 1, 'barrel')
            put(side * 11, 1, w - 2, ('copper_block', 'hay_block', 'blue_wool', 'raw_iron_block')[bay])
