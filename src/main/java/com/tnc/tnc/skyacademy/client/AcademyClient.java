package com.tnc.tnc.skyacademy.client;

import com.tnc.tnc.skyacademy.*;
import com.tnc.tnc.mana.sight.client.*;
import com.tnc.tnc.client.QuestMarkerTarget;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Random;
import java.util.HashMap;
import java.util.Map;

/** Local camera only. Server movement, world time and other players are never changed. */
@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class AcademyClient {
    private static BlockPos origin;private static String active="",shot="",dimension="";private static int complete,exposure,age,duration,rune;
    private static ArmorStand camera;private static CameraType previous;private static net.minecraft.client.multiplayer.ClientLevel owner;
    private static Map<String,BlockPos> sites=SkyAcademyWorld.SITES;
    private static boolean practice,plantLearned,animalLearned,restoreSight,changedSight;private static final Random random=new Random(261026);
    private static int workshopGap, workshopLamps;
    private static boolean wirePlaced;
    private static final long[] lampIgnition={Long.MIN_VALUE,Long.MIN_VALUE,Long.MIN_VALUE};
    public static void receive(CompoundTag t){
        if ("island_layout".equals(t.getString("Type"))) { SkyhavenLayoutClient.receive(t.getBoolean("Rebuilt"), t.getBoolean("Highlands")); return; }
        if(t.getString("Type").equals("arrival_loading")){com.tnc.tnc.world.skyhaven.SkyhavenArrivalClient.receive(t);return;}
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        if(owner!=mc.level){resetWorld();owner=mc.level;}
        if(t.contains("Sites",net.minecraft.nbt.Tag.TAG_COMPOUND)){
            var incoming=new HashMap<>(SkyAcademyWorld.SITES);var data=t.getCompound("Sites");
            for(var key:SkyAcademyWorld.SITES.keySet())if(data.contains(key,net.minecraft.nbt.Tag.TAG_LONG))incoming.put(key,BlockPos.of(data.getLong(key)));
            if(!sites.equals(incoming)){sites=Map.copyOf(incoming);WindLessonVisuals.clear();}
        }
        if(t.getString("Type").equals("tavern_opening")){com.tnc.tnc.tavern.client.TavernOpeningScene.start(t);return;}
        if(t.getString("Type").equals("tavern_end")){com.tnc.tnc.tavern.client.TavernOpeningScene.close();return;}
        switch(t.getString("Type")){
            case "hermit_menu"->mc.setScreen(new HermitTravelScreen(t.getString("Name"),t.getLong("Token")));
            case "hermit_scene"->HermitPassageScene.start(t);
            case "hermit_finish"->HermitPassageScene.finish(t);
            case "dialogue"->mc.setScreen(new AcademyScreen(t));
            case "shot"->{origin=BlockPos.of(t.getLong("Origin"));if(t.getString("Site").equals("stargaze")){FirstSightScene.start(t);}else start(t.getString("Site"),t.getInt("Ticks"));}
            case "wind_touch"->WindLessonVisuals.touch(BlockPos.of(t.getLong("Origin")),t.getInt("Index"),t.getInt("Step"));
            case "workshop_ignition"->{
                int mask=t.getInt("Mask");
                for (int index=0;index<lampIgnition.length;index++) {
                    if ((mask & 1<<index)!=0) lampIgnition[index]=mc.level.getGameTime()+index*2L;
                }
            }
            case "state"->{
                origin=BlockPos.of(t.getLong("Origin"));dimension=t.getString("Dimension");
                complete=t.getInt("Completed");active=t.getString("Active");exposure=t.getInt("Exposure");rune=t.getInt("Rune");
                practice=t.getBoolean("Practice");plantLearned=t.getBoolean("PlantLearned");animalLearned=t.getBoolean("AnimalLearned");
                workshopGap=t.getInt("WorkshopGap");workshopLamps=t.getInt("WorkshopLamps");wirePlaced=t.getBoolean("WirePlaced");
            }
        }
    }
    public static boolean cinematic(){return HermitPassageScene.active()||camera!=null||FirstSightScene.locked()||com.tnc.tnc.tavern.client.TavernOpeningScene.active();}
    public static String shot(){return shot;}
    public static BlockPos origin(){return origin;}
    private static void start(String name,int ticks){
        var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||mc.getCameraEntity()!=mc.player)return;
        mc.setScreen(null);shot=name;age=0;duration=Math.min(360,Math.max(40,ticks));previous=mc.options.getCameraType();
        restoreSight=ManaSightClient.enabled();boolean desired=!name.equals("arrival")&&!name.equals("stargaze");changedSight=!name.equals("wind")&&restoreSight!=desired;if(changedSight)ManaSightClient.setEnabled(desired);
        camera=new ArmorStand(mc.level,mc.player.getX(),mc.player.getY(),mc.player.getZ());camera.setInvisible(true);camera.setNoGravity(true);owner=mc.level;
        update();if(camera!=null){mc.options.setCameraType(CameraType.FIRST_PERSON);mc.setCameraEntity(camera);}
    }
    public static void stop(){
        var mc=Minecraft.getInstance();
        var attached=mc.getCameraEntity();
        if(camera!=null&&(attached==camera||attached==mc.player||attached==null)){
            if(attached==camera)mc.setCameraEntity(mc.player);
            if(previous!=null)mc.options.setCameraType(previous);
        }
        if(changedSight&&!shot.equals("stargaze")&&owner==mc.level&&mc.player!=null)ManaSightClient.setEnabled(restoreSight);
        changedSight=false;camera=null;previous=null;shot="";
    }
    static BlockPos offset(String site){return sites.get(site);}
    private static Vec3 point(String site){return Vec3.atCenterOf(origin.offset(offset(site)));}
    private static void resetWorld(){stop();WindLessonVisuals.clear();java.util.Arrays.fill(lampIgnition,Long.MIN_VALUE);origin=null;active=dimension="";complete=exposure=rune=0;practice=plantLearned=animalLearned=false;owner=null;sites=SkyAcademyWorld.SITES;}

    private static boolean onIsland(Minecraft mc) {
        return origin != null && mc.player != null && mc.level != null && mc.level == owner
                && mc.level.dimension().location().toString().equals(dimension)
                && Math.abs(mc.player.getX()-origin.getX()-260) < 500
                && Math.abs(mc.player.getZ()-origin.getZ()-260) < 500;
    }

    public static QuestMarkerTarget.Marker waypoint(Minecraft mc) {
        if (!onIsland(mc) || cinematic() || mc.player.isSpectator()) return null;
        String next = AcademyRules.next(complete);
        String name = AcademyLessons.NAMES.get(next);
        if (name == null || offset(next) == null) return null;
        var mentor = point(next);
        if (next.equals(active) && mc.player.position().distanceToSqr(mentor) < 28 * 28) {
            if (next.equals("farm") && practice) {
                var flower = mentor.add(-3, .55, -10);
                if (!plantLearned) return marker(mc,flower,"风帆花 · 安放集露盏");
                if (!animalLearned) return marker(mc,flower.add(4,0,0),"集息器 · 绑定跃泉蹄兽");
            }
            return null;
        }
        return marker(mc,mentor.add(0,1.7,0),name);
    }

    private static QuestMarkerTarget.Marker marker(Minecraft mc, Vec3 position, String name) {
        return new QuestMarkerTarget.Marker(position,name,mc.player.getEyePosition().distanceTo(position),true);
    }
    private static double ease(double a){a=Math.max(0,Math.min(1,a));return a*a*(3-2*a);}
    private static void update(){
        var mc=Minecraft.getInstance();if(camera==null||origin==null)return;
        double t=ease(age/(double)duration);Vec3 eye,focus,clipStart=null;var at=point(shot.equals("arrival")?"arrival":shot);
        if(shot.equals("arrival")){
            // Rise from the gateway foreground to the skyline; stay in the player's chunk radius.
            var entry=Vec3.atCenterOf(origin.offset(SkyhavenLayoutClient.rebuilt() ? new BlockPos(158,90,448) : new BlockPos(209,90,424)));eye=entry.add(-20+40*t,12+18*Math.sin(t*Math.PI/2),18-12*t);
            focus=Vec3.atCenterOf(origin.offset(260,119,265)).add((t-.5)*75,0,0);
        }else if(shot.equals("stargaze")){
            eye=at.add(-6+12*t,5,9);focus=Vec3.atCenterOf(origin.offset(260,105,260));
        }else if(shot.equals("wind")){
            var frame=WindLessonVisuals.path(origin).shot(age*(double)WindLessonPath.LENGTH/duration);
            eye=frame.eye();focus=frame.subject();clipStart=frame.clipStart();
        }else {
            if (shot.equals("farm")) {
                var b=point(shot).add(-3,0,-10);
                int beat=Math.min(3,age*4/duration);
                double drift=(age*4.0/duration-beat)*.44;
                focus=switch(beat){case 0->b.add(.35,.38,0);case 1->b.add(.35,.4,3);case 2->b.add(3.35,.4,3);default->b.add(5.4,.55,.95);};
                eye=focus.add(-.8+drift,1.40,2.65);
            } else {
                var b=point(shot).add(-5,0,-4);
                if (age<duration/3) {
                    focus=b.add(.6,.19,0);eye=focus.add(-1.3+t*.7,1.45,3.2);
                } else if (age<duration*2/3) {
                    double drift=ease(age*3.0/duration-1);
                    focus=b.add(2.7+3*drift,.12,.15);eye=focus.add(-.5,2.65,2.9);
                } else {
                    focus=b.add(6,.44,2);eye=focus.add(-1.3+t*1.5,1.9,5.15);
                }
            }
            clipStart=focus.add(0,.36,0);
        }
        // Never render through a wall, or switch camera into an unreceived chunk.
        if(clipStart==null)clipStart=focus;
        var hit=mc.level.clip(new net.minecraft.world.level.ClipContext(clipStart,eye,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player));
        if(hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK)eye=hit.getLocation().lerp(clipStart,.08);
        if(!mc.level.hasChunkAt(BlockPos.containing(eye))){if(shot.equals("wind"))AcademyNetwork.action(0,"wind_skip");stop();return;}
        var dir=focus.subtract(eye);camera.xo=camera.getX();camera.yo=camera.getY();camera.zo=camera.getZ();camera.yRotO=camera.getYRot();camera.xRotO=camera.getXRot();
        camera.setPos(eye.x,eye.y-camera.getEyeHeight(),eye.z);float yaw=(float)Math.toDegrees(Math.atan2(-dir.x,dir.z));
        camera.setYRot(age==0?yaw:camera.yRotO+net.minecraft.util.Mth.wrapDegrees(yaw-camera.yRotO));camera.setXRot((float)-Math.toDegrees(Math.atan2(dir.y,dir.horizontalDistance())));
        int cuts=shot.equals("farm")?4:shot.equals("workshop")?3:1;
        if(age==0 || age*cuts/duration!=(age-1)*cuts/duration){camera.xo=camera.getX();camera.yo=camera.getY();camera.zo=camera.getZ();camera.yRotO=camera.getYRot();camera.xRotO=camera.getXRot();}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(owner!=null&&owner!=mc.level)resetWorld();
        if(mc.level==null||mc.player==null)return;owner=mc.level;
        if(camera!=null&&shot.equals("wind")&&mc.screen!=null){AcademyNetwork.action(0,"wind_skip");stop();}
        if(mc.isPaused())return;
        if(camera!=null){
            if(!mc.player.isAlive()||mc.player.isSpectator()||mc.options.keyShift.isDown()||mc.screen!=null||mc.getCameraEntity()!=camera||++age>=duration){
                if(shot.equals("wind")&&age<duration&&mc.player.isAlive())AcademyNetwork.action(0,"wind_skip");
                if((shot.equals("farm")||shot.equals("workshop"))&&age<duration&&mc.options.keyShift.isDown()) AcademyNetwork.action(0,"fieldwork_skip");
                boolean night=shot.equals("stargaze");stop();if(night){mc.player.setYRot(0);mc.player.setXRot(-8);mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("瑟兰：现在，亲手按F8。让风告诉你答案。"),true);}
            }else update();
        }
        boolean island=mc.level.dimension()==net.minecraft.world.level.Level.OVERWORLD||mc.level.dimension().equals(com.tnc.tnc.world.skyhaven.SkyhavenContent.KEY);
        WindLessonVisuals.tick(island?origin:null,camera!=null&&shot.equals("wind"),age,duration,active.equals("wind"),rune);
        if(origin!=null&&island&&ManaSightClient.enabled())scenery();
    }
    private static void scenery(){
        var mc=Minecraft.getInstance();var eye=mc.player.getEyePosition();long clock=mc.level.getGameTime();
        var ridge=point("stargaze");
        if(eye.distanceToSqr(ridge)<48*48&&ManaSightParticles.sceneryAllowed(mc.level)){
            // An environment-sized river of individual luminous grains, never a solid ribbon wall.
            double reveal=1;
            int quality=mc.options.particles().get()==ParticleStatus.MINIMAL?18:mc.options.particles().get()==ParticleStatus.DECREASED?34:56;
            String[] roots={"farm","lake","wind","workshop"};int[] colors={0x6CE7A7,0x8CDAFF,0xF3DC99,0x84F5E6};
            for(int i=0;i<quality/2;i++){
                int branch=i%4;double u=random.nextDouble()*reveal;var source=point(roots[branch]);var center=Vec3.atCenterOf(origin.offset(260,170,210));
                Vec3 base=source.lerp(center,u);double curve=Math.sin(u*Math.PI);
                Vec3 at=base.add(Math.sin(u*6+branch)*curve*22+(random.nextDouble()-.5)*8,curve*20+(random.nextDouble()-.5)*8,Math.cos(u*6+branch)*curve*15+(random.nextDouble()-.5)*8);
                var to=at.add(center.subtract(source).normalize().scale(12)).add(0,3,0);
                ManaSightParticles.scenic(at,to,colors[branch],i%13==0?1:0,(float)(.12+random.nextDouble()*.22),65+random.nextInt(40));
            }
            for(int i=0;i<quality/3;i++){
                double a=random.nextDouble()*Math.PI*2,r=10+random.nextDouble()*36;
                var at=ridge.add(Math.cos(a)*r,10+random.nextDouble()*36,Math.sin(a)*r);
                ManaSightParticles.scenic(at,at.add(-Math.sin(a)*3,2,Math.cos(a)*3),i%3==0?0xFFE5A9:0xBAEAFF,i%6==0?1:0,.14f,100);
            }
            if(active.equals("stargaze")&&exposure>0&&exposure<25&&clock%20==0)mc.player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,.55f,.65f);
        }
    }
    @SubscribeEvent public static void windWorld(RenderLevelStageEvent e){WindLessonVisuals.render(e);}

    @SubscribeEvent public static void fieldwork(RenderLevelStageEvent e) {
        var mc=Minecraft.getInstance();
        if (e.getStage()!=RenderLevelStageEvent.Stage.AFTER_WEATHER || !onIsland(mc)) return;
        if (FieldworkVisuals.hasIgnition(mc.level,lampIgnition)) {
            var base=origin.offset(offset("workshop")).offset(-5,0,-4);
            if (e.getCamera().getPosition().distanceToSqr(WorkshopCircuit.lampRow(base))<38*38) {
                FieldworkVisuals.lamps(e,mc.level,base,lampIgnition);
            }
        }
        if (!ManaSightClient.enabled()) return;
        if (shot.equals("farm") || active.equals("farm") && practice || (complete&AcademyRules.FARM)!=0) {
            var base=origin.offset(offset("farm")).offset(-3,0,-10);
            if (e.getCamera().getPosition().distanceToSqr(Vec3.atCenterOf(base))<35*35) {
                FieldworkVisuals.garden(e,mc.level,base);
            }
        }
        if (!shot.equals("workshop") && active.equals("workshop") && practice && workshopGap>=2 && !wirePlaced) {
            var base=origin.offset(offset("workshop")).offset(-5,0,-4);
            if (e.getCamera().getPosition().distanceToSqr(Vec3.atCenterOf(base))<35*35
                    && mc.level.getBlockState(base.east(workshopGap)).isAir()) {
                FieldworkVisuals.fault(e,mc.level,base,workshopGap);
            }
        }
    }
    @SubscribeEvent public static void lens(ViewportEvent.ComputeFov e){if(camera!=null&&shot.equals("wind"))e.setFOV(48);}
    @SubscribeEvent public static void lockedInput(InputEvent.InteractionKeyMappingTriggered e){if(camera!=null&&shot.equals("wind")){e.setSwingHand(false);e.setCanceled(true);}}
    @SubscribeEvent public static void hideActor(RenderPlayerEvent.Pre e){
        if(camera!=null&&shot.equals("wind")&&(e.getEntity()==Minecraft.getInstance().player
                || e.getEntity().distanceToSqr(camera)<18*18))e.setCanceled(true);
    }
    @SubscribeEvent public static void input(MovementInputUpdateEvent e){if(camera!=null){e.getInput().forwardImpulse=0;e.getInput().leftImpulse=0;e.getInput().jumping=false;}}
    @SubscribeEvent public static void hand(RenderHandEvent e){if(camera!=null)e.setCanceled(true);}
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void angles(ViewportEvent.ComputeCameraAngles e){if(camera!=null){float t=(float)e.getPartialTick();e.setYaw(net.minecraft.util.Mth.rotLerp(t,camera.yRotO,camera.getYRot()));e.setPitch(net.minecraft.util.Mth.lerp(t,camera.xRotO,camera.getXRot()));e.setRoll(0);}else WindLessonVisuals.shake(e);}
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST) public static void windGui(RenderGuiEvent.Pre event){
        if(camera==null||!shot.equals("wind"))return;
        event.setCanceled(true);
        var mc=Minecraft.getInstance();if(mc.options.hideGui)return;
        var g=event.getGuiGraphics();int w=g.guiWidth(),h=g.guiHeight(),bar=Math.min(24,h/12);
        g.fill(0,0,w,bar,0xed102125);g.fill(0,h-bar,w,h,0xed102125);
        int t=age*WindLessonPath.LENGTH/duration;
        String line=t<43?"岚　「看铃心。第一缕风要来了。」":t<91?"「听，它在下一枚铃里换了个音。」":t<137?"「跟住这阵风，最后一声藏在哪儿？」":"「现在，把这三声还给山谷。」";
        g.drawCenteredString(mc.font,line,w/2,h-bar/2-4,0xE6EFE0);
        String skip=mc.options.keyShift.getTranslatedKeyMessage().getString()+" · 跳过";
        g.drawString(mc.font,skip,w-mc.font.width(skip)-8,bar/2-4,0xACBDB7,false);
    }
    @SubscribeEvent public static void gui(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();if(origin==null||mc.player==null||mc.options.hideGui)return;var g=e.getGuiGraphics();int w=g.guiWidth(),h=g.guiHeight();
        if(camera!=null&&shot.equals("wind"))return;
        if(camera!=null){g.fill(0,0,w,22,0xe8051018);g.fill(0,h-44,w,h,0xe8051018);g.drawCenteredString(mc.font,AcademyLessons.title(shot),w/2,8,0xEAD9B5);
            String line=switch(shot){
                case "arrival"->"云溪 · 灯火之间，风替旅人记住归途";
                case "stargaze"->"先看一眼普通的夜色，稍后亲手按F8";
                case "farm"->switch(Math.min(3,age*4/duration)){
                    case 0->"莉禾：「风从帆草叶间过去，集露盏便攒下这缕魔力。」";
                    case 1->"「回声豆记得三声不同的音。给它一枚豆荚，听听它怎么回响。」";
                    case 2->"「蜜簇授过粉，再添一点蜜粉，金色的魔力就慢慢溢出来了。」";
                    default->"「跃泉蹄兽也是一样，只不过要等它迈开脚。等会儿亲自开眼看看。」";
                };
                default->age<duration/3?"诺恩：「先看浅魔池。三盏灯喝的魔力，都从这儿来。」"
                        :age<duration*2/3?"「晶纤有三条支路。观察流向，就知道哪儿还通着。」"
                        :"「现在记住这三盏灯的样子。全灭的时候，该沿哪儿往回查？」";
            };
            g.drawCenteredString(mc.font,line,w/2,h-33,0xD6EEE8);g.drawCenteredString(mc.font,"潜行键跳过镜头 · 实操仍需亲手完成",w/2,h-18,0xA5AAA7);return;
        }
        if(!onIsland(mc) || cinematic() || mc.player.isSpectator()
                || offset(active)==null
                || mc.player.position().distanceToSqr(point(active))>=32*32) return;
        String sight=ManaSightClient.KEY.getTranslatedKeyMessage().getString();
        String text=switch(active){
            case "wind"->ManaSightClient.enabled()?"顺着风吹过的次序，右键轻触铃柱　"+rune+" / 3":"按 "+ManaSightClient.KEY.getTranslatedKeyMessage().getString()+" 打开魔力视野，看看风先吹向哪一枚铃";
            case "workshop"->!practice?"等演示结束，检查灯渠。":wirePlaced
                    ?"检查灯渠 · "+workshopLamps+" / 3 盏灯亮起"
                    :ManaSightClient.enabled()?"跟着浅魔池流出的魔力，找到它散开的地方，再补上晶纤。"
                    :"三盏灯都熄了 · 按 "+sight+" 打开魔力视野，从浅魔池查起";
            default->"";
        };
        if (active.equals("farm") && practice) {
            if (!ManaSightClient.enabled()) g.drawCenteredString(mc.font,"按 "+sight+" 打开魔力视野，观察花圃和蹄兽的产魔",w/2,h-87,0xA5E7E1);
            g.drawCenteredString(mc.font,plantLearned?"✓ 集露盏已安放":"把集露盏放在风帆花旁的同层空格",w/2,h-75,plantLearned?0x91D9A7:0xEAD9B5);
            text=animalLearned?"✓ 跃泉蹄兽已绑定":"手持牧务杖，先右键跃泉蹄兽，再右键集息器";
        }
        if (!text.isEmpty()) g.drawCenteredString(mc.font,text,w/2,h-63,active.equals("farm")&&animalLearned?0x91D9A7:0xC8E8DD);
    }
}
