package com.tnc.tnc.npc.client;

import com.tnc.tnc.npc.DwarfResident;
import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Articulated work hammer for the six resident rigs. Angles below are native ModelPart degrees. */
final class DwarfForgeStroke {
    // Shoulder first, forearm follows, wrist leads the rebound. The last key also closes the loop.
    private record Key(float tick, float shoulder, float elbow, float wrist, float shoulderYaw,
                       float shoulderRoll, float torsoPitch, float torsoYaw, float gaze, float support) {}
    private static final Key[] KEYS = {
            new Key(0,   -50,-70, 15,  7, 2,  5, -3, 18,-42),
            new Key(5,   -79,-82,  6, 13, 2,  2, -6, 15,-50),
            new Key(8,  -109,-79, -3, 16, 0, -4, -7, 10,-53),
            new Key(10, -112,-81, -2, 16, 0, -4, -7, 10,-53),
            new Key(11, -101,-82,  7, 13, 1, -2, -5, 12,-54),
            new Key(12,  -75,-82, 27,  8, 2,  2, -3, 15,-55),
            new Key(13,  -52,-82, 48,  3, 1,  7, -1, 20,-56),
            // Grip mount adds 55 degrees. The physical lower face is horizontal at Y=14 px.
            new Key(14, -37.5222f,-81.2672f,63.7894f, 0,0, 9,0, 23,-56),
            new Key(14.35f,-37.5222f,-81.2672f,63.7894f, 0,0, 9,0, 23,-56),
            new Key(16,  -43,-82, 44,  2, 1,  8, 0, 23,-55),
            new Key(18,  -53,-80, 27,  4, 2,  6,-1, 21,-51),
            new Key(21,  -49,-75, 21,  6, 2,  5,-2, 20,-46),
            new Key(24,  -50,-70, 15,  7, 2,  5,-3, 18,-42)
    };

    // Renderers are shared, so only the transition belongs to the individual, never to a ModelPart.
    private static final class Transition {
        boolean engaged;
        double switchedAt;
        float initial, lastPhase;

        Transition(boolean engaged, double time, float phase) {
            this.engaged = engaged;
            this.switchedAt = time;
            this.initial = engaged ? 1 : 0;
            this.lastPhase = phase;
        }

        float weight(double time) {
            float t = Mth.clamp((float)((time - switchedAt) / (engaged ? 6 : 8)), 0, 1);
            return Mth.lerp(t * t * (3 - 2 * t), initial, engaged ? 1 : 0);
        }
    }

    private final ModelPart elbow, wrist, grip, hammer, sieve;
    private final WeakHashMap<DwarfResident, Transition> states = new WeakHashMap<>();

    private DwarfForgeStroke(ModelPart elbow, ModelPart wrist, ModelPart grip, ModelPart hammer, ModelPart sieve) {
        this.elbow = elbow;
        this.wrist = wrist;
        this.grip = grip;
        this.hammer = hammer;
        this.sieve = sieve;
    }

    static DwarfForgeStroke from(ModelPart shoulder, ModelPart body) {
        if (!shoulder.hasChild("forgeElbowR")) return null;
        ModelPart elbow = shoulder.getChild("forgeElbowR");
        if (!elbow.hasChild("forgeWristR")) return null;
        ModelPart wrist = elbow.getChild("forgeWristR");
        if (!wrist.hasChild("forgeGripR")) return null;
        ModelPart grip = wrist.getChild("forgeGripR");
        if (!grip.hasChild("forgeHammer")) return null;
        return new DwarfForgeStroke(elbow, wrist, grip, grip.getChild("forgeHammer"),
                body.hasChild("forgeSieve") ? body.getChild("forgeSieve") : null);
    }

    boolean holdingHammer() { return hammer.visible; }

