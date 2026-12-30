package com.tnc.tnc.skyweather;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;
import static net.minecraft.commands.Commands.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class SkyWeather {
    private static final Map<ServerLevel, Storm> states = new WeakHashMap<>();
    private static final Random rng = new Random();
    private static final String[] LABEL = {"自然天气", "弱雷暴", "中雷暴", "强雷暴", "暴雪"};

    private static boolean sky(ServerLevel l) { return l.dimension().location().toString().equals("tnc:skyhaven"); }
    /** Read-only season values used by title passives. */
    public static int titleSeason(ServerLevel l){return sky(l)?SkyYear.of(l).phase(l).ordinal()/3:-1;}
    public static int titlePhase(ServerLevel l){return sky(l)?SkyYear.of(l).phase(l).ordinal():-1;}
    public static int titleWeather(ServerLevel l){Storm s=states.get(l);return s==null?0:s.mode;}
    private static boolean winter(ServerLevel l) { return SkyYear.of(l).phase(l).winter(); }

    private static int change(CommandSourceStack source,SkyPhase next){
        var level=source.getLevel();
        if(!sky(level)){source.sendFailure(Component.literal("请在天空岛使用"));return 0;}
        SkyYear year=SkyYear.of(level);
        if(next!=null){
            year.select(level,next);
            SolarClock.bindServer(level.dimensionType(),year.solarOffset());
            for(var p:level.players()) SeasonLink.send(p,next,year.solarOffset());
        }
        var current=year.phase(level);
        source.sendSuccess(()->Component.literal("天空岛 · "+current.label+" ("+current.id()+")"),false);
        return 1;
    }

    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        var select=literal("set");
        for(var phase:SkyPhase.ALL)select.then(literal(phase.id()).executes(c->change(c.getSource(),phase)));
        event.getDispatcher().register(literal("season").requires(s->s.hasPermission(2))
                .then(literal("get").executes(c->change(c.getSource(),null))).then(select));
        event.getDispatcher().register(literal("skyweather").requires(s -> s.hasPermission(2))
            .then(literal("thunder").then(argument("level", IntegerArgumentType.integer(1,3))
                .executes(c -> control(c.getSource(), IntegerArgumentType.getInteger(c,"level"), 120))
                .then(argument("seconds",IntegerArgumentType.integer(1,3600))
                    .executes(c -> control(c.getSource(),IntegerArgumentType.getInteger(c,"level"),IntegerArgumentType.getInteger(c,"seconds"))))))
            .then(literal("blizzard").executes(c -> control(c.getSource(),4,120))
                .then(argument("seconds",IntegerArgumentType.integer(1,3600))
                    .executes(c -> control(c.getSource(),4,IntegerArgumentType.getInteger(c,"seconds")))))
            .then(literal("stop").executes(c -> control(c.getSource(),0,0)))
            .then(literal("status").executes(c -> control(c.getSource(),-1,0))));
    }

    private static int control(CommandSourceStack source, int mode, int seconds) {
        ServerLevel l = source.getLevel();
        if (!sky(l)) {source.sendFailure(Component.literal("请在天空岛使用")); return 0;}
        if (mode == 4 && !winter(l)) {
            source.sendFailure(Component.literal("暴雪需要冬季，请先执行 /season set mid_winter")); return 0;
        }
        Storm s = states.computeIfAbsent(l, key -> new Storm());
        if (mode >= 0) {
            s.start(mode, seconds*20, true);
            sync(l,s.mode);
        }
        source.sendSuccess(() -> Component.literal("天空岛 · "+LABEL[s.mode]+"  "+((s.left+19)/20)+" 秒"),false);
        return 1;
    }

    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel l) || !sky(l)) return;
        Storm s = states.computeIfAbsent(l, key -> new Storm());
        SkyYear year=SkyYear.of(l);
        SkyPhase phase=year.phase(l);
        SolarClock.bindServer(l.dimensionType(),year.solarOffset());
        if(s.phase!=phase || l.getGameTime()%40==0){
            for(var player:l.players())SeasonLink.send(player,phase,year.solarOffset());
            s.phase=phase;
        }
        if(!phase.winter() && l.getGameTime()%4==0 && !l.players().isEmpty())year.thaw(l);
        int old = s.mode;
        s.advance(rng,phase.winter(),l.isThundering(),l.isRaining());
        if (s.mode != old || (s.mode != 0 && l.getGameTime()%10 == 0)) sync(l,s.mode);
        if (l.players().isEmpty()) return;
        if (s.mode == 0 && phase.winter() && l.isRaining() && l.getGameTime()%4==0) {
            int cap=Math.min(8,l.getGameRules().getInt(GameRules.RULE_SNOW_ACCUMULATION_HEIGHT));
            if(cap>0) for(var player:l.players()) if(!player.isSpectator())accumulate(l,player,cap);
        }
        if (s.mode == 4) {
            int cap = Math.min(8,l.getGameRules().getInt(GameRules.RULE_SNOW_ACCUMULATION_HEIGHT));
            for (ServerPlayer player:l.players()) {
                if (player.isSpectator()) continue;
                for (int i=0;i<5;i++) flake(l,player);
                if (cap > 0) for (int i=0;i<12;i++) accumulate(l,player,cap);
            }
        } else if (s.strike(rng)) {
            var active = l.players().stream().filter(p -> !p.isSpectator() && p.isAlive()).toList();
            if (!active.isEmpty()) lightning(l,active.get(rng.nextInt(active.size())));
        }
    }

    // Local precipitation packets keep the overworld timer untouched.
    private static void sync(ServerLevel l, int mode) {
        float rain = mode==0 ? l.getRainLevel(1) : mode==1 ? .68f : mode==2 ? .86f : 1f;
        float thunder = mode==0 ? l.getThunderLevel(1)/Math.max(.001f,rain) : mode==4 ? 0 : mode/3f;
        for (ServerPlayer p:l.players()) {
            p.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,rain));
            p.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE,thunder));
        }
    }

    private static boolean exposed(ServerLevel l, LivingEntity entity) {
        var pos = entity.blockPosition();
        return l.canSeeSky(pos) && l.getHeight(Heightmap.Types.MOTION_BLOCKING,pos.getX(),pos.getZ()) <= pos.getY()+1;
    }

    private static void lightning(ServerLevel l, ServerPlayer player) {
        BlockPos target = null;
        if (!player.isCreative() && rng.nextInt(100)<4 && exposed(l,player)) {
            target = player.blockPosition();
        }
        for (int i=0;target==null && i<10;i++) {
            double angle = rng.nextDouble()*Math.PI*2;
            double dist = rng.nextDouble(7,49);
            BlockPos col = player.blockPosition().offset((int)(dist*Math.cos(angle)),0,(int)(dist*Math.sin(angle)));
            if (!l.hasChunkAt(col) || !l.getWorldBorder().isWithinBounds(col)) continue;
            BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,col);
            if (top.getY()>l.getMinBuildHeight() && l.getFluidState(top.below()).isEmpty()) target=top;
        }
        if (target==null) return;
        var rod = l.getPoiManager().findClosest(h -> h.is(PoiTypes.LIGHTNING_ROD),
            pos -> l.hasChunkAt(pos) && l.getBlockState(pos).is(Blocks.LIGHTNING_ROD)
                && l.getHeight(Heightmap.Types.WORLD_SURFACE,pos.getX(),pos.getZ())==pos.getY()+1,
            target,128,PoiManager.Occupancy.ANY);
        BlockPos hit = rod.map(BlockPos::above).orElse(target);
        var bolt = EntityType.LIGHTNING_BOLT.create(l);
        if (bolt==null) return;
        bolt.moveTo(Vec3.atBottomCenterOf(hit));
        bolt.setVisualOnly(true);
        if (!l.addFreshEntity(bolt)) return;
        if (rod.isPresent()) { com.tnc.tnc.titles.TitleLife.strike(l,rod.get()); return; }
        for (var e:l.getEntitiesOfClass(LivingEntity.class,new AABB(hit).inflate(2,1,2))) {
            if (e.isAlive() && !e.isSpectator() && exposed(l,e))
                e.hurt(l.damageSources().lightningBolt(),5f);
        }
    }

    private static void flake(ServerLevel l,ServerPlayer p) {
        BlockPos pos=p.blockPosition().offset(rng.nextInt(-9,10),rng.nextInt(3,11),rng.nextInt(-9,10));
        if (l.hasChunkAt(pos) && l.isEmptyBlock(pos) && l.canSeeSky(pos))
            l.sendParticles(p,ParticleTypes.SNOWFLAKE,false,pos.getX()+rng.nextDouble(),pos.getY(),pos.getZ()+rng.nextDouble(),
                0,.22,-.52,.05,1);
    }

    private static void accumulate(ServerLevel l,ServerPlayer p,int cap) {
        BlockPos col=p.blockPosition().offset(rng.nextInt(-24,25),0,rng.nextInt(-24,25));
        if (!l.hasChunkAt(col) || !l.getWorldBorder().isWithinBounds(col)) return;
        BlockPos pos=l.getHeightmapPos(Heightmap.Types.WORLD_SURFACE,col);
        if (l.getBlockState(pos.below()).is(Blocks.SNOW)) pos=pos.below();
        var old=l.getBlockState(pos);
        if (!old.isAir() && !old.is(Blocks.SNOW)) return;
        int count=old.isAir()?0:old.getValue(SnowLayerBlock.LAYERS);
        if (count>=cap || l.getBrightness(LightLayer.BLOCK,pos)>=10 || !l.canSeeSky(pos)) return;
        var next=Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS,count+1);
        if (!next.canSurvive(l,pos) || !l.isUnobstructed(next,pos,net.minecraft.world.phys.shapes.CollisionContext.empty())) return;
        var year=SkyYear.of(l);
        if(year.allowed(pos,count) && l.setBlockAndUpdate(pos,next))year.remember(pos,count+1);
    }
}
