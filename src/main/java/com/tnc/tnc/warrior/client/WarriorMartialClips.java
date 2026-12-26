package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorAnimation;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

final class WarriorMartialClips {
    private WarriorMartialClips() {}

    static boolean twoHanded(ItemStack stack) {
        if(WarriorWeapons.twoHanded(WarriorWeapons.family(stack)))return true;
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id!=null && id.getNamespace().equals("tnc") && id.getPath().equals("wind_relic_spear");
    }

    static String returnKey(ItemStack stack) {
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(id==null || !id.getNamespace().equals("tnc"))return null;
        String key=id.getPath()+"_signature_SLASH_HORIZONTAL_RETURN";
        return WarriorComboAnimations.all().containsKey(key)?key:null;
    }

    private static WarriorComboAnimations.Clip signature(ItemStack stack,String label) {
        if(stack.isEmpty())return null;
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(id!=null && id.getNamespace().equals("tnc")) {
            var own=WarriorComboAnimations.signature(id.getPath(),label);
            if(own!=null)return own;
        }
        var family=WarriorWeapons.family(stack);
        if(family==null)return null;
        String representative=switch(family) {
            case LONGSWORD -> "ashwood_jian";
            case GREATSWORD -> "greatsword";
            case HAMMER -> "hammer";
            case SPEAR -> "spear";
            case BOW -> "bow";
        };
        return WarriorComboAnimations.signature(representative,label);
    }

    static WarriorComboAnimations.Clip clip(WarriorAnimationClient.Active active,ItemStack stack) {
        if(active.animation()==WarriorAnimation.ULTIMATE && active.slot()==com.tnc.tnc.warrior.WarriorUltimates.ULTIMATE_SLOT_B){
            var form=com.tnc.tnc.warrior.WarriorUltimates.secondary(stack);
            if(form!=null)return WarriorDualClips.clip(form);
        }
        var cue=com.tnc.tnc.warrior.WarriorActionCue.of(active.slot());
        String label=null;
        if(cue!=null)label=cue.name();
        else if(active.slot()==com.tnc.tnc.warrior.WarriorAnimationPacket.ELEMENTAL_VOLLEY && active.animation()==WarriorAnimation.ULTIMATE)label="ULTIMATE_ELEMENTAL";
        else if(active.returnCut() && active.horizontalItem().equals(returnKey(stack)))label="SLASH_HORIZONTAL_RETURN";
        else if(active.slot()>=0)label="SLOT_"+active.slot();
        if(label!=null) {
            var clip=signature(stack,label);
            if(clip!=null)return clip;
        }
        return clip(active.animation(),stack);
    }

    static WarriorComboAnimations.Clip clip(WarriorAnimation animation,ItemStack stack) {
        if(animation!=null) {
            var clip=signature(stack,animation.name());
            if(clip!=null)return clip;
        }
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        return WarriorComboAnimations.clip(animation,id==null?"":id.toString());
    }
}
