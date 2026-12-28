package com.tnc.tnc.library;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;

/** Posted on the Forge bus after an elemental shelf sends its open packet. */
public final class ElementBookOpenedEvent extends Event {
    public final ServerPlayer player;
    public final String volume;

    ElementBookOpenedEvent(ServerPlayer player, String volume) {
        this.player = player;
        this.volume = volume;
    }
}
