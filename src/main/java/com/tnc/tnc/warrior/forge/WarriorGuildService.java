package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.npc.DwarfResident;
import com.tnc.tnc.npc.DwarfTrade;
import com.tnc.tnc.npc.TNNpcs;
import com.tnc.tnc.warrior.TemperingData;
import com.tnc.tnc.warrior.TemperingRules;
import com.tnc.tnc.dialogue.compat.WhisperingQuestBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/** Entry point for the warrior route. The smithy dwarf owns promotion and commissions. */
public final class WarriorGuildService {
    public static final String GUILD_DWARF = "TncWarriorGuildDwarf";
    public static final String ACCEPT = "tncWarriorGuildAccept";
    public static final String GUILD_BOARD = "TncWarriorGuildBoard";
    private WarriorGuildService() {}

    public static boolean isGuildDwarf(Entity e) { return e instanceof DwarfResident && e.getPersistentData().getBoolean(GUILD_DWARF); }

    public static void ensure(ServerLevel level, BlockPos floor) {
        if (floor == null) return;
        installWing(level, floor);
        BlockPos board = floor.offset(6, 1, 0);
        if (level.getBlockState(board).isAir()) {
            level.setBlock(board, WarriorForgeContent.WARRIOR_GUILD_BOARD.defaultBlockState()
                    .setValue(WarriorGuildBoardBlock.FACING, net.minecraft.core.Direction.WEST), 3);
        }
        var existing = level.getEntitiesOfClass(DwarfResident.class, new AABB(floor).inflate(12), WarriorGuildService::isGuildDwarf)
                .stream().findFirst().orElse(null);
        if (existing != null) return;
        var dwarf = TNNpcs.CLAN_RESIDENTS.get(DwarfTrade.RIVET_SMITH).get().create(level);
        if (dwarf == null) return;
        dwarf.moveTo(floor.getX()+5.5, floor.getY()+1, floor.getZ()+0.5, 270, 0);
        dwarf.setCustomName(Component.literal("石砧协会 · 晋级铁砧长").withStyle(net.minecraft.ChatFormatting.GOLD));
        dwarf.setCustomNameVisible(true);
        dwarf.getPersistentData().putBoolean(GUILD_DWARF, true);
        dwarf.setPersistenceRequired();
        dwarf.setNoAi(true);
        level.addFreshEntity(dwarf);
    }

    private static void installWing(ServerLevel level, BlockPos floor) {
        // A small open annex leaves the existing forge untouched and also upgrades old saves safely.
        for (int z=-2; z<=2; z++) for (int x=6; x<=8; x++) {
            BlockPos p=floor.offset(x,0,z);
            if (level.getBlockState(p).isAir() || level.getBlockState(p).is(Blocks.GRASS_BLOCK)) level.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), 3);
            for (int y=1; y<=3; y++) {
                BlockPos wall=floor.offset(x,y,z);
                if ((x==8 || z==-2 || z==2) && level.getBlockState(wall).isAir()) level.setBlock(wall, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
            }
        }
        for (int z=-2; z<=2; z++) for (int x=6; x<=8; x++) {
            BlockPos roof=floor.offset(x,4,z);
            if (level.getBlockState(roof).isAir()) level.setBlock(roof, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState(), 3);
        }
        BlockPos sign=floor.offset(7,2,-2);
        if (level.getBlockState(sign).isAir()) {
            BlockState state=Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.SOUTH);
            level.setBlock(sign,state,3);
            if(level.getBlockEntity(sign) instanceof net.minecraft.world.level.block.entity.SignBlockEntity be) {
                var text=be.getFrontText().setColor(net.minecraft.world.item.DyeColor.YELLOW);
                text=text.setMessage(0,Component.literal("石砧协会"));
                text=text.setMessage(1,Component.literal("战士晋级"));
                text=text.setMessage(2,Component.literal("委托登记"));
                be.setText(text,true);be.setWaxed(true);be.setChanged();
            }
        }
    }

    public static void talk(ServerPlayer player, DwarfResident dwarf) {
        if (!isGuildDwarf(dwarf) || player.distanceToSqr(dwarf)>36) return;
        var data=TemperingData.get(player.server);
        if (!data.enrolled(player.getUUID())) {
            player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r你还没有战士天赋，先去完成角色的战士登记。"));
            return;
        }
        ResourceLocation entry = new ResourceLocation("ysjxmodel", "main/warrior_entry_title");
        if (WhisperingQuestBridge.isQuestActive(player, entry)) {
            if (WhisperingQuestBridge.onDialogueFinished(player, entry)) {
                player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r入门职称登记完成。达到磨砺门槛后，任务书会开放对应晋升任务。"));
            } else {
                player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r我会记录你的战士天赋，先在任务书中接取入门登记。"));
            }
        }
        int points=data.points(player.getUUID()), asc=data.ascension(player.getUUID());
        player.sendSystemMessage(Component.literal("§6石砧战士协会§r · 当前评级 §e"+TemperingRules.rankName(points)+"§r · 磨砺 §e"+points+"§r"));
        if (asc>=4) {
            player.sendSystemMessage(Component.literal("§d石砧协会：§r你已完成全部战士晋级，委托板仍会提供高危长期任务。"));
            return;
        }
        String stage = new String[]{"root","forged","battle","legend"}[asc];
        ResourceLocation visit = new ResourceLocation("ysjxmodel", "main/warrior_guild_visit_"+stage);
        ResourceLocation trial = new ResourceLocation("ysjxmodel", "main/warrior_ascension_"+stage);
        if (points < data.stageCap(player.getUUID())) {
            player.sendSystemMessage(Component.literal("§7下一次升阶门槛：§f"+data.stageCap(player.getUUID())+" 磨砺。到委托板接长期战斗委托。"));
            return;
        }
        if (WhisperingQuestBridge.isQuestActive(player, visit)) {
            if (WhisperingQuestBridge.onDialogueFinished(player, visit)) {
                WhisperingQuestBridge.tryStartQuest(player, trial);
                player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r登记完成，晋级试炼已经接取。回到任务书查看目标。"));
            } else {
                player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r你的资质已登记，请稍候让任务书同步，再与我交谈。"));
            }
            return;
        }
        if (WhisperingQuestBridge.isQuestActive(player, trial)) {
            player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r晋级试炼正在进行，完成任务书中的全部目标后回来。"));
            return;
        }
        if (WhisperingQuestBridge.isQuestCompleted(player, trial)) {
            player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r试炼记录正在结算，请稍候。"));
            return;
        }
        player.sendSystemMessage(Component.literal("§6晋级铁砧长：§r任务书已经发出协会报到通知。请先在任务书中接取‘前往石砧协会’。"));
    }

    public static void accept(ServerPlayer player) {
        player.getPersistentData().putBoolean(ACCEPT, true);
        player.sendSystemMessage(Component.literal("§6石砧协会：§r已登记你的战士委托。任务书会在下一次同步时出现可接取的升阶试炼。"));
    }

    public static void openBoard(ServerPlayer player, BlockPos pos) {
        if (player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>64) return;
        player.sendSystemMessage(Component.literal("§6【石砧战士协会·委托板】§r"));
        player.sendSystemMessage(Component.literal("§e长期委托§r：精英讨伐、遗迹清剿、首领试炼、锻造与无伤挑战。"));
        player.sendSystemMessage(Component.literal("§7升阶任务由旁边的晋级铁砧长发布。右键他检查磨砺并登记当前试炼。"));
        if (TemperingData.get(player.server).enrolled(player.getUUID())) accept(player);
    }
}
