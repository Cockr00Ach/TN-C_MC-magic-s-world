package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import static com.tnc.tnc.life.routes.RouteContent.item;

final class RockVine {
    static boolean battery(ServerPlayer p,RouteNodeEntity n,InteractionHand h){
        var stack=p.getItemInHand(h);
        if(!stack.is(item("trail_pack"))||stack.getCount()!=1)return false;
        var ledger=RouteChargeLedger.get(p.serverLevel());
        if(n.kind()==RouteKind.RESERVOIR||n.kind()==RouteKind.VAULT){
            int amount=Math.min(n.mana,2000-ledger.amount(stack));
            if(amount>0&&n.spend(amount)){
                int used=ledger.deposit(stack,2000,amount);if(used<amount)n.receive(amount-used);
            }
        }else if(!n.kind().supply()&&n.kind().capacity>0){
            int got=n.receive(ledger.amount(stack));if(got>0){ledger.spend(stack,got);n.setChanged();}
        }
        CrownTrial.say(p,"远征蓄能匣 · "+ledger.amount(stack)+"/2000 M");return true;
    }
    static boolean stone(BlockState s){
        return s.is(Blocks.STONE)||s.is(Blocks.DEEPSLATE)||s.is(Blocks.GRANITE)||s.is(Blocks.DIORITE)||s.is(Blocks.ANDESITE)||s.is(Blocks.TUFF);
    }
    static void use(ServerPlayer p,RouteNodeEntity n,InteractionHand hand){
        var h=p.getItemInHand(hand);var t=n.getPersistentData();
        t.remove("Work");t.remove("Preview");
        if(h.is(Items.GLASS_BOTTLE)){
            boolean on=!t.getBoolean("DigestRock");t.putBoolean("DigestRock",on);n.setChanged();
            tell(p,n,on?"天然岩层转为养分 · 每十六块一份":"开山石料装箱");return;
        }
        if(h.is(item("root_cell"))||h.getItem() instanceof PickaxeItem){
            int slot=h.is(item("root_cell"))?1:0;
            if(n.inventory.getItem(slot).isEmpty())n.inventory.setItem(slot,h.split(1));
        }else if(h.isEmpty()&&p.isShiftKeyDown()){
            for(int i=0;i<2;i++)p.getInventory().placeItemBackInInventory(n.inventory.removeItemNoUpdate(i));
        }
        n.setChanged();tell(p,n,"装入镐与携行根座 · 潜行空手取回 · 检流尺预览，再点启动");
    }
    static void tell(ServerPlayer p,RouteNodeEntity n,String m){
        n.status=m;p.displayClientMessage(Component.literal(m),true);
    }
    static void meter(ServerPlayer p,RouteNodeEntity n){
        if(!n.mayUse(p))return;
        var t=n.getPersistentData();var l=p.serverLevel();
        if(t.contains("Work")){stop(n,"已停机");tell(p,n,n.status);return;}
        int length=t.contains("Length")?t.getInt("Length"):4;
        if(p.isShiftKeyDown()){
            length=length%16+4;t.putInt("Length",length);t.remove("Preview");n.setChanged();
            tell(p,n,"根系长度 "+length+" 格");return;
        }
        var dir=p.getDirection();var b=n.getBlockPos();var start=b.relative(dir);
        if(!l.hasChunkAt(start))return;
        if(t.getLong("Preview")>l.getGameTime()&&t.getInt("Facing")==dir.ordinal()){
            if(!l.getBlockState(start).equals(net.minecraft.nbt.NbtUtils.readBlockState(l.holderLookup(net.minecraft.core.registries.Registries.BLOCK),t.getCompound("First")))){
                tell(p,n,"表面已改变，重新预览");t.remove("Preview");return;
            }
            t.remove("Preview");t.putLongArray("Work",t.getLongArray("Plan"));n.setChanged();tell(p,n,"掘进开始 · 再次点按停止");return;
        }
        var s=l.getBlockState(start);boolean ore=s.is(Tags.Blocks.ORES);
        var plan=new ArrayList<Long>();
        if(ore){
            var seen=new HashSet<BlockPos>();var queue=new ArrayDeque<BlockPos>();queue.add(start);
            while(!queue.isEmpty()&&plan.size()<48){
                var at=queue.remove();
                if(!seen.add(at)||b.distSqr(at)>length*length||!ok(l,p,at)||!l.getBlockState(at).is(s.getBlock()))continue;
                plan.add(at.asLong());for(var d:Direction.values())queue.add(at.relative(d));
            }
        }else{
            outer:for(int z=1;z<=length;z++){
                var layer=new ArrayList<Long>();
                for(int y=0;y<3;y++)for(int x=-1;x<=1;x++){
                    var at=b.relative(dir,z).relative(dir.getClockWise(),x).above(y);
                    if(!ok(l,p,at))break outer;
                    var state=l.getBlockState(at);if(state.isAir())continue;
                    if(!stone(state))break outer;
                    layer.add(at.asLong());
                }
                plan.addAll(layer);
            }
        }
        if(plan.isEmpty()){tell(p,n,"前方没有完整可采层 · 检查矿面、液体和权限");return;}
        for(long v:plan){var at=BlockPos.of(v);l.sendParticles(p,ParticleTypes.END_ROD,true,at.getX()+.5,at.getY()+.5,at.getZ()+.5,1,0,0,0,0);}
        t.put("First",net.minecraft.nbt.NbtUtils.writeBlockState(s));t.putBoolean("Ore",ore);t.putInt("Facing",dir.ordinal());
        t.putLongArray("Plan",plan.stream().mapToLong(Long::longValue).toArray());t.putLong("Preview",l.getGameTime()+100);CrownTrial.sync(n);
        tell(p,n,(ore?"循脉":"开山")+" · "+plan.size()+"块 · "+plan.size()*(ore?24:4)+" M · 五秒内再按确认");
    }
    static boolean ok(ServerLevel l,ServerPlayer p,BlockPos b){
        return !l.isOutsideBuildHeight(b)&&l.getWorldBorder().isWithinBounds(b)&&RouteAccess.allowed(l,b,p.getUUID())
            &&l.getFluidState(b).isEmpty()&&l.getBlockEntity(b)==null;
    }
    static void stop(RouteNodeEntity n,String m){n.status=m;n.getPersistentData().remove("Work");n.setChanged();}
    static void tick(ServerLevel l,RouteNodeEntity n){
        var t=n.getPersistentData();var cell=n.inventory.getItem(1);
        if(!cell.is(item("root_cell"))||cell.getCount()!=1)return;
        var ledger=RouteChargeLedger.get(l);int stored=ledger.amount(cell);
        int fill=Math.min(32,Math.min(n.mana,2000-stored));
        if(fill>0&&n.spend(fill)){int accepted=ledger.deposit(cell,2000,fill);stored+=accepted;if(accepted<fill)n.receive(fill-accepted);n.setChanged();}
        if(!t.contains("Work")){n.status="根座 "+stored+"/2000 M";return;}
        var p=l.getServer().getPlayerList().getPlayer(n.owner);
        if(p==null||p.level()!=l||p.isSpectator()||p.gameMode.getGameModeForPlayer()!=net.minecraft.world.level.GameType.SURVIVAL||!n.mayUse(p)||!p.isAlive())return;
        var jobs=t.getLongArray("Work");boolean ore=t.getBoolean("Ore");
        if(jobs.length==0){stop(n,"掘进完成");return;}
        var pos=BlockPos.of(jobs[0]);var origin=n.getBlockPos();
        if(pos.distSqr(origin)>261||!ok(l,p,pos)){stop(n,"边界或权限改变");return;}
        var state=l.getBlockState(pos);var pick=n.inventory.getItem(0);
        if(ore?!state.is(Tags.Blocks.ORES)||!state.is(net.minecraft.nbt.NbtUtils.readBlockState(l.holderLookup(net.minecraft.core.registries.Registries.BLOCK),t.getCompound("First")).getBlock()):!stone(state)){
            stop(n,"矿面改变，重新勘测");return;
        }
        int cost=ore?24:4;
        if(stored<cost||!(pick.getItem() instanceof PickaxeItem)||!pick.isCorrectToolForDrops(state)){n.status="检查根座电量与镐等级";return;}
        ChestBlockEntity box=null;
        for(var dir:Direction.values()){
            var at=origin.relative(dir);
            if(RouteAccess.allowed(l,at,n.owner)&&l.getBlockEntity(at) instanceof ChestBlockEntity c&&c.getBlockState().getValue(ChestBlock.TYPE)==ChestType.SINGLE&&c.canOpen(p)){box=c;break;}
        }
        if(box==null){n.status="放置相邻单箱";return;}
        if(MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(l,pos,state,p))||l.getBlockState(pos)!=state){stop(n,"该处禁止采掘");return;}
        boolean digest=!ore&&t.getBoolean("DigestRock")&&StoneOrigin.natural(l,pos);
        int count=t.getInt("Digested")+1;
        List<ItemStack> drops=digest?(count>=16?List.of(new ItemStack(item("thin_feed"))):List.of()):Block.getDrops(state,l,pos,null,p,pick);
        var copy=new net.minecraft.world.SimpleContainer(box.getContainerSize());
        for(int i=0;i<copy.getContainerSize();i++)copy.setItem(i,box.getItem(i).copy());
        for(var stack:drops)if(!copy.addItem(stack.copy()).isEmpty()){n.status="箱满，暂停";return;}
        if(!l.removeBlock(pos,false))return;
        if(digest)t.putInt("Digested",count%16);
        for(var stack:drops){
            for(var dir:Direction.values()){
                var at=origin.relative(dir);
                if(l.hasChunkAt(at)&&l.getBlockEntity(at) instanceof RouteNodeEntity tree&&tree.kind()==RouteKind.TREE){
                    var amount=RootPort.transfer(l,tree,n.owner,stack,true);
                    if(amount>0)stack.shrink(amount);
                    if(stack.isEmpty())break;
                }
            }
            if(stack.isEmpty())continue;
            var remaining=net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(new net.minecraftforge.items.wrapper.InvWrapper(box),stack,false);
            if(!remaining.isEmpty())Block.popResource(l,origin,remaining);
        }
        box.setChanged();pick.hurtAndBreak(1,p,e->{});ledger.spend(cell,cost);
        t.putLongArray("Work",Arrays.copyOfRange(jobs,1,jobs.length));n.setChanged();
        t.putLong("DrillAt",l.getGameTime());CrownTrial.sync(n);
        var from=net.minecraft.world.phys.Vec3.atCenterOf(origin);
        var to=net.minecraft.world.phys.Vec3.atCenterOf(pos);
        for(int j=0;j<10;j++){
            var v=from.lerp(to,j*.1);
            l.sendParticles(ParticleTypes.HAPPY_VILLAGER,v.x,v.y+.12*Math.sin(j),v.z,1,.035,.025,.035,.01);
        }
        l.levelEvent(2001,pos,Block.getId(state));
        if(jobs.length==1)RouteProgress.award(p,ore?"workshop/oreseek":"workshop/tunnel");
        n.status="剩余 "+(jobs.length-1)+" 块";
    }
}
