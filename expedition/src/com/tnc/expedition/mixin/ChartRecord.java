package com.tnc.expedition.mixin;
import com.tnc.expedition.FieldNotes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="net.vivideru.netherstorm.item.NetherStructureMapItem",remap=false)
abstract class ChartRecord {
    @Inject(method={"m_7203_","use"},at=@At("RETURN"),remap=false,require=0)
    private void expedition$read(Level world,Player reader,InteractionHand hand,CallbackInfoReturnable<InteractionResultHolder<ItemStack>> ci){
        if(reader instanceof ServerPlayer p&&Level.NETHER.equals(world.dimension())){
            var key=ForgeRegistries.ITEMS.getKey((Item)(Object)this);
            if(key!=null&&key.getNamespace().equals("netherstorm")&&
                (key.getPath().equals("bastion_map")||key.getPath().equals("nether_fortress_map")))
                FieldNotes.award(p,"chart_"+key.getPath());
        }
    }
}
