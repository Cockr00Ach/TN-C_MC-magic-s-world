package com.tnc.tnc.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import software.bernie.geckolib.model.GeoModel;

/** The two companion rigs share six independent roots and one rigid bone per limb. */
public final class StoryMeditationPose {
    private StoryMeditationPose(){}
    private static final String[] ROOTS={"body","head","armLeft","armRight","legLeft","legRight"};
    public static boolean pose(GeoModel<?> model,LivingEntity actor,float partial){
        if(!(actor.getVehicle() instanceof ArmorStand stand) || !stand.isInvisible() || !stand.isMarker())return false;
        float breathe=(float)Math.sin((actor.tickCount+partial)*.085);
        for(String root:ROOTS){
            var bone=model.getAnimationProcessor().getBone(root);
            if(bone==null)continue;
            float side=root.endsWith("Left")?1:-1;
            boolean leg=root.startsWith("leg");
            bone.setPosY(-8.8f+(leg?0:.19f*breathe));
            if(leg){
                bone.setRotX(1.48f);bone.setRotY(-side*.59f);bone.setRotZ(0);
            }else if(root.startsWith("arm")){
                bone.setRotX(.81f+breathe*.025f);bone.setRotY(side*.34f);bone.setRotZ(-side*.14f);
            }else if(root.equals("head")){
                bone.setRotX(-.26f+.035f*breathe);bone.setRotY(0);bone.setRotZ(0);
            }else bone.setRotX(-.07f+.015f*breathe);
        }
        return true;
    }
}
