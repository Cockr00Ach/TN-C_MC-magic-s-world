package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.warrior.WarriorAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The camera-space hilt and cutting direction are controlled separately, on the actual held model. */
@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class WarriorSwordView {
    record Blade(Vector3f grip,Vector3f axis,Vector3f face,float length,Vector3f secondary,boolean behind,Vector3f crescent) {}
    private record Swing(PoseStack stack,ItemStack item,boolean left,Matrix4f expected,Matrix4f rest,Matrix3f normal) {}
    private static Swing vanilla;
    private WarriorSwordView() {}

    @Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}
        @SubscribeEvent
        public static void client(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
            var mods=net.minecraftforge.fml.ModList.get();
            if(mods.isLoaded("bettercombat") && mods.isLoaded("playeranimator"))
                event.enqueueWork(WarriorCombatAnimationCompat::register);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void beforeHand(RenderHandEvent event) {
        vanilla=null;
        var player=Minecraft.getInstance().player;
        float swing=event.getSwingProgress();
        if(player==null)return;
        var active=WarriorAnimationClient.active(player.getId());
        if(active==null)return;
        boolean guardOrBreak=active.slot()==1 || active.slot()==2;
        boolean usingThisHand=player.isUsingItem() && event.getHand()==player.getUsedItemHand();
        boolean explicit=guardOrBreak || com.tnc.tnc.warrior.WarriorActionCue.of(active.slot())!=null;
        boolean drawToGuard=explicit && usingThisHand && event.getHand()==InteractionHand.MAIN_HAND &&
                com.tnc.tnc.warrior.WarriorWeapons.family(event.getItemStack())==com.tnc.tnc.warrior.WarriorWeaponFamily.BOW;
        if(!drawToGuard && (swing<=0 || player.isUsingItem() && (!guardOrBreak || usingThisHand)))return;
        boolean left=(player.getMainArm()==HumanoidArm.LEFT)==(event.getHand()==InteractionHand.MAIN_HAND);
        int sign=left?-1:1;
        float a=Mth.sin(Mth.sqrt(swing)*Mth.PI);
        float b=Mth.sin(swing*swing*Mth.PI);
        float equipY=-.52f-.6f*event.getEquipProgress();
        var frame=event.getPoseStack().last();
        var rest=new Matrix4f(frame.pose()).translate(sign*.56f,equipY,-.72f);
        if(drawToGuard) {
            // An explicit bow-block or bow-bash replaces the same hand's draw mount.
            vanilla=new Swing(event.getPoseStack(),event.getItemStack(),left,null,rest,new Matrix3f(frame.normal()));
            return;
        }
        var expected=new Matrix4f(frame.pose()).translate(sign*(-.4f*a),.2f*Mth.sin(Mth.sqrt(swing)*Mth.TWO_PI),
                -.2f*Mth.sin(swing*Mth.PI)).translate(sign*.56f,equipY,-.72f)
                .rotateY(sign*(45-20*b)*Mth.DEG_TO_RAD).rotateZ(sign*(-20*a)*Mth.DEG_TO_RAD)
                .rotateX(-80*a*Mth.DEG_TO_RAD).rotateY(sign*(-45)*Mth.DEG_TO_RAD);
        vanilla=new Swing(event.getPoseStack(),event.getItemStack(),left,expected,rest,new Matrix3f(frame.normal()));
    }

    // A different item extension or mod may own the hand. Replace only the known vanilla attack transform.
    static void removeVanillaSwing(ItemStack item,boolean left,PoseStack pose) {
        var s=vanilla;
        if(s==null || s.stack()!=pose || s.item()!=item || left!=s.left())return;
        vanilla=null;
        if(s.expected()!=null && !s.expected().equals(pose.last().pose(),.0005f))return;
        pose.last().pose().set(s.rest());
        pose.last().normal().set(s.normal());
    }

    static Blade blade(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left) {
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(id==null)return null;
        var model=Minecraft.getInstance().getItemRenderer().getModel(stack,entity.level(),entity,entity.getId()+context.ordinal());
        boolean partner=left!=(entity.getMainArm()==HumanoidArm.LEFT);
        var definition=com.tnc.tnc.bronze.BronzeTwinWeapon.active(entity)
                && com.tnc.tnc.bronze.BronzeTwinWeapon.isPair(stack)
                ?WarriorBladeJoint.bronzeHalberd(partner)
                :WarriorModelBlade.find(id).orElseGet(()->WarriorModelBlade.fromBaked(id,model,WarriorBladeJoint.fallbackGrip(id)));
        var display=new PoseStack();
        model.getTransforms().getTransform(context).apply(left,display);
        var matrix=display.last().pose();
        String itemName=context.firstPerson() && "tnc".equals(id.getNamespace()) ? id.getPath() : "";
        Vec3 binding=switch (itemName) {
            case "greatsword" -> pixels(5.36,4.86,8);
            case "bronze_greatsword" -> pixels(8,-1.8,8);
            case "stone_anvil_maul" -> pixels(4.55,4.55,8);
            default -> definition.grip();
        };
        var grip=matrix.transformPosition(point(binding));
        var axis=matrix.transformPosition(point(definition.tip())).sub(grip);
        if(axis.lengthSquared()<1.e-6f)return null;
        float length=axis.length();
        axis.div(length);
        var d=definition.tip().subtract(binding);
        // These scythes run across X as well as Z. Their forged faces share the same XZ plane.
        // Broad-side area centres of the five forged hooks, in authored model pixels.
        Vec3 middle=switch(itemName) {
            case "doom_scythe" -> pixels(-1,.5,15);
            case "field_scythe" -> pixels(.5,.5,14.4);
            case "iron_crescent_scythe" -> pixels(-1,.5,14.5);
            case "white_bone_scythe" -> pixels(-1.1,.5,15);
            case "eclipse_scythe" -> pixels(-1.8,.5,15.2);
            default -> null;
        };
        boolean faceAlongY=middle!=null || Math.abs(d.z)>Math.max(Math.abs(d.x),Math.abs(d.y));
        var face=display.last().normal().transform(faceAlongY?new Vector3f(0,1,0):new Vector3f(0,0,1));
        if(partner && com.tnc.tnc.bronze.BronzeTwinWeapon.isPair(stack))face.negate();
        face.fma(-face.dot(axis),axis);
        if(face.lengthSquared()<1.e-6f)return null;
        // Support points follow the wooden shaft even when the head or curved blade
        // ends well to one side of it. Both sockets go through the item's display matrix.
        Vec3 socket=switch (itemName) {
            case "greatsword" -> pixels(3.81,3.31,8);
            case "bronze_greatsword" -> pixels(8,-6.6,8);
            case "hammer" -> pixels(7.55,7.55,8);
            case "stone_anvil_maul" -> pixels(7.85,7.85,8);
            case "bronze_spear" -> pixels(8,2.2,8);
            case "spear" -> binding.add(0,0,5.7/16);
            case "wind_relic_spear" -> binding.add(0,0,6.6/16);
            case "sky_halberd", "fangtian_ji", "red_tassel_spear", "qimei_staff", "militia_spear",
                    "silver_hook_spear", "coiled_dragon_spear", "bronze_ge_halberd",
                    "single_crescent_halberd", "black_iron_halberd" -> binding.add(0,0,4.4/16);
            case "doom_scythe", "field_scythe", "iron_crescent_scythe", "white_bone_scythe",
                    "eclipse_scythe", "crescent_guandao", "monk_spade", "earthshaker_hammer",
                    "ironwood_mallet", "ring_flange_hammer", "thunder_bronze_hammer" -> binding.add(0,0,3.8/16);
            default -> null;
        };
        var secondary=socket==null?null:matrix.transformPosition(point(socket));
        boolean behind=itemName.equals("greatsword") || itemName.equals("bronze_greatsword");
        var crescent=middle==null?null:matrix.transformPosition(point(middle)).sub(grip);
        return new Blade(grip,axis,face.normalize(),length,secondary,behind,crescent);
    }

    private static Vec3 pixels(double x,double y,double z) {
        return new Vec3(x/16,y/16,z/16);
    }
    private static Vector3f point(Vec3 p) {
        return new Vector3f((float)p.x-.5f,(float)p.y-.5f,(float)p.z-.5f);
    }

    // A full frame has an axis and a broad face, so even an edge-on horizontal cut
    // has a determined roll. Mirror the oriented plane's cross-product for left hand.
    static void applyTrack(WarriorComboAnimations.Clip clip,float seconds,boolean left,boolean partner,boolean giant,Blade blade,
            float reach,float weight,boolean carryEntry,Vector3f hilt,Quaternionf rotation) {
        boolean off=partner && clip.moves("viewOffGrip");
        float[] g=clip.rotation(off?"viewOffGrip":giant?"viewGiantGrip":"viewGrip",seconds),
                a=clip.rotation(off?"viewOffAim":giant?"viewGiantAim":"viewAim",seconds),
                f=clip.rotation(off?"viewOffFace":giant?"viewGiantFace":"viewFace",seconds);
        float w=carryEntry?1:Mth.clamp(clip.rotation("viewStrength",seconds)[0]*weight,0,1);
        int sign=left?-1:1;
        var axis=new Vector3f(sign*a[0],a[1],a[2]).normalize();
        var cameraGrip=new Vector3f(sign*g[0],g[1],g[2]);
        var face=new Vector3f(sign*f[0],f[1],f[2]);
        if(left)face.negate();
        face.fma(-face.dot(axis),axis).normalize();
        boolean cut=clip.name().endsWith("_signature_SLASH_LEFT") || clip.name().endsWith("_signature_SLASH_RIGHT");
        boolean hook=cut && blade.crescent()!=null && blade.secondary()!=null;
        Vector3f from=blade.axis(), originalFace=blade.face();
        float length=blade.length()*reach;
        if(hook) {
            // Follow the mass of the curved steel during a cut. At the margins of
            // the screen the line from eye to palm differs from the camera's Z axis.
            length=blade.crescent().length()*reach;
            from=new Vector3f(blade.crescent()).normalize();
            originalFace=new Vector3f(originalFace).fma(-originalFace.dot(from),from).normalize();
            var towardEye=new Vector3f(cameraGrip).negate();
            towardEye.fma(-towardEye.dot(axis),axis);
            if(towardEye.lengthSquared()>1e-8f)face.lerp(towardEye.normalize().mul(sign),.86f).normalize();
        }
        var swing=new Quaternionf().rotationTo(from,axis);
        var swung=new Vector3f(originalFace).rotate(swing);
        float roll=(float)Math.atan2(axis.dot(new Vector3f(swung).cross(face)),swung.dot(face));
        var target=new Quaternionf().rotationAxis(roll,axis).mul(swing);
        if(cut) {
            var projection=com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix();
            float tanX=1f/Math.abs(projection.m00()),tanY=1f/Math.abs(projection.m11());
            if(Math.abs(projection.m23())<.5f || !Float.isFinite(tanX) || !Float.isFinite(tanY)) {
                tanX=.934f;
                tanY=.700f;
            }
            frameCut(cameraGrip,axis,length,tanX,tanY);
            if(hook)frameHook(cameraGrip,blade,target,reach,tanX,tanY);
        } else framedGrip(cameraGrip,axis,length);
        hilt.set(blade.grip()).lerp(cameraGrip.sub(sign*.56f,-.52f,-.72f),w);
        rotation.identity().slerp(target,w);
    }

    private static void frameHook(Vector3f palm,Blade blade,Quaternionf turn,float reach,float tanX,float tanY) {
        // The cutting edge bows away from the grip-to-tip line. Protect its belly,
        // its outer third and the foot of the blade where the pole ends.
        var outer=new Vector3f(blade.axis()).mul(.86f*blade.length()).fma(.14f,blade.crescent());
        var heel=new Vector3f(blade.secondary()).sub(blade.grip()).mul(3.65f);
        Vector3f[] section={new Vector3f(blade.crescent()),outer,heel};
        float fx=.94f*tanX,fy=.91f*tanY;
        float right=0,left=0,top=0,bottom=0;
        for(var p:section) {
            p.mul(reach).rotate(turn).add(palm);
            right=Math.max(right,p.x+p.z*fx+.045f);
            left=Math.min(left,p.x-p.z*fx-.045f);
            top=Math.max(top,p.y+p.z*fy+.045f);
            bottom=Math.min(bottom,p.y-p.z*fy-.045f);
        }
        float dx=Mth.clamp(right+left,-.085f,.085f),dy=Mth.clamp(top+bottom,-.115f,.115f);
        float depth=0;
        for(var p:section)
            depth=Math.max(depth,p.z+Math.max((Math.abs(p.x-dx)+.05f)/fx,(Math.abs(p.y-dy)+.05f)/fy));
        palm.sub(dx,dy,depth);
    }

    // Keep the hand, guard and near half of the blade legible. During a wide cut the tip
    // may pass the edge of the viewport without dragging the wrist back towards the centre.
    static void frameCut(Vector3f hilt,Vector3f axis,float length,float tanX,float tanY) {
        float safeX=.91f*tanX, safeY=.91f*tanY;
        float palmDepth=hilt.z+Math.max((Math.abs(hilt.x)+.085f)/safeX,
                                        (Math.abs(hilt.y)+.085f)/safeY);
        float shown=Math.min(.85f,.55f*length);
        float x=hilt.x+shown*axis.x, y=hilt.y+shown*axis.y, z=hilt.z+shown*axis.z;
        float edgeDepth=z+Math.max((Math.abs(x)+.045f)/tanX,(Math.abs(y)+.045f)/tanY);
        float nearPlane=hilt.z+axis.z*length+.12f;
        hilt.z-=Math.max(0,Math.max(nearPlane,Math.max(palmDepth,edgeDepth)));
    }

    // Reserve space for the live blade length. The hilt first moves slightly inboard,
    // then extends away from the eye until the edge fits within the hand projection.
    static Vector3f framedGrip(Vector3f hilt,Vector3f axis,float length) {
        float sx=.82f,sy=.59f,pad=.05f+.055f*length;
        var tip=new Vector3f(axis).mul(length).add(hilt);
        float xBound=Math.max(0,-tip.z*sx-pad), yBound=Math.max(0,-tip.z*sy-pad);
        hilt.x-=Mth.clamp((tip.x-Mth.clamp(tip.x,-xBound,xBound))*.45f,-.18f,.18f);
        hilt.y-=Mth.clamp((tip.y-Mth.clamp(tip.y,-yBound,yBound))*.35f,-.09f,.09f);
        tip.set(axis).mul(length).add(hilt);
        float tipDepth=tip.z+Math.max((Math.abs(tip.x)+pad)/sx,(Math.abs(tip.y)+pad)/sy);
        float hiltDepth=hilt.z+Math.max((Math.abs(hilt.x)+.06f)/sx,(Math.abs(hilt.y)+.06f)/sy);
        hilt.z-=Math.max(0,Math.max(tipDepth,hiltDepth));
        return hilt;
    }

    // The hand leads the cutting edge. Through contact the tip overtakes the hilt, then the hand brakes.
    // Coordinates are in blocks relative to the camera. Angles describe the blade in the picture plane
    // and its inclination away from the viewer, independent of each item's authored first-person display.
    private record Beat(float x,float y,float z,float bearing,float depth) {}
    private record Cut(Beat wind,Beat follow) {}
    private static final Cut FOREHAND=new Cut(new Beat(.40f,-.30f,-.64f,49,35),new Beat(-.09f,-.41f,-.84f,198,37));
    private static final Cut RETURN=new Cut(new Beat(.02f,-.42f,-.73f,197,39),new Beat(.39f,-.28f,-.78f,52,38));
    private static final Cut LEVEL=new Cut(new Beat(.44f,-.37f,-.69f,38,40),new Beat(-.10f,-.35f,-.84f,157,35));
    private static final Cut THRUST=new Cut(new Beat(.38f,-.43f,-.51f,126,48),new Beat(.14f,-.26f,-1.08f,131,81));

    static WarriorMartialViewMotion.Frame stroke(WarriorAnimation action,ItemStack stack,float t,boolean left,
            Blade blade,WarriorMartialViewMotion.Frame fallback) {
        Cut cut=switch(action){
            case SLASH_LEFT -> FOREHAND;
            case SLASH_RIGHT -> RETURN;
            case SLASH_HORIZONTAL -> {
                var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
                yield id!=null && id.getPath().equals("star_rapier")?THRUST:LEVEL;
            }
            default -> null;
        };
        if(cut==null)return fallback;
        var a=cut.wind();var b=cut.follow();
        float hand=smooth((t-.29f)/.36f),edge=smooth((t-.35f)/.36f);
        float envelope=smooth(t/.29f)*(1-smooth((t-.73f)/.27f));
        int sign=left?-1:1;
        float bearing=Mth.lerp(edge,a.bearing(),b.bearing())*Mth.DEG_TO_RAD;
        float depth=(Mth.lerp(edge,a.depth(),b.depth())+16*Mth.sin(edge*Mth.PI))*Mth.DEG_TO_RAD;
        var target=new Vector3f(sign*Mth.cos(depth)*Mth.cos(bearing),Mth.cos(depth)*Mth.sin(bearing),-Mth.sin(depth));
        var full=new Quaternionf().rotationTo(blade.axis(),target);
        var angles=new Quaternionf().slerp(full,envelope).getEulerAnglesXYZ(new Vector3f()).mul(Mth.RAD_TO_DEG);
        var grip=blade.grip();
        return new WarriorMartialViewMotion.Frame(
                (sign*(Mth.lerp(hand,a.x(),b.x())-.56f)-grip.x)*envelope,
                (Mth.lerp(hand,a.y(),b.y())+.52f-grip.y)*envelope,
                (Mth.lerp(hand,a.z(),b.z())+.72f-grip.z)*envelope,angles.x,angles.y,angles.z);
    }
    private static float smooth(float u) {
        u=Math.max(0,Math.min(1,u));
        return u*u*(3-2*u);
    }
}
