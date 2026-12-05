package com.tnc.tnc.dungeon.mirror;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/** Shared timing and local-space blocking for the mirror encounter. */
public record MirrorShot(Cue cue, Vec3 subject, Vec3 front, Vec3 center, int count) {
    public enum Cue {
        MAGIC_RISE(42), MAGIC_FALL(37), DUEL_RISE(38), CORE(51);

        public final int ticks;

        Cue(int ticks) {
            this.ticks = ticks;
        }
    }

    public record Frame(Vec3 eye, Vec3 focus) {}

    public static Vec3 facing(Direction direction) {
        return new Vec3(direction.getStepX(),0,direction.getStepZ());
    }

    static Vec3 lineup(BlockPos floor, Direction entrance, int index, int count) {
        Vec3 front = facing(entrance);
        Vec3 side = facing(entrance.getCounterClockWise());
        double offset = (index-(count-1)*.5)*2.25;
        return Vec3.atBottomCenterOf(floor.above()).add(front.scale(4.2-.08*offset*offset)).add(side.scale(offset));
    }

    public Frame frame(double progress, double aspect) {
        double t = ease(progress);
        Vec3 side = new Vec3(front.z,0,-front.x);
        if (cue == Cue.CORE) {
            Vec3 heart = subject.add(front.scale(.89)).add(0,.25,0);
            double uncover = ease((progress-.40)/.43);
            Vec3 focus = subject.add(0,1.33,0).lerp(heart,uncover);
            return new Frame(focus.add(front.scale(6.2-3.95*uncover)).add(side.scale(.62-.44*t))
                    .add(0,.65-.40*t,0),focus);
        }
        if (cue == Cue.MAGIC_FALL) {
            Vec3 focus = subject.add(0,1.06-.76*t,0);
            Vec3 returnLine = center.add(0,.4,0);
            focus = focus.lerp(returnLine,.34*ease((progress-.63)/.37));
            return new Frame(focus.add(front.scale(3.25-.52*t)).add(side.scale(.78-.52*t))
                    .add(0,.48+.5*t,0),focus);
        }
        double group = ((count-1)*1.125+.65)/(.47*Math.max(.6,aspect));
        double distance = Math.max(count==1 ? 3.05 : 4.6,group);
        Vec3 focus = subject.add(0,.96+.14*t,0);
        Vec3 eye = focus.add(front.scale(distance+1.15*(1-t))).add(side.scale(.52-.75*t))
                .add(0,.32+.3*t,0);
        return new Frame(eye,focus);
    }

    private static double ease(double fraction) {
        double t = Math.max(0,Math.min(1,fraction));
        return t*t*(3-2*t);
    }

    CompoundTag save() {
        var tag = new CompoundTag();
        tag.putString("Cue",cue.name());
        put(tag,"Subject",subject);
        put(tag,"Front",front);
        put(tag,"Center",center);
        tag.putInt("Count",count);
        return tag;
    }

    public static MirrorShot read(CompoundTag tag) {
        return new MirrorShot(Cue.valueOf(tag.getString("Cue")),get(tag,"Subject"),get(tag,"Front"),
                get(tag,"Center"),Math.max(1,tag.getInt("Count")));
    }

    private static void put(CompoundTag tag, String key, Vec3 vec) {
        var part = new CompoundTag();
        part.putDouble("X",vec.x);
        part.putDouble("Y",vec.y);
        part.putDouble("Z",vec.z);
        tag.put(key,part);
    }

    private static Vec3 get(CompoundTag tag, String key) {
        var part = tag.getCompound(key);
        return new Vec3(part.getDouble("X"),part.getDouble("Y"),part.getDouble("Z"));
    }
}
