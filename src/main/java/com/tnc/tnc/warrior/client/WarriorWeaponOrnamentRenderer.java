package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.WarriorWeaponOrnaments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Shares the real weapon mount; neither an arm attachment nor a world particle. */
public final class WarriorWeaponOrnamentRenderer {
    private WarriorWeaponOrnamentRenderer() {}
    private static final int[] FACES={0,3,2,1,4,5,6,7,0,4,7,3,1,2,6,5,0,1,5,4,3,7,6,2};
    private static final float[] SHADE={.73f,.86f,.7f,.86f,.6f,1};
    // Render passes for the same pose share immutable local-space geometry.
    private static String lastId;
    private static double lastTime, lastDraw;
    private static boolean lastActive;
    private static java.util.List<WarriorWeaponOrnaments.Box> geometry;
    private static java.util.List<WarriorWeaponOrnaments.Box> boxes(String id,double time,boolean active,double draw) {
        double sample=Math.floor(time*3)/3;
        double pull=Math.floor(Math.min(1,draw)*60)/60;
        if (!id.equals(lastId) || lastTime!=sample || lastActive!=active || lastDraw!=pull) {
            geometry=WarriorWeaponOrnaments.build(id,sample,active,pull);
            lastId=id; lastTime=sample; lastDraw=pull; lastActive=active;
        }
        return geometry;
    }
    public static void render(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,
                              PoseStack pose,MultiBufferSource buffers,int light) {
        if(stack.isEmpty() || entity==null || !(context.firstPerson() || context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND))return;
        var mc=Minecraft.getInstance();if(mc.level==null || mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(entity.position())>1024)return;
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());if(id==null || !id.getNamespace().equals("tnc"))return;
        var active=WarriorAnimationClient.active(entity.getId());
        boolean using=entity.getUseItem()==stack;
        boolean energized=using || active!=null && (active.hold() || active.animation().finisher());
        double ticks=mc.level.getGameTime()+(double)mc.getFrameTime();
        double draw=using?(entity.getTicksUsingItem()+mc.getFrameTime())/20.0:0;
        var boxes=boxes(id.getPath(),ticks,energized,draw);
        var branch=com.tnc.tnc.warrior.WarriorWeaponRanks.branch(stack);
        boolean second=entity instanceof com.tnc.tnc.warrior.WeaponChampionEntity boss
                && boss.getHealth()<=boss.getMaxHealth()*.5f;
        int points=entity==mc.player?TemperingClient.points():second?5000:
                entity instanceof net.minecraft.world.entity.player.Player?WarriorPhantomScales.points(entity.getUUID()):0;
        if(boxes.isEmpty() && !HeldWeaponLight.standalone(id.getPath())
                && (branch==null || points<1000 && active==null
                && com.tnc.tnc.warrior.forge.ForgeSpirit.weapon(stack)==null))return;
        var model=mc.getItemRenderer().getModel(stack,mc.level,entity,entity.getId()+context.ordinal());
        pose.pushPose();
        try {
            model.getTransforms().getTransform(context).apply(left,pose);
            pose.translate(-.5,-.5,-.5);
            // A colour-only translucent trail cannot occlude an item batch flushed later.
            var out=WarriorWeaponOrnamentRenderType.buffer(buffers);
            for(var box:boxes)cube(out,pose,box,1f);
            new HeldWeaponLight(pose,buffers,ticks,energized).draw(id.getPath(),boxes);
            if(branch!=null && stack.getItem()==entity.getMainHandItem().getItem())
                BoundSpirit.render(id,stack,model,pose.last().pose(),WarriorUltimateRadianceRenderType.buffer(buffers),
                        active,ticks,mc.getFrameTime(),context.firstPerson(),points,second);
        } finally {pose.popPose();}
    }
    static void cube(VertexConsumer out,PoseStack pose,WarriorWeaponOrnaments.Box b) {
        cube(out,pose,b,.96f);
    }
    private static void cube(VertexConsumer out,PoseStack pose,WarriorWeaponOrnaments.Box b,float alpha) {
        float x=(float)b.x()/16,y=(float)b.y()/16,z=(float)b.z()/16;
        float X=x+(float)b.w()/16,Y=y+(float)b.h()/16,Z=z+(float)b.d()/16;
        var matrix=pose.last().pose();
        float red=(b.color()>>16&255)/255f, green=(b.color()>>8&255)/255f, blue=(b.color()&255)/255f;
        for (int j=0;j<FACES.length;j++) {
            int i=FACES[j];
            float shade=SHADE[j/4];
            out.vertex(matrix,((i+1)&2)!=0?X:x,(i&2)!=0?Y:y,(i&4)!=0?Z:z)
                    .color(red*shade,green*shade,blue*shade,alpha).endVertex();
        }
    }
}
