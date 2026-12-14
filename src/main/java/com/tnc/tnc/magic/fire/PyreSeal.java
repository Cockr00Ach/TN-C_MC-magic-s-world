package com.tnc.tnc.magic.fire;
import com.tnc.tnc.magic.TNMagicCircleEntity;
import com.tnc.tnc.magic.TNOrbEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class PyreSeal {
    public static final int SKY=15,GROUND=16,PALM=17;
    public static TNMagicCircleEntity create(ServerLevel level,Vec3 at,int style,int duration){
        var seal=TNOrbEntities.MAGIC_CIRCLE.get().create(level);
        if(seal==null)return null;
        seal.configure(style==SKY?22:style==GROUND?24:12,duration,style);
        seal.setPos(at);
        return level.addFreshEntity(seal)?seal:null;
    }
    // Keep damage, pull and release timings unchanged. T5 opens its fingers over the remaining display time.
    public static float releasePhase(int rank,int tick,int burst){
        if(rank!=5)return tick+62-burst;
        if(tick>=160)return TNFlameHandEntity.LIFE;
        if(tick>=135)return 68+(tick-135)*8f/25f;
        return 62+(tick-burst)*6f/(135-burst);
    }
    private PyreSeal(){}
}
