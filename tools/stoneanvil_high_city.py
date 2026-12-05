"""Northern crown of Stoneanvil. All positions are in the original island template."""
import math

from stoneanvil_settlements import AIR, ROLES, Settlement


# Feet, not the block underfoot. The first point is inside the old council chamber.
HIGH_LANDMARKS = [
    (-241, 191, -201), (-260, 219, -219), (-293, 238, -226), (-301, 238, -227),
    (-284, 255, -246), (-269, 251, -242), (-258, 262, -258),
    (-228, 260, -230), (-228, 263, -256), (-207, 255, -230),
]


def street(city, points, width=2, headroom=5):
    """Build level intersections and real stair treads, with one elevation per row."""
    city.passage(points, width, headroom, 'open')
    for start, end in zip(points, points[1:]):
        ax, ay, az = start
        bx, by, bz = end
        if by == ay:
            continue
        if by < ay:
            ax, ay, az, bx, by, bz = bx, by, bz, ax, ay, az
        dx = (bx > ax) - (bx < ax)
        dz = (bz > az) - (bz < az)
        if dx and dz:
            raise ValueError(('stairs must be axial', start, end))
        length = max(abs(bx-ax), abs(bz-az))
        facing = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[dx, dz]
        prev = ay
        for i in range(1, length+1):
            y = round(ay+(by-ay)*i/length)
            if y == prev:
                continue
            # Half step at the upper cell. The stone behind each stair remains solid.
            for side in range(1-width, width):
                city.put(ax+dx*i+dz*side, y, az+dz*i+dx*side,
                         f'polished_andesite_stairs[facing={facing},half=bottom]')
            prev = y


