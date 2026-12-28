package com.tnc.tnc.adventure;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.npc.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.MenuProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=TNMod.MODID)
public final class TownServices {
    private static final int POST_LAYOUT_VERSION=2;
    public record Room(int minX,int y,int minZ,int maxX,int maxZ){
        public boolean contains(BlockPos p){return p.getY()==y&&p.getX()>=minX&&p.getX()<=maxX&&p.getZ()>=minZ&&p.getZ()<=maxZ;}
    }
    public record Post(String role,String name,BlockPos local,VillagerProfession profession,Room room,float yaw){}
    public static final java.util.List<Post> POSTS=java.util.List.of(
        new Post("guild","协会接待员 · 艾琳",new BlockPos(436,90,286),VillagerProfession.LIBRARIAN,new Room(436,90,286,436,286),0),
        new Post("smith","潮生制杖屋 · 莉娅",new BlockPos(320,87,270),VillagerProfession.LIBRARIAN,new Room(320,87,269,321,272),0),
        new Post("armorer","炉石铁匠铺 · 铎恩",new BlockPos(201,101,259),VillagerProfession.ARMORER,new Room(199,101,256,203,261),45),
        new Post("broker","归航银行 · 米洛",new BlockPos(228,94,234),VillagerProfession.CARTOGRAPHER,new Room(227,94,233,231,235),0),
        new Post("shop","朝夕商行 · 织夏",new BlockPos(247,89,297),VillagerProfession.FARMER,new Room(245,89,294,248,298),180));
    private static BlockPos origin(ServerLevel l){return SkyIslandAnchors.resolve(l,SkyIslandAnchors.Anchor.ORIGIN);}
    public static BlockPos board(ServerLevel level) {
        var base = origin(level);
        if (base == null) return null;
        var records = serviceRecords(level);
        if (records.getBoolean(TavernCommissionWall.INSTALLED)) return base.offset(TavernCommissionWall.LOCAL_CENTER);
        if (records.getBoolean(TavernCommissionWall.PREVIOUS_INSTALL)) return base.offset(TavernCommissionWall.PREVIOUS_CENTER);
        return base.offset(com.tnc.tnc.tavern.TavernUpgrade.BOARD);
    }

