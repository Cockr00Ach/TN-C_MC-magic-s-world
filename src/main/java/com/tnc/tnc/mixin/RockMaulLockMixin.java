package com.tnc.tnc.mixin;

import com.tnc.tnc.magic.RockMaul;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class RockMaulLockMixin {
    private ServerPlayer tnc$lockedCaster() {
        var p=((ServerGamePacketListenerImpl)(Object)this).player;
        // Vanilla re-enters the handler on the server thread.
        return p.server.isSameThread() && RockMaul.locked(p) ? p : null;
    }
    @Inject(method={"handleSetCarriedItem","m_7798_"},at=@At("HEAD"),remap=false,cancellable=true,require=1)
    private void tnc$slot(ServerboundSetCarriedItemPacket packet,CallbackInfo ci) {
        var p=tnc$lockedCaster();
        if(p==null || packet.getSlot()==p.getInventory().selected) return;
        p.connection.send(new ClientboundSetCarriedItemPacket(p.getInventory().selected));
        ci.cancel();
    }
    @Inject(method={"handlePlayerAction","m_7502_"},at=@At("HEAD"),remap=false,cancellable=true,require=1)
    private void tnc$hands(ServerboundPlayerActionPacket packet,CallbackInfo ci) {
        var action=packet.getAction();
        if(action==ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND
                || action==ServerboundPlayerActionPacket.Action.DROP_ITEM
                || action==ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS) {
            var p=tnc$lockedCaster();
            if(p!=null) { p.containerMenu.sendAllDataToRemote(); ci.cancel(); }
        }
    }
    @Inject(method={"handleContainerClick","m_5914_"},at=@At("HEAD"),remap=false,cancellable=true,require=1)
    private void tnc$equipment(ServerboundContainerClickPacket packet,CallbackInfo ci) {
        var p=tnc$lockedCaster();
        if(p==null) return;
        int i=packet.getSlotNum();
        var menu=p.containerMenu;
        if (i>=0 && i<menu.slots.size() && (packet.getClickType()==ClickType.PICKUP
            || packet.getClickType()==ClickType.THROW || (packet.getClickType()==ClickType.SWAP
            && packet.getButtonNum()!=40 && packet.getButtonNum()!=p.getInventory().selected))) {
            var slot=menu.getSlot(i);
            if(slot.container!=p.getInventory() || (slot.getSlotIndex()<36 &&
                slot.getSlotIndex()!=p.getInventory().selected)) return;
        }
        menu.sendAllDataToRemote();
        ci.cancel();
    }
}
