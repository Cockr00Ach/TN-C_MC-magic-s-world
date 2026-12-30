"""Offline geometry checks for the generated settlement templates."""
import math
import unittest

from build_tribe_structures import compound, block_variant, palette, props


class SettlementLayoutTest(unittest.TestCase):
    def test_footprint_and_entrances(self):
        layouts = [
            ((-35, 0, -30), (23, 18, 30), (-9, 1, -16)),
            ((-29, 0, -25), (29, 17, 22), (0, 2, -11)),
            ((-30, 0, -24), (30, 28, 21), (0, 1, -24)),
        ]
        for i, (low, high, (x, y, z)) in enumerate(layouts):
            v = compound(i).v
            self.assertEqual(tuple(map(min, zip(*v))), low)
            self.assertEqual(tuple(map(max, zip(*v))), high)
            self.assertNotIn((x, y, z), v)
            self.assertNotIn((x, y+1, z), v)

    def test_khan_and_archery(self):
        v = compound(0).v
        self.assertEqual(v[-9, 1, 14], 'rug_wine')
        for x in range(2, 10):
            for z in (-4, -3):
                for y in range(1, 4):
                    self.assertNotIn((x, y, z), v)
        for shot, z in enumerate(range(-12, 13, 6)):
            for y in range(1, 7):
                for offset in range(-2, 3):
                    d = abs(offset)+abs(y-4)
                    if y == 1:
                        expected = 'hay' if offset else 'log'
                    else:
                        expected = ['target', 'cloth', 'ochre', 'red', None][d]
                    self.assertEqual(v.get((20, y, z+offset)), expected)
            sx = 20.5-(8+3*shot)
            for sy, sz in [(2.62, z+.5), (2.96, z-1.5)]:
                for i in range(160):
                    a = i / 160
                    cell = (math.floor(sx+(20-sx)*a), math.floor(sy+(4.5-sy)*a),
                            math.floor(sz+(.5+z-sz)*a))
                    self.assertIsNone(v.get(cell), cell)

    def test_canopy_access_and_patrol(self):
        v = compound(2).v
        previous = 0
        for z in range(-24, 7):
            top = max(y for y in range(13) if (0, y, z) in v)
            self.assertLessEqual(abs(top-previous), 1)
            previous = top
            for y in range(top+1, top+4):
                self.assertNotIn((0, y, z), v)
        route = [(x, 6) for x in range(-24, 25)]
        route.extend((side, z) for side in (-24, 24) for z in range(-3, 7))
        for x, z in route:
            self.assertIn((x, 12, z), v)
            for y in range(13, 16):
                self.assertNotIn((x, y, z), v)

    def test_fences_use_vanilla_connected_states_with_real_footings(self):
        v = compound(2).v
        rails = [p for p, c in v.items() if c == 'rail']
        self.assertGreater(len(rails), 100)
        for x, y, z in rails:
            k = block_variant(v, (x, y, z))
            self.assertEqual(palette[k], 'spruce_fence')
            self.assertIn((x, y-1, z), v)
            self.assertIn('true', props[k].values())
            for name, dx, dz, back in [('east', 1, 0, 'west'), ('south', 0, 1, 'north')]:
                other = x+dx, y, z+dz
                if v.get(other) == 'rail':
                    self.assertEqual(props[k][name], 'true')
                    self.assertEqual(props[block_variant(v, other)][back], 'true')

    def test_elevated_storage_has_deck_beams_and_access(self):
        v = compound(2).v
        for (x, y, z), c in v.items():
            if y > 1 and c in ('books', 'cartography', 'barrel', 'lantern', 'lectern', 'low_table'):
                self.assertIn((x, y-1, z), v, (x, y, z, c))
        for y in range(1, 9):
            self.assertEqual(v[0, y, 8], 'ladder')
            self.assertEqual(v[0, y, 7], 'log')
        self.assertEqual(v[0, 9, 17], 'rail')
        for z in range(9, 17):
            self.assertIn((0, 8, z), v)
            for y in (9, 10):
                self.assertNotIn((0, y, z), v)
        for side in (-1, 1):
            for x in (17, 25, 19, 27):
                for z in ((10, 17) if x in (17, 25) else (-17, -11)):
                    self.assertTrue(all((x*side, y, z) in v for y in range(13)))
            for x in range(23, 26):
                self.assertIn((side*x, 12, 8), v)
                self.assertNotIn((side*x, 13, 8), v)

    def test_nursery_search_points(self):
        v = compound(1).v
        for cell in [(-12, 6, 3), (15, 9, -11), (10, 6, 14)]:
            self.assertNotIn(cell, v)


if __name__ == '__main__':
    unittest.main()