    private static CompoundTag serviceRecords(ServerLevel level) {
        return AdventureSavedData.get(level.getServer()).housing.getCompound("TownServices");
    }
    public static BlockPos servicePosition(ServerLevel level,String role){
        var records=AdventureSavedData.get(level.getServer()).housing.getCompound("TownServices").getCompound(role);
        if(records.contains("Pos",4))return BlockPos.of(records.getLong("Pos"));
        var base=origin(level);
        if(base==null)return null;
        return POSTS.stream().filter(post->post.role.equals(role)).findFirst().map(post->base.offset(post.local)).orElse(null);
    }
    public static void prepareDecoratedTavern(net.minecraft.server.MinecraftServer server,boolean migratedExistingBoard){
        var store=AdventureSavedData.get(server);var records=store.housing.getCompound("TownServices");var guild=records.getCompound("guild");guild.putInt("LayoutVersion",0);records.put("guild",guild);records.putBoolean("BoardPlaced",true);if(!migratedExistingBoard)records.putBoolean("BoardInstalled",false);store.housing.put("TownServices",records);store.setDirty();
    }
    public static String directions(ServerLevel l){var o=origin(l);if(o==null)return "天空岛尚未落成。";return "29潮生制杖屋 "+o.offset(POSTS.get(1).local).toShortString()+"；28炉石铁匠铺 "+o.offset(POSTS.get(2).local).toShortString()+"；19归航银行 "+o.offset(POSTS.get(3).local).toShortString()+"。店员在屋内，酒馆楼上，艾琳柜台对面立着冒险委托栏。";}
    public static boolean near(ServerPlayer p,String role){
        if(p.serverLevel()!=com.tnc.tnc.world.SkyIslandWorlds.island(p.server)||!p.isAlive()||p.isSpectator()||com.tnc.tnc.combat.DownedCombat.isDowned(p))return false;
        return !p.serverLevel().getEntitiesOfClass(TownServiceNpc.class,new AABB(p.blockPosition()).inflate(8),n->n.isAlive()&&n.role().equals(role)&&n.distanceToSqr(p)<=64).isEmpty();
    }
    public static boolean atBoard(ServerPlayer p){var b=board(com.tnc.tnc.world.SkyIslandWorlds.island(p.server));return p.serverLevel()==com.tnc.tnc.world.SkyIslandWorlds.island(p.server)&&p.isAlive()&&!p.isSpectator()&&!com.tnc.tnc.combat.DownedCombat.isDowned(p)&&b!=null&&b.closerToCenterThan(p.position(),16)&&p.serverLevel().hasChunkAt(b);}
    public static boolean openBoard(ServerPlayer p){if(!atBoard(p))return false;return com.tnc.tnc.journey.CommissionService.openAt(p,board(com.tnc.tnc.world.SkyIslandWorlds.island(p.server)));}
    public static void open(ServerPlayer p,TownServiceNpc npc){
        if(npc.role().startsWith("academy_")){com.tnc.tnc.skyacademy.AcademyLessons.open(p,npc.role().substring(8));return;}
        if(!near(p,npc.role()))return;AdventureService.milestone(p,"met_"+npc.role());AdventureService.sync(p,true,"",npc.role());
        if(npc.role().equals("guild"))p.sendSystemMessage(Component.literal("登记在这里办理；按 J 后选「委托」查阅和接单；回这里右键冒险委托栏交付。"));
    }
    public static com.tnc.tnc.dialogue.DialogueScript introduce(ServerPlayer p,com.tnc.tnc.dialogue.DialogueScript original){
        var profile=AdventureService.profile(p);boolean first=!profile.hasMilestone("met_self");
        if(!profile.hasMilestone("self_materials")){
            var tx=new InventoryTransaction(p.getInventory());
            if(tx.add(new ItemStack(net.minecraft.world.item.Items.STICK,4))&&tx.add(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT,2))&&tx.add(new ItemStack(com.tnc.tnc.TNMod.MANA_CRYSTAL_1.get()))){tx.commit();AdventureService.milestone(p,"self_materials");p.sendSystemMessage(Component.literal("Self交给你：4木棍、2铁锭、1初级魔力水晶。请交给潮生制杖屋的莉娅。"));}
            else p.sendSystemMessage(Component.literal("Self的制杖材料已替你留好；背包腾出位置后再与他交谈。"));
        }
        AdventureService.milestone(p,"met_self");if(!first)return original;
        var lines=new java.util.ArrayList<com.tnc.tnc.dialogue.DialogueScript.Line>();
        lines.add(new com.tnc.tnc.dialogue.DialogueScript.Line("Self","先认认城里的路。酒馆的艾琳负责协会登记，委托接取和交付去柜台对面的冒险委托栏。",null));
        lines.add(new com.tnc.tnc.dialogue.DialogueScript.Line("Self","法杖去29号潮生制杖屋找莉娅；铠甲去28号炉石铁匠铺找铎恩。买房找19号归航银行的米洛。",null));
        lines.add(new com.tnc.tnc.dialogue.DialogueScript.Line("Self","这里叫RouchNao小镇。32号朝夕商行的织夏卖家具，也收购你种的菜和牧场的产物。选房先找米洛拿门牌指引，实地看过再决定。34号茶灯会馆先留作休闲的去处。至于你一直惦记的那件事……",null));
        lines.addAll(original.lines());return new com.tnc.tnc.dialogue.DialogueScript(original.id(),original.next(),original.theme(),original.quests(),original.activate(),original.requires(),original.excludes(),java.util.List.copyOf(lines));
    }
    private static boolean canStand(ServerLevel l,BlockPos p){
        return l.hasChunkAt(p)&&l.getBlockState(p.below()).isCollisionShapeFullBlock(l,p.below())
                &&l.getBlockState(p).getCollisionShape(l,p).isEmpty()&&l.getBlockState(p.above()).getCollisionShape(l,p.above()).isEmpty()
                &&l.getFluidState(p).isEmpty()&&l.getFluidState(p.above()).isEmpty();
    }
    static BlockPos standing(ServerLevel l,BlockPos o,Post post){
        var positions=new java.util.ArrayList<BlockPos>();var room=post.room;var center=o.offset(post.local);
        for(int x=room.minX;x<=room.maxX;x++)for(int z=room.minZ;z<=room.maxZ;z++)positions.add(o.offset(x,room.y,z));
        positions.sort(java.util.Comparator.comparingDouble(p->p.distSqr(center)));
        return positions.stream().filter(p->canStand(l,p)).findFirst().orElse(null);
    }
    static boolean ensurePost(ServerLevel l,BlockPos o,Post post,CompoundTag record){
        if(record.hasUUID("UUID")&&record.getInt("LayoutVersion")>=POST_LAYOUT_VERSION){
            var existing=l.getEntity(record.getUUID("UUID"));
            if(existing instanceof TownServiceNpc worker&&worker.role().equals(post.role))return false;
            if(!record.contains("Pos",4))return false;
            var old=BlockPos.of(record.getLong("Pos"));var chunk=new net.minecraft.world.level.ChunkPos(old);
            if(!l.hasChunkAt(old)||!l.areEntitiesLoaded(chunk.toLong()))return false;
            if(existing!=null)return false;
            record.remove("UUID");
        }
        var target=standing(l,o,post);if(target==null)return false; // No fallback to the street or another floor.
        TownServiceNpc npc;
        if(record.hasUUID("UUID")){
            var entity=l.getEntity(record.getUUID("UUID"));
            if(entity==null&&record.contains("Pos",4)){
                var old=BlockPos.of(record.getLong("Pos"));l.getChunk(old.getX()>>4,old.getZ()>>4);
                entity=l.getEntity(record.getUUID("UUID"));
            }
            if(entity==null&&record.contains("Pos",4)){
                var old=BlockPos.of(record.getLong("Pos"));if(l.hasChunkAt(old)&&l.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(old).toLong())){record.remove("UUID");return ensurePost(l,o,post,record);}
            }
            if(!(entity instanceof TownServiceNpc worker)||!worker.role().equals(post.role))return false;
            npc=worker;
            if(post.room.contains(npc.blockPosition().subtract(o))&&canStand(l,npc.blockPosition()))target=npc.blockPosition();
            else {npc.teleportTo(target.getX()+.5,target.getY(),target.getZ()+.5);npc.setYRot(post.yaw);npc.setYHeadRot(post.yaw);npc.setYBodyRot(post.yaw);}
        }else{
            if(!l.isPositionEntityTicking(target)||!l.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(target).toLong()))return false;
            npc=TNNpcs.SERVICE_NPC.get().create(l);if(npc==null)return false;
            npc.role(post.role);npc.setVillagerData(npc.getVillagerData().setProfession(post.profession));npc.setCustomName(Component.literal(post.name));npc.setCustomNameVisible(true);
            npc.moveTo(target.getX()+.5,target.getY(),target.getZ()+.5,post.yaw,0);npc.setYHeadRot(post.yaw);npc.setYBodyRot(post.yaw);
            if(!l.addFreshEntity(npc))return false;record.putUUID("UUID",npc.getUUID());
        }
        record.putLong("Pos",target.asLong());record.putInt("LayoutVersion",POST_LAYOUT_VERSION);return true;
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var s=net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();if(s==null||s.getTickCount()%100!=0)return;var l=com.tnc.tnc.world.SkyIslandWorlds.island(s);var o=origin(l);if(o==null||!SkyIslandAnchors.isComplete(l))return;
        var store=AdventureSavedData.get(s);if(!store.housing.contains("TownServices",10))store.housing.put("TownServices",new CompoundTag());var records=store.housing.getCompound("TownServices");
        for(var post:POSTS){if(!postReady(post,com.tnc.tnc.world.SkyLandscapeUpgrade.complete(s))||(post.role.equals("guild")&&!com.tnc.tnc.tavern.TavernUpgrade.complete(s)))continue;var record=records.getCompound(post.role);if(ensurePost(l,o,post,record)){records.put(post.role,record);store.setDirty();}}
        if(!com.tnc.tnc.world.SkyLandscapeUpgrade.complete(s)||!com.tnc.tnc.tavern.TavernUpgrade.complete(s))return;
        if (records.getBoolean(TavernCommissionWall.INSTALLED)) return;
        var former = o.offset(com.tnc.tnc.tavern.TavernUpgrade.BOARD);
        if (!l.hasChunkAt(former)) return;
        if (!records.getBoolean(TavernCommissionWall.PREVIOUS_INSTALL)) prepareCommissionWall(l,o,former,records,store);
        if (records.getBoolean("CommissionWallV2")) migrateCommissionWall(l,o,former,records,store);
    }

    private static void prepareCommissionWall(ServerLevel level,BlockPos origin,BlockPos board,
                                               CompoundTag records,AdventureSavedData store){
        var boardBlock=com.tnc.tnc.alchemy.AlchemyContent.BOARD;
        if(level.getBlockState(board).isAir()||isLegacyBoard(level,board)){
            archiveBoard(level,board,records);
            level.setBlock(board,boardBlock.defaultBlockState(),3);
            records.putBoolean("BoardInstalled",true);
            store.setDirty();
        }
        if(!level.getBlockState(board).is(boardBlock))return;
        var selfBoard=origin.offset(463,92,300);
        if(!level.hasChunkAt(selfBoard)||!level.hasChunkAt(board.east(2))||!level.hasChunkAt(board.west(2)))return;
        if(!records.getBoolean("CommissionWallPlank")){
            var oldBoard=level.getBlockState(selfBoard);
            if(oldBoard.isAir()||isLegacyBoard(level,selfBoard)){
                archiveBoard(level,selfBoard,records);
                level.setBlock(selfBoard,net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(),3);
            }
            records.putBoolean("CommissionWallPlank",true);
            store.setDirty();
        }
        if(records.getBoolean("CommissionWallV2"))return;
        var oldBoards=new java.util.LinkedHashSet<>(java.util.List.of(board.above(),board.above(2),selfBoard));
        if(records.contains("LegacyPaperPos",4))oldBoards.add(BlockPos.of(records.getLong("LegacyPaperPos")));
        for(var old:oldBoards){
            if(old.equals(board)||!isLegacyBoard(level,old))continue;
            archiveBoard(level,old,records);
            level.setBlock(old,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        }
        for(int y=91;y<=93;y++)for(int z=299;z<=301;z++){
            var sign=origin.offset(462,y,z);
            if(level.getBlockState(sign).getBlock() instanceof net.minecraft.world.level.block.SignBlock)
                level.setBlock(sign,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        }
        records.putBoolean("CommissionWallV2",true);
        store.setDirty();
    }
    static boolean migrateCommissionWall(ServerLevel level, BlockPos origin, BlockPos former,
                                         CompoundTag records, AdventureSavedData store) {
        var retired = java.util.List.of(former, former.east(2), former.above(), former.above(2),
                origin.offset(463,92,300));
        if (retired.stream().anyMatch(pos -> !level.hasChunkAt(pos))
                || !TavernCommissionWall.place(level, origin, records.getBoolean(TavernCommissionWall.PREVIOUS_INSTALL))) return false;
        for (var pos : retired) {
            var state = level.getBlockState(pos);
            if (isLegacyBoard(level,pos)) {
                archiveBoard(level,pos,records);
            } else if (!state.is(com.tnc.tnc.alchemy.AlchemyContent.BOARD)
                    || state.getValue(com.tnc.tnc.journey.CommissionBoardBlock.PANEL) != 0) {
                continue;
            }
            var replacement = pos.equals(origin.offset(463,92,300))
                    ? net.minecraft.world.level.block.Blocks.OAK_PLANKS
                    : net.minecraft.world.level.block.Blocks.AIR;
            level.setBlock(pos,replacement.defaultBlockState(),3);
        }
        records.putBoolean(TavernCommissionWall.INSTALLED,true);
        store.setDirty();
        return true;
    }

    private static boolean isLegacyBoard(ServerLevel level,BlockPos pos){
        return "bountiful:bountyboard".equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock())));
    }
    private static void archiveBoard(ServerLevel level,BlockPos pos,CompoundTag record){
        var entity=level.getBlockEntity(pos);
        if(entity==null||!isLegacyBoard(level,pos))return;
        for(var p:level.players())if(p.containerMenu.getClass().getName().contains("BoardScreenHandler")
                &&p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos))<1024)p.closeContainer();
        var archived=record.getCompound("RetiredBoards");
        archived.put(Long.toString(pos.asLong()),entity.saveWithFullMetadata());
        record.put("RetiredBoards",archived);
        level.removeBlockEntity(pos);
    }
    static boolean postReady(Post post,boolean landscapeReady){return !post.role.equals("guild")||landscapeReady;}
    static boolean seedDecrees(net.minecraft.world.level.block.entity.BlockEntity be){
        try{
            var dataClass=Class.forName("io.ejekta.bountiful.bounty.DecreeData");var itemClass=Class.forName("io.ejekta.bountiful.content.DecreeItem");var companion=itemClass.getField("Companion").get(null);
            var saved=be.saveWithoutMetadata();var inventory=net.minecraft.core.NonNullList.withSize(3,ItemStack.EMPTY);net.minecraft.world.ContainerHelper.loadAllItems(saved.getCompound("decree_inv"),inventory);
            var pending=new java.util.ArrayList<>(java.util.List.of("tnc_supply","tnc_food","tnc_hunt"));var empty=new java.util.ArrayList<Integer>();
            for(int i=0;i<3;i++){
                if(inventory.get(i).isEmpty()){empty.add(i);continue;}
                var itemTag=inventory.get(i).getTag();if(itemTag==null||!itemTag.contains("bountiful:decree_data"))continue;
                try{var ids=com.google.gson.JsonParser.parseString(itemTag.getString("bountiful:decree_data")).getAsJsonObject().getAsJsonArray("ids");ids.forEach(value->pending.remove(value.getAsString()));}catch(RuntimeException ignored){/* Keep unfamiliar player data verbatim. */}
            }
            for(int i=0;i<empty.size()&&!pending.isEmpty();i++){
                var ids=i==empty.size()-1?java.util.List.copyOf(pending):java.util.List.of(pending.get(0));pending.removeAll(ids);
                var decree=dataClass.getConstructor(java.util.List.class).newInstance(ids);inventory.set(empty.get(i),(ItemStack)companion.getClass().getMethod("create",dataClass).invoke(companion,decree));
            }
            var inv=new CompoundTag();net.minecraft.world.ContainerHelper.saveAllItems(inv,inventory);saved.put("decree_inv",inv);be.load(saved);be.setChanged();
            be.getClass().getMethod("tryInitialPopulation").invoke(be);
            var l=be.getLevel();var b=be.getBlockPos();l.sendBlockUpdated(b,l.getBlockState(b),l.getBlockState(b),3);return true;
        }catch(ReflectiveOperationException error){com.mojang.logging.LogUtils.getLogger().error("TN-C Bountiful decree setup failed; board retained for inspection",error);return false;}
    }
    private static <T extends Comparable<T>> net.minecraft.world.level.block.state.BlockState direction(net.minecraft.world.level.block.state.BlockState s,net.minecraft.world.level.block.state.properties.Property<T> p,String value){return p.getValue(value).map(v->s.setValue(p,v)).orElse(s);}
    public static boolean isTownBoard(ServerLevel l,BlockPos clicked){
        var b=board(l);if(b==null||!b.closerThan(clicked,12))return false;
        var records = serviceRecords(l);
        if (records.getBoolean(TavernCommissionWall.INSTALLED) || records.getBoolean(TavernCommissionWall.PREVIOUS_INSTALL)) {
            var state = l.getBlockState(clicked);
            return TavernCommissionWall.panels(b).stream()
                    .anyMatch(panel -> panel.pos().equals(clicked) && panel.state() == state);
        }
        return l.getBlockState(clicked).is(com.tnc.tnc.alchemy.AlchemyContent.BOARD)
                || isLegacyBoard(l,clicked);
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST) public static void use(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        if(NativeBountiful.isTownPaper(e.getItemStack())&&(!atBoard(p)||!isTownBoard(p.serverLevel(),e.getPos())||!AdventureService.profile(p).registered())){
            e.setCanceled(true);e.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);p.sendSystemMessage(Component.literal("这张旧城镇委托纸已停用。请在冒险委托栏查看现行委托。"));return;
        }
        if(!atBoard(p)||!isTownBoard(p.serverLevel(),e.getPos()))return;
        var id=ForgeRegistries.BLOCKS.getKey(p.serverLevel().getBlockState(e.getPos()).getBlock());
        if(NativeBountiful.isTownPaper(e.getItemStack())&&id!=null&&id.toString().equals("bountiful:bountyboard")&&profileReady(p))return;
        e.setCanceled(true);e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        AdventureService.milestone(p,"visited_board");com.tnc.tnc.journey.CommissionService.openAt(p,e.getPos());
    }
    private static boolean profileReady(ServerPlayer p){return atBoard(p)&&AdventureService.profile(p).registered();}
}
