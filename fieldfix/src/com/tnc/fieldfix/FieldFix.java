package com.tnc.fieldfix;

import java.util.WeakHashMap;
import com.tnc.tnc.warrior.PracticeArena;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.Mod;

@Mod("tnc_fieldfix")
public final class FieldFix {
    private record Blocked(BlockPos site, long until) {}
    private static final WeakHashMap<MinecraftServer,Blocked> blocked = new WeakHashMap<>();

    // Only background maintenance comes through this gate. Manual and rescue calls
    // retain their original behavior. Never request an absent chunk to probe a site.
    public static boolean nearby(MinecraftServer server) {
        var level = SkyIslandWorlds.island(server);
        if (level.players().isEmpty()) return false;
        var site = PracticeArena.site(server);
        if (site == null || level.players().stream().noneMatch(p ->
                !p.isSpectator() && site.distToCenterSqr(p.position()) < 80*80)) return false;
        var last = blocked.get(server);
        long tick = level.getGameTime();
        if (last != null && last.site().equals(site) && tick < last.until()) return false;
        // Deck +/-30, plus the south steps and their landing at +36.
        for (int x=(site.getX()-30)>>4; x<=((site.getX()+30)>>4); x++)
            for (int z=(site.getZ()-30)>>4; z<=((site.getZ()+36)>>4); z++)
                if (!level.hasChunk(x,z)) return false;
        if (PracticeArena.ensure(server)) {
            blocked.remove(server);
            return true;
        }
        blocked.put(server,new Blocked(site,tick+1200));
        return false;
    }
}
