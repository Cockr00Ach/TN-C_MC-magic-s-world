package com.tnc.tnc.arcana;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** One physical parent, never a second equipped armour or a saved pointer to an inventory slot. */
public final class MotherCase extends Item {
    private static final String ROOT = "MotherStock";
    public MotherCase(){super(new Properties().stacksTo(1));}

    private static boolean owns(Player p, CompoundTag tag){
        return tag!=null && tag.hasUUID("RootedOwner") && p.getUUID().equals(tag.getUUID("RootedOwner"));
    }
    private static CompoundTag inside(ItemStack box){
        if(!(box.getItem() instanceof MotherCase)||box.getCount()!=1||!box.hasTag())return null;
        var saved=box.getTag().getCompound(ROOT);
        if(!"tnc:thorn_tyrant_vine".equals(saved.getString("id"))||saved.getByte("Count")!=1)return null;
        return saved.getCompound("tag");
    }
    /** Returns the live nested tag so every debit is saved on the box, even for simultaneous dishes. */
    public static CompoundTag source(Player p){
        var worn=p.getItemBySlot(EquipmentSlot.CHEST);
        if(worn.is(ArcanaContent.item("thorn_tyrant_vine"))&&owns(p,worn.getTag()))return worn.getTag();
        for(var box:p.getInventory().items){
            var tag=inside(box);
            if(owns(p,tag))return tag;
        }
        return null;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        var box=p.getItemInHand(hand);
        if(hand!=InteractionHand.MAIN_HAND||box.getCount()!=1||p.isSpectator())return InteractionResultHolder.pass(box);
        if(level.isClientSide)return InteractionResultHolder.success(box);
        var other=p.getOffhandItem();
        String message;
        if(box.hasTag()&&box.getTag().contains(ROOT)){
            if(!owns(p,inside(box)))message="匣中母株未与你共生";
            else if(!p.isShiftKeyDown()||!other.isEmpty())message="腾空副手，潜行右击取回母株";
            else {
                var parent=ItemStack.of(box.getTag().getCompound(ROOT).copy());
                if(parent.isEmpty())return InteractionResultHolder.fail(box);
                box.removeTagKey(ROOT);
                p.setItemInHand(InteractionHand.OFF_HAND,parent);
                message="母株已归还 · 保种匣停止供魔";
            }
        }else if(!p.isShiftKeyDown()&&other.getCount()==1&&other.is(ArcanaContent.item("thorn_tyrant_vine"))&&owns(p,other.getTag())){
            box.getOrCreateTag().put(ROOT,other.save(new CompoundTag()));
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            message="母株已入匣 · 随身携带即可向培养皿和繁育槽供魔";
        }else message="副手持已认主的荆棘暴君藤，主手持匣右击";
        p.displayClientMessage(Component.literal(message),true);
        return InteractionResultHolder.consume(box);
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        var tag=inside(stack);
        lines.add(Component.literal(tag==null?"§7副手持本人荆棘暴君藤，主手持匣右击":"§a荆棘暴君藤 · "+tag.getInt("PlantMana")+" M  §7空副手潜行右击取出"));
        lines.add(Component.literal("§7繁育优先使用身上母株，其次使用背包第一只已装匣。"));
        lines.add(Component.literal("§7入匣不提供护甲或战技。取出穿戴后补魔。"));
    }
}
