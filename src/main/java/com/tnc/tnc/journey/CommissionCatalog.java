package com.tnc.tnc.journey;
import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.*;
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="tnc")
public final class CommissionCatalog extends SimpleJsonResourceReloadListener {
    public record Offer(String id,String title,String story,String kind,String target,int count,int level,int coins,int xp,int cooldown,String goal,boolean quick){
        public Offer {if(!Set.of("kill","floor","boss","biome","ride","observe","breed","item","delivery","advancement","stream","structure").contains(kind)||count<1||count>1000||level<1||coins<0||coins>100000||xp<0||xp>100000||cooldown<60)throw new IllegalArgumentException("Invalid commission: "+id);
            if (quick && !kind.equals("kill") && !kind.equals("delivery"))
                throw new IllegalArgumentException("Quick commissions must be hunts or deliveries: "+id);
            if (!kind.equals("floor") && !(kind.equals("kill") && target.equals("*"))) ResourceLocation.parse(target);
            if (Set.of("boss","biome","ride","observe","advancement","stream","structure").contains(kind) && count != 1)
                throw new IllegalArgumentException("Expected a single objective: "+id);
        }
        public boolean firstClear() { return kind.equals("boss") || kind.equals("advancement"); }
        public boolean available(net.minecraft.server.level.ServerPlayer player) {
            var key = ResourceLocation.tryParse(target);
            return switch (kind) {
                case "boss", "observe", "breed" -> net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(key);
                case "kill" -> target.equals("*") || net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(key);
                case "item", "delivery" -> net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(key);
                case "biome", "ride" -> player.serverLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).containsKey(key);
                case "advancement" -> player.server.getAdvancements().getAdvancement(key) != null;
                case "structure" -> player.serverLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).containsKey(key);
                case "stream" -> net.minecraftforge.registries.ForgeRegistries.FLUIDS.containsKey(key);
                default -> true;
            };
        }
    }
    private static Map<String,Offer> all=Map.of();
    public CommissionCatalog(){super(new Gson(),"commissions");}
    public static Collection<Offer> all(){return all.values();}
    public static Offer find(String id){return all.get(id);}
    public static boolean isBoss(String target) {
        return all.values().stream().anyMatch(o -> o.kind().equals("boss") && o.target().equals(target));
    }
    @Override protected void apply(Map<ResourceLocation,JsonElement> files,ResourceManager resources,ProfilerFiller profiler){
        var next=new TreeMap<String,Offer>();files.forEach((id,value)->{try{var t=value.getAsJsonObject();if(t.has("retired")&&t.get("retired").getAsBoolean())return;var o=new Offer(id.toString(),t.get("title").getAsString(),t.get("story").getAsString(),t.get("kind").getAsString(),t.get("target").getAsString(),t.get("count").getAsInt(),t.get("level").getAsInt(),t.get("coins").getAsInt(),t.get("xp").getAsInt(),t.get("cooldown_seconds").getAsInt(),t.has("goal")?t.get("goal").getAsString():"",t.has("quick")&&t.get("quick").getAsBoolean());next.put(o.id(),o);}catch(RuntimeException ex){com.mojang.logging.LogUtils.getLogger().error("Invalid commission {}",id,ex);}});all=Collections.unmodifiableMap(next);
    }
    @SubscribeEvent public static void reload(AddReloadListenerEvent e){e.addListener(new CommissionCatalog());}
}