def northern_vault(city):
    """A rock lens in the crown ridge; deepest at the long, inhabited western nave."""
    for dx in range(-50, 51):
        for dz in range(-20, 21):
            radial = (dx/50)**2+(dz/20)**2
            if radial >= 1:
                continue
            height = math.sqrt(1-radial)
            x, z = -250+dx, -245+dz
            floor = max(249, 265-round(23*height))
            top = 265+round(24*height+height*math.sin(dx*.21+dz*.11))-max(0,(dz-12)//2)
            for y in range(floor+1, top):
                city.put(x, y, z, AIR)
            if abs(dz) < 10 and floor <= 251:
                city.put(x, floor, z, 'tuff' if (dx//7+dz//4)%5 else 'andesite')
            if (dx*19+dz*31)%61 == 0 and height > .3:
                city.put(x, top-1, z, 'glow_lichen[up=true]')

    # The nave has three limestone ribs with slender copper collars. Their feet
    # stand outside the streets; partial traces of the natural roof show between them.
    for x in (-277, -259, -242):
        for z in range(-262, -228):
            t = max(0., 1-((x+250)/50)**2-((z+245)/20)**2)
            if t == 0:
                continue
            ceiling = 264+round(24*math.sqrt(t)+math.sqrt(t)*math.sin((x+250)*.21+(z+245)*.11))-max(0,(z+245-12)//2)
            for offset in (-1, 0, 1):
                city.put(x+offset, ceiling, z, 'calcite' if offset == 0 else 'tuff')
            if z in (-255, -237):
                city.put(x, ceiling-1, z, 'waxed_cut_copper')
                city.put(x, ceiling-2, z, 'chain')
                city.put(x, ceiling-3, z, 'lantern[hanging=true]')


def colonnade(city, x1, x2, y, z):
    """Arched retaining façade below a cliffside footway, visible across the hall."""
    for x in range(x1, x2+1):
        bay = (x-x1)%10
        arch = y-7+round(5*math.sqrt(max(0, 1-((bay-5)/5)**2)))
        for yy in range(249, y):
            if bay in (0, 1) or yy >= arch:
                state = 'stone_bricks' if yy == arch else 'deepslate_bricks'
                city.put(x, yy, z, state)
        city.put(x, y, z, 'polished_andesite')
        if bay == 0:
            city.put(x, y+1, z, 'chiseled_deepslate')
            city.put(x, y+2, z, 'lantern')


def foundations(city, x, y, z, rx, rz, base):
    for xx in range(x-rx, x+rx+1):
        for zz in range(z-rz, z+rz+1):
            for yy in range(base, y):
                city.put(xx, yy, zz, 'deepslate_bricks' if yy in (base, y-1) else 'tuff')
            city.put(xx, y, zz, 'polished_andesite' if abs(xx-x)==rx or abs(zz-z)==rz else 'stone_bricks')


def upper_wards(city):
    # The low court remains accessible underneath the residential gallery.
    street(city, [(-284,254,-246),(-282,254,-246),(-273,250,-246),(-269,250,-246),
                  (-269,250,-242),(-249,250,-242)], 2)
    for x in range(-275,-248):
        for z in (-239,-238,-237):
            city.put(x,249,z,'prismarine_bricks')
            city.put(x,250,z,'water[level=0]' if z == -238 else 'polished_andesite')
        if (x+275)%6==0:
            city.put(x,249,-238,'sea_lantern')
    for x in (-276,-263,-250):
        for side in (-1,1):
            z=-238+2*side
            city.put(x,250,z,'polished_deepslate')
            city.put(x,251,z,'chiseled_stone_bricks')
            city.put(x,252,z,'lightning_rod[facing=up]')
    for z in (-239,-238,-237):
        city.put(-276,250,z,'polished_andesite')
        city.put(-248,250,z,'polished_andesite')

    # The higher road can be followed around either side of the great hall.
    street(city,[(-284,254,-246),(-284,254,-255),(-284,254,-258),(-269,261,-258),
                 (-237,261,-258)],2)
    street(city,[(-284,254,-246),(-284,254,-231),(-251,254,-231),
                 (-238,259,-231),(-228,259,-231)],2)
    street(city,[(-228,259,-231),(-223,259,-231),(-212,254,-231),(-207,254,-231)],2)
    colonnade(city,-269,-238,261,-255)
    colonnade(city,-279,-252,254,-234)
    for idx,x in enumerate((-269,-259,-248)):
        city.house(x,261,-261,0,ROLES[idx])
    for idx,x in enumerate((-277,-265,-251,-207)):
        city.house(x,254,-228,2,ROLES[(3+idx)%6])


def council_precinct(city):
    from stoneanvil_capital_architecture import council_hall
    # The court fronts south. From the western overlook, its side and entrance
    # are visible together beyond the sunken nave.
    x,y,z=-228,259,-248
    foundations(city,x,y,z,14,16,254)
    for xx in range(x-14,x+15):
        for zz in range(z-16,z+17):
            for yy in range(y+1,y+19):
                city.put(xx,yy,zz,AIR)
    council_hall(city,x,y,z)
    street(city,[(x,259,-229),(x,259,-235)],2)


def hoist_overlook(city):
    """A loaded ore cradle, visible below one switchback and above the next."""
    for x in range(-305,-295):
        for z in range(-239,-226):
            for y in range(222,256):
                city.put(x,y,z,AIR)
            city.put(x,221,z,'cobbled_deepslate')
    for x in (-304,-297):
        for z in (-238,-229):
            for y in range(222,256):
                city.put(x,y,z,'polished_basalt[axis=y]' if (y-221)%7 else 'waxed_cut_copper')
    for z in (-237,-232):
        for x in range(-304,-296):
            city.put(x,255,z,'stripped_spruce_log[axis=x]')
            if x in (-303,-298):
                for y in range(232,255):
                    city.put(x,y,z,'chain[axis=y]')
    for x in range(-303,-297):
        for z in range(-237,-231):
            city.put(x,231,z,'dark_oak_planks')
            if (x in (-303,-298) or z in (-237,-232)) and (x,z)!=(-303,-234):
                city.put(x,232,z,'spruce_fence')
            if x in (-301,-300) and z in (-235,-234):
                city.put(x,232,z,'deepslate_copper_ore' if z==-234 else 'raw_iron_block')
    street(city,[(-293,237,-226),(-302,237,-226)],2)
    for x in range(-304,-295):
        city.put(x,237,-229,'polished_andesite')
        city.put(x,238,-229,'deepslate_brick_wall')
    for x in (-304,-296):
        city.put(x,239,-229,'lantern')
    # Windows beside the next flight reveal the suspension ropes at eye level.
    for z in range(-238,-230):
        tread = 237+(-z-229)
        for x in (-296,-295):
            for dy in range(2,5):
                city.put(x,tread+dy,z,AIR)
            city.put(x,tread+1,z,'waxed_cut_copper')


def ascent(city):
    # The middle turn becomes a level, inhabited landing with a second view of
    # the stairs. Its outer lamps mark both entrances from a distance.
    for x in range(-274,-240):
        for z in range(-222,-213):
            city.put(x,218,z,'stone_bricks' if z in (-222,-214) else 'andesite')
            for y in range(219,226):
                city.put(x,y,z,AIR)
    for i,x in enumerate((-269,-257,-245)):
        city.house(x,218,-222,0,ROLES[(i+4)%6])
    street(city,[(-259,218,-215),(-259,218,-219),(-272,218,-219)],2)
    for x in (-272,-263,-251,-241):
        city.pier(x,219,-213,3)
        city.put(x,224,-213,'stripped_spruce_log[axis=x]')
    hoist_overlook(city)
    street(city,[(-241,190,-201),(-225,190,-201),(-225,190,-203),(-225,200,-213),
                 (-225,200,-215),(-228,200,-215),(-254,218,-215),(-270,218,-215),
                 (-275,222,-215),(-278,222,-215),(-278,222,-217),(-278,228,-223),
                 (-278,228,-226),(-281,228,-226),(-290,237,-226),(-293,237,-226),
                 (-293,237,-229),(-293,251,-243),(-293,251,-246),(-289,251,-246),
                 (-285,254,-246),(-284,254,-246)],2)
    # Each landing has a local landmark, instead of a long sequence of blind bends.
    for x,y,z in ((-225,194,-207),(-238,207,-215),(-278,222,-216),(-293,237,-226),(-293,245,-237)):
        city.put(x,y+5,z,'waxed_cut_copper')
        city.put(x,y+4,z,'chain')
        city.put(x,y+3,z,'lantern[hanging=true]')


def add_high_city(city,survey):
    high = Settlement(149503)
    northern_vault(high)
    upper_wards(high)
    council_precinct(high)
    ascent(high)

    # Guard every occupied column against both the outside air under the island
    # and the surface above. Rooms, houses and even roofs obey the same cover test.
    spans = {}
    for x,y,z in high.blocks:
        bounds = spans.get((x,z))
        if bounds is None:
            spans[x,z] = [y,y]
        else:
            bounds[0] = min(y,bounds[0])
            bounds[1] = max(y,bounds[1])
    for (x,z),(low,top) in spans.items():
        bottom,roof = survey.bounds(x,z)
        if low < bottom+5 or top > roof-5:
            raise ValueError(('upper city breached geological cover',x,z,low,top,bottom,roof))
    city.blocks.update(high.blocks)
    city.residents.extend(high.residents)
    city.signs.update(high.signs)
