"""Accentuate the live TN-C weapon clips for first- and third-person presentation."""
import json
import math
from pathlib import Path


ANIMATIONS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/tnc/animations/entity"

# Lateral/vertical/depth reach, torso yaw and roll, and the point of strongest follow-through.
STYLES = {
    "yue_bronze_jian": (1.30, 1.22, 1.06, 1.17, -11, .49),
    "han_iron_jian": (1.39, 1.08, 1.20, 1.23, 8, .53),
    "willow_leaf_dao": (1.52, 1.44, 1.04, 1.35, -19, .60),
    "ring_pommel_dao": (1.48, 1.24, 1.14, 1.24, 18, .47),
    "crescent_guandao": (1.67, .88, 1.02, 1.38, 14, .66),
    "fangtian_ji": (1.47, 1.28, 1.24, 1.32, -16, .61),
    "red_tassel_spear": (1.14, 1.03, 1.44, 1.11, 6, .51),
    "iron_jian_mace": (1.22, 1.53, 1.10, 1.15, -22, .56),
    "monk_spade": (1.59, 1.28, 1.03, 1.34, 16, .68),
    "qimei_staff": (1.50, 1.42, 1.11, 1.26, 22, .57),
}
# Lead-leg reach and trailing-leg push, in degrees. Named weapons use distinct stances.
FOOTWORK = {
    "yue_bronze_jian": (36, 18),
    "han_iron_jian": (48, 25),
    "willow_leaf_dao": (42, 23),
    "ring_pommel_dao": (35, 29),
    "crescent_guandao": (52, 34),
    "fangtian_ji": (50, 29),
    "red_tassel_spear": (59, 31),
    "iron_jian_mace": (32, 37),
    "monk_spade": (47, 37),
    "qimei_staff": (45, 26),
}
# Finisher slot, forward push or backward push. Runtime owns collision and movement.
STEPS = {
    "yue_bronze_jian": {3: .85, 4: -1.05},
    "han_iron_jian": {3: 1.10, 4: -1.25},
    "willow_leaf_dao": {3: .80, 4: -1.20, 5: 1.05},
    "ring_pommel_dao": {3: .95, 4: -1.05, 5: .75},
    "crescent_guandao": {3: .75, 4: 1.15},
    "fangtian_ji": {3: 1.10, 4: .85},
    "red_tassel_spear": {3: 1.90, 4: 1.35},
    "iron_jian_mace": {3: .65, 4: .80},
    "monk_spade": {3: .85, 4: 1.10},
    "qimei_staff": {3: .75, 4: 1.05},
}
ACTIONS = ("SLASH_LEFT", "SLASH_RIGHT", "SLASH_HORIZONTAL",
           "SLASH_HORIZONTAL_RETURN", "SLOT_0", "SLOT_3", "SLOT_4", "SLOT_5", "SLOT_6")


def accent(clip, style, action, stride, step):
    lateral, vertical, depth, turn, roll, crest = style
    direction = -1 if action in ("SLASH_RIGHT", "SLASH_HORIZONTAL_RETURN") else 1
    duration = clip["animation_length"]
    # Raise the lead foot into the windup, then open both legs into the landing.
    front, rear = stride
    lead = -direction if step < 0 else direction
    for name, bone in clip["bones"].items():
        frames = bone["rotation"]
        start = next(iter(frames.values()))
        for second, values in frames.items():
            t = float(second) / duration
            if not 0 < t < 1:
                continue
            # Keep carry poses stable and preserve the original strike timestamps.
            envelope = math.sin(math.pi * t) ** 2
            follow = envelope * math.exp(-((t - crest) / .21) ** 2)
            x, y, z = values
            if name.endswith("Grip") and name.startswith("view"):
                x += (x - start[0]) * (lateral - 1) * envelope
                y += (y - start[1]) * (vertical - 1) * envelope
                z = min(-.28, z + (z - start[2]) * (depth - 1) * envelope)
            elif name in ("viewAim", "viewFace", "viewOffAim", "viewOffFace",
                          "viewGiantAim", "viewGiantFace", "bladeAim", "bladeNormal"):
                if name.endswith("Aim"):
                    x *= 1 + (lateral - 1) * envelope
                    y *= 1 + (vertical - 1) * envelope
                angle = math.radians(roll * direction * follow)
                x, y = x * math.cos(angle) - y * math.sin(angle), x * math.sin(angle) + y * math.cos(angle)
                length = math.sqrt(x * x + y * y + z * z)
                if length > 1e-5:
                    x, y, z = x / length, y / length, z / length
            elif name == "bone":
                x += (x - start[0]) * (vertical - 1) * envelope
                y += (y - start[1]) * (turn - 1) * envelope
                z += roll * direction * follow * .34
            elif name == "chestTurn":
                y *= 1 + (turn - 1) * envelope
            elif name in ("legLeft", "legRight"):
                side = 1 if name == "legRight" else -1
                lift = envelope * math.exp(-((t - .31) / .15) ** 2)
                planted = front if side == lead else rear
                x += -side * lead * planted * (follow * .85 + lift * .40)
                y += side * turn * follow * 10
                z += side * follow * (8 + 18 * (lateral - 1))
            elif name == "bodyTravel":
                x += direction * follow * (lateral - 1) * 5
                y -= follow * (1.2 + rear * .028)
                z += follow * (1 if step < 0 else -1) * min(2, abs(step))
            else:
                continue
            frames[second] = [round(value, 6) for value in (x, y, z)]
    return clip


def main():
    source = json.loads((ANIMATIONS / "warrior_signatures.json").read_bytes())["animations"]
    clips = {}
    for item, style in STYLES.items():
        for action in ACTIONS:
            name = f"{item}_signature_{action}"
            if name in source:
                slot = int(action[5:]) if action.startswith("SLOT_") else -1
                clips[name] = accent(source[name], style, action, FOOTWORK[item], STEPS[item].get(slot, 0))
    # Keep each clip on its own line so unrelated clips stay out of diffs.
    rows = [f"  {json.dumps(name)}: {json.dumps(clip, separators=(',', ':'), allow_nan=False)}"
            for name, clip in clips.items()]
    middle = len(rows) // 2
    for suffix, group in [("", rows[:middle]), ("_2", rows[middle:])]:
        output = '{"format_version":"1.8.0","animations":{\n' + ",\n".join(group) + "\n}}\n"
        (ANIMATIONS / f"warrior_wushu_motion{suffix}.json").write_bytes(output.encode("utf-8"))
    steps_file = ANIMATIONS.parents[1] / "warrior/wushu_steps.json"
    steps_file.write_bytes((json.dumps(STEPS, indent=2) + "\n").encode("utf-8"))
    print(f"Generated {len(clips)} live animation clips for {len(STYLES)} weapons")


if __name__ == "__main__":
    main()