    void apply(CavaSmithRenderer.SmithModel model, DwarfResident worker,
               byte stage, float speed, float age, float step) {
        elbow.resetPose();
        wrist.resetPose();
        grip.resetPose();
        boolean shaping = stage == 2 && (worker.getMainHandItem().isEmpty()
                || worker.getMainHandItem().is(WarriorForgeContent.HAMMER));
        boolean planted = shaping && worker.onGround() && !worker.isPassenger() && speed < .18f;
        float partial = Mth.clamp(age - worker.tickCount, 0, 1);
        double time = worker.level().getGameTime() + (double)partial;
        int offset = Math.floorMod(worker.getUUID().hashCode(), 24);
        float phase = (Math.floorMod(worker.level().getGameTime() + offset, 24) + partial) % 24;
        Transition state = states.get(worker);
        if (state == null) {
            state = new Transition(planted, time, phase);
            states.put(worker, state);
        }
        if (state.engaged != planted) {
            state.initial = state.weight(time);
            state.switchedAt = time;
            state.engaged = planted;
        }
        if (planted) state.lastPhase = phase;
        float weight = state.weight(time);
        hammer.visible = shaping || weight > .16f;
        if (sieve != null) sieve.visible = stage == 0 && !hammer.visible;
        if (!shaping && weight <= 0) return;
        if (hammer.visible && model.rightArm.hasChild("workToolRight"))
            model.rightArm.getChild("workToolRight").visible = false;
        if (hammer.visible && model.leftArm.hasChild("workToolLeft"))
            model.leftArm.getChild("workToolLeft").visible = false;
        grip.xRot = 55 * Mth.DEG_TO_RAD;

        int high = 1;
        while (high < KEYS.length-1 && KEYS[high].tick < state.lastPhase) high++;
        Key a = KEYS[high-1], b = KEYS[high];
        float t = Mth.clamp((state.lastPhase-a.tick)/(b.tick-a.tick), 0, 1);
        // Lift clear of the near edge before moving over the table. A direct interpolation
        // from impact to a low arm takes the hammer straight through the solid tabletop.
        float ready = shaping ? 1 : Mth.clamp(weight/.16f, 0, 1);
        model.rightArm.xRot = arm(model.rightArm.xRot, -12+14*step, -57, a.shoulder,b.shoulder,t,weight,ready);
        model.rightArm.yRot = arm(model.rightArm.yRot, 68,43, a.shoulderYaw,b.shoulderYaw,t,weight,ready);
        model.rightArm.zRot = arm(model.rightArm.zRot, 7,3, a.shoulderRoll,b.shoulderRoll,t,weight,ready);
        elbow.xRot = arm(0, -12,-76, a.elbow,b.elbow,t,weight,ready);
        wrist.xRot = arm(0, 14,21, a.wrist,b.wrist,t,weight,ready);
        model.body.xRot = angle(model.body.xRot, a.torsoPitch,b.torsoPitch,t,weight);
        model.body.yRot = angle(model.body.yRot, a.torsoYaw,b.torsoYaw,t,weight);
        model.head.xRot = angle(model.head.xRot, a.gaze,b.gaze,t,weight);
        model.head.yRot = Mth.lerp(weight, model.head.yRot, .13f);
        model.head.zRot *= 1-weight;
        model.leftArm.xRot = angle(model.leftArm.xRot, a.support,b.support,t,weight);
        model.leftArm.zRot = Mth.lerp(weight,model.leftArm.zRot,-.085f);
        model.rightLeg.xRot *= 1-weight;
        model.leftLeg.xRot *= 1-weight;
    }

    private static float angle(float base, float a, float b, float t, float weight) {
        return Mth.lerp(weight, base, Mth.lerp(t,a,b) * Mth.DEG_TO_RAD);
    }

    private static float arm(float rest, float carry, float clear, float a, float b,
                             float t, float weight, float ready) {
        float degrees = weight < .5f ? Mth.lerp(weight*2,carry,clear)
                : Mth.lerp(weight*2-1,clear,Mth.lerp(t,a,b));
        return Mth.lerp(ready,rest,degrees * Mth.DEG_TO_RAD);
    }
}
