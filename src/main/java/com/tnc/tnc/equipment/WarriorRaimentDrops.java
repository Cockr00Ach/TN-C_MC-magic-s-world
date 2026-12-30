package com.tnc.tnc.equipment;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.equipment.WarriorRaiment.School;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid=TNMod.MODID)
public final class WarriorRaimentDrops {
    record Piece(School school,boolean hat,String boss) {}
    static final Map<String,Piece> TABLE=Map.of(
        "mowziesmobs:frostmaw",new Piece(School.FROST,false,"霜冻巨兽"),
        "block_factorys_bosses:yeti",new Piece(School.FROST,true,"雪怪"),
        "cataclysm:the_leviathan",new Piece(School.ABYSS,false,"利维坦"),
        "cataclysm:scylla",new Piece(School.ABYSS,true,"斯库拉"),
        "cataclysm:ignis",new Piece(School.FORGE,false,"焰魔"),
        "cataclysm:netherite_monstrosity",new Piece(School.FORGE,true,"下界合金巨兽"),
        "cataclysm:maledictus",new Piece(School.ECLIPSE,false,"咒翼灵骸"),
        "cataclysm:ender_guardian",new Piece(School.ECLIPSE,true,"末影守卫"));

    static String source(School school,boolean hat) {
        for (var piece:TABLE.values()) if (piece.school==school && piece.hat==hat) return piece.boss;
        throw new IllegalArgumentException(school.name());
    }
    static boolean roll(CompoundTag counters,String key,int roll) {
        int misses=counters.getInt(key);
        if (misses>=4 || roll==0) { counters.remove(key); return true; }
        counters.putInt(key,misses+1);
        return false;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void drop(LivingDropsEvent event) {
        var mob=event.getEntity();
        if (mob.level().isClientSide || !event.isRecentlyHit() ||
                !mob.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        var piece=TABLE.get(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType())));
        if (piece==null || mob.getPersistentData().getBoolean("TncArmorRolled")) return;
        var killer=event.getSource().getEntity() instanceof ServerPlayer p ? p : mob.getKillCredit();
        if (!(killer instanceof ServerPlayer player) || player instanceof FakePlayer ||
                player.isCreative() || player.isSpectator()) return;
        mob.getPersistentData().putBoolean("TncArmorRolled",true);
        var pattern=new WarriorRaiment.Pattern(piece.school,piece.school.dropTier());
        var data=player.getPersistentData();
        var kept=data.getCompound(Player.PERSISTED_NBT_TAG);
        String key="TncPity_"+(piece.hat ? pattern.hatId() : pattern.id(false));
        String old="TncPity_"+pattern.id(true);
        if(piece.hat && kept.contains(old)) {
            kept.putInt(key,Math.max(kept.getInt(key),kept.getInt(old)));
            kept.remove(old);
        }
        boolean win=roll(kept,key,mob.getRandom().nextInt(4));
        data.put(Player.PERSISTED_NBT_TAG,kept);
        if (win) event.getDrops().add(new ItemEntity(mob.level(),mob.getX(),mob.getY(),mob.getZ(),
                piece.hat ? WarriorRaiment.hatStack(pattern) : WarriorRaiment.coatStack(pattern)));
    }
}
