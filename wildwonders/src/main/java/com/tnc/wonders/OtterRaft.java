package com.tnc.wonders;

import com.tnc.tnc.life.pasture.PastureAnimal;
import net.minecraft.world.effect.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.*;

final class OtterRaft extends MobEffect {
    static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,"tncwonders");
    static final RegistryObject<MobEffect> FLOAT=EFFECTS.register("paired_float",OtterRaft::new);
    private OtterRaft(){super(MobEffectCategory.NEUTRAL,0x96dbed);}
    static boolean free(PastureAnimal m){
        return m.isAlive()&&m.owner()==null&&!m.hasHome()&&!m.isPassenger()&&!m.isVehicle()
            &&!m.isLeashed()&&m.hurtTime==0&&m.isInWater()&&!m.isUnderWater()
            &&!m.level().getFluidState(m.blockPosition().above()).is(FluidTags.WATER);
    }
    static void tick(ServerLevel w,PastureAnimal m){
        long now=w.getGameTime();
        if(now%4!=0||!free(m))return;
        var data=m.getPersistentData();
        if(data.getLong("RaftEnd")<=now){
            if(now<data.getLong("RaftNext")||now%20!=0||w.getNearestPlayer(m,40)==null)return;
            var mate=w.getEntitiesOfClass(PastureAnimal.class,m.getBoundingBox().inflate(4,1,4),
                o->o!=m&&o.getType()==m.getType()&&free(o)&&o.getPersistentData().getLong("RaftNext")<=now&&m.hasLineOfSight(o))
                .stream().min(java.util.Comparator.comparingDouble(o->m.distanceToSqr(o))).orElse(null);
            if(mate==null)return;
            for(var o:new PastureAnimal[]{m,mate}){
                var n=o.getPersistentData();n.putUUID("RaftMate",(o==m?mate:m).getUUID());
                n.putLong("RaftEnd",now+220);n.putLong("RaftNext",now+420);
            }
        }
        if(!data.hasUUID("RaftMate")||!(w.getEntity(data.getUUID("RaftMate")) instanceof PastureAnimal b)
            ||!free(b)||!b.getPersistentData().hasUUID("RaftMate")||!m.getUUID().equals(b.getPersistentData().getUUID("RaftMate"))
            ||m.distanceToSqr(b)>25||!m.hasLineOfSight(b))return;
        Vec3 delta=b.position().subtract(m.position()).multiply(1,0,1);
        double gap=delta.length(),target=m.getBbWidth()+.04;
        m.getNavigation().stop();
        Vec3 v=delta.normalize().scale(Math.max(-.03,Math.min(.065,(gap-target)*.12)));
        m.setDeltaMovement(v.x,m.getDeltaMovement().y,v.z);
        if(gap>target+.23)return;
        float yaw=(float)Math.toDegrees(Math.atan2(delta.z,delta.x))+(m.getUUID().compareTo(b.getUUID())<0?0:180);
        m.setYRot(yaw);m.setYBodyRot(yaw);m.setYHeadRot(yaw);
        m.addEffect(new MobEffectInstance(FLOAT.get(),9,0,false,false,false));
    }
}
