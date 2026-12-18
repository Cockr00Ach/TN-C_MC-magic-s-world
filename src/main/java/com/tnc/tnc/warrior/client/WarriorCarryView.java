package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Low-amplitude wrist movement, pivoted at the binding and phased to actual footfalls. */
final class WarriorCarryView {
    private WarriorCarryView() {}
    private static java.util.UUID owner;
    private static double previous;
    private static float sprint,crouch;

    static void apply(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,
                      WarriorWeaponFamily family,float influence,PoseStack pose) {
        if(influence<=.001f || entity.isUsingItem() || entity.isPassenger() || entity.isSwimming() || entity.isFallFlying())return;
        var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(key==null || !key.getNamespace().equals("tnc"))return;
        var blade=WarriorSwordView.blade(entity,stack,context,left);
        if(blade==null)return;
        float partial=Minecraft.getInstance().getFrameTime();
        double now=WarriorAnimationClient.clock()+partial;
        float dt=(float)(now-previous);
        float gain=!entity.getUUID().equals(owner) || dt<0 || dt>8?1:1-(float)Math.exp(-dt/2.5f);
        owner=entity.getUUID();previous=now;
        sprint=Mth.lerp(gain,sprint,entity.isSprinting()?1:0);
        crouch=Mth.lerp(gain,crouch,entity.isCrouching()?1:0);
        boolean heavy=family==WarriorWeaponFamily.HAMMER || family==WarriorWeaponFamily.GREATSWORD;
        float speed=Math.min(1,entity.walkAnimation.speed(partial));
        float phase=entity.walkAnimation.position(partial)*.6662f;
        float stride=Mth.sin(phase)*speed,breath=Mth.sin((entity.tickCount+partial)*.082f);
        float sign=left?-1:1;
        var g=blade.grip();
        if(entity instanceof net.minecraft.world.entity.player.Player player && stack.is(player.getMainHandItem().getItem())){
            var state=WarriorHandling.get(player);
            if(state!=null){
                var f=state.frame(partial);
                pose.translate(g.x-sign*f.inward(),g.y+f.lift()+.021f*crouch,g.z-f.reach());
                pose.mulPose(Axis.YP.rotationDegrees(sign*f.yaw()));
                pose.mulPose(Axis.XP.rotationDegrees(f.pitch()+4*crouch));
                pose.mulPose(Axis.ZP.rotationDegrees(sign*(f.roll()+state.spin(partial))));
                pose.translate(-g.x,-g.y,-g.z);
                return;
            }
        }
        pose.translate(g.x+sign*(.009f*stride-.025f*sprint)*influence,
                g.y+(.003f*breath-.032f*sprint+.021f*crouch)*influence,g.z+(.038f*sprint-.022f*crouch)*influence);
        pose.mulPose(Axis.XP.rotationDegrees(influence*((heavy?-7:-9)*sprint+4*crouch+.8f*stride)));
        pose.mulPose(Axis.ZP.rotationDegrees(sign*influence*(2*stride+4*sprint-2*crouch)));
        pose.translate(-g.x,-g.y,-g.z);
    }
}
