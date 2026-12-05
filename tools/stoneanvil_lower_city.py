"""The continuous nave, exchange and cliff street surrounding the old bridge."""
import math

from stoneanvil_capital_architecture import great_foundry, market_street
from stoneanvil_settlements import ROLES


LOW_LANDMARKS = [(-251, 130, -114), (-215, 123, -95), (-291, 164, -146)]


def nave(c, survey, x, floor, z, rx, rz, height):
    """Stop the excavation inside the original island, including its underside."""
    for u in range(-rx, rx + 1):
        for w in range(-rz, rz + 1):
            r2 = (u / rx) ** 2 + (w / rz) ** 2
            if r2 >= 1:
                continue
            xx, zz = x + u, z + w
            bottom, top = survey.bounds(xx, zz)
            vault = min(top - 5, floor + round(height * math.sqrt(1 - r2)))
            if floor < bottom + 5 or vault < floor + 4:
                continue
            stone = 'tuff' if (w + round(2 * math.sin(u / 8))) % 14 < 4 else 'andesite'
            c.put(xx, floor, zz, stone)
            for y in range(floor + 1, vault + 1):
                c.put(xx, y, zz, 'air')


def excavate_lower_city(c, survey):
    # Interlocking vaults open the old south wall into a long inhabited avenue.
    for shape in [(-251, 129, -122, 30, 29, 30), (-211, 122, -94, 27, 22, 27),
                  (-288, 163, -146, 21, 33, 27)]:
        nave(c, survey, *shape)


def waymark(c, x, floor, z, rotation, *lines):
    c.put(x, floor, z, 'chiseled_deepslate')
    p = (x, floor + 1, z)
    c.put(*p, f'spruce_sign[rotation={rotation}]')
    c.signs[p] = lines


def build_lower_city(c, survey):
    market_street(c, -251, 129, -115)
    great_foundry(c, -215, 122, -92)

    # Three arch spans carry the upper cliff street. Retain stone behind the
    # row of houses and expose a scalloped edge to the people on the old bridge.
    for z in range(-168, -121):
        for x in range(-297, -282):
            c.put(x, 163, z, 'polished_andesite' if x != -284 else 'waxed_exposed_cut_copper')
            if x > -287:
                rise = round(4.5 * math.sin(math.pi * ((z + 168) % 12) / 12))
                for y in range(156 + rise, 163):
                    c.put(x, y, z, 'deepslate_bricks' if y > 156 + rise else 'polished_basalt[axis=x]')
        if z not in range(-151, -141):
            c.put(-283, 164, z, 'polished_blackstone_brick_slab[type=bottom]')
            if (z + 168) % 12 == 0:
                c.put(-283, 164, z, 'chiseled_deepslate')
                c.put(-283, 165, z, 'lantern')
    for i, z in enumerate((-165, -154, -143, -132, -121)):
        c.house(-296, 163, z, 3, ROLES[(i + 2) % len(ROLES)])
    # The ascent starts at the end of the original bridge. Two landings and a
    # reverse turn give a view across the lower hall before reaching the shops.
    c.passage([(-269, 142, -148), (-278, 148, -148), (-282, 151, -151),
               (-282, 154, -157), (-286, 157, -161), (-291, 160, -157),
               (-291, 163, -150), (-291, 163, -144)], 2, 5, 'bridge')
    # These streets enter the new buildings from open public ground. Keep all
    # old bedrooms, beds and assigned workshop positions outside the corridors.
    c.passage([(-251, 129, -146), (-243, 129, -141), (-241, 129, -135),
               (-243, 129, -131), (-251, 129, -129)], 2, 5)
    c.passage([(-251, 129, -101), (-248, 128, -97), (-243, 125, -94),
               (-238, 122, -92), (-231, 122, -92)], 2, 5)
    c.passage([(-231, 122, -92), (-224, 122, -90), (-220, 122, -83),
               (-214, 122, -78), (-211, 122, -80)], 2, 5)

    c.put(-223, 123, -90, 'fletching_table')

    # An elevated prospect over the furnace is visible at the end of the
    # exchange. Its buttresses are open below, leaving the ore road passable.
    c.passage([(-238, 129, -115), (-230, 129, -114), (-223, 132, -110),
               (-215, 135, -108), (-209, 135, -105)], 2, 5, 'bridge')
    for x, z, y in [(-230, -114, 129), (-223, -110, 132), (-215, -108, 135)]:
        for h in range(123, y):
            c.put(x, h, z, 'polished_basalt[axis=y]')
    waymark(c, -241, 129, -131, 0, '石砧下城', '南 · 拱廊集市', '东 · 大炉与水渠', '上桥 · 西崖街')
    waymark(c, -289, 163, -142, 8, '西崖长街', '灯下是工匠的家', '下桥回石桥主厅', '')
    waymark(c, -226, 122, -91, 8, '下城炉场', '沿铜轨看大炉', '过水桥至匠人坊', '')
    # A second descent peels off the south balustrade into the market, without
    # sharing the switchback that leads up the western side of the bridge.
    for z in range(-149, -125):
        height = 142 - min(13, max(0, z + 145))
        for x in range(-257, -254):
            for dy in range(1, 5):
                c.put(x, height + dy, z, 'air')
            c.put(x, height - 1, z, 'deepslate_bricks')
            c.put(x, height, z, 'polished_andesite_stairs[facing=north]' if -145 <= z < -132 else 'polished_andesite')\
