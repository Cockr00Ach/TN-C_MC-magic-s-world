"""Offline geometry checks for the generated settlement templates."""
import math
import unittest

from build_tribe_structures import compound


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
        for z in range(-12, 13, 6):
            self.assertEqual(v[20, 4, z], 'target')
            for sx, sy, sz in [(3.5, 2.62, .5), (8.15, 2.96, -2.7)]:
                for i in range(160):
                    a = i / 160
                    cell = (math.floor(sx+(20-sx)*a), math.floor(sy+(4.5-sy)*a),
                            math.floor(sz+(.5+z-sz)*a))
                    self.assertNotIn(cell, v)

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

    def test_nursery_search_points(self):
        v = compound(1).v
        for cell in [(-12, 6, 3), (15, 9, -11), (10, 6, 14)]:
            self.assertNotIn(cell, v)


if __name__ == '__main__':
    unittest.main()
