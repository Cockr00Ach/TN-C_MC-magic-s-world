package com.tnc.tnc.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorkshopNpcPlacementTest {
    @Test void newWorldDefaultsPutTheTeacherBesideTheWorkshopEntrance() {
        var data = new NpcPlacementSavedData();
        data.seedDefaults();

        assertEquals(new BlockPos(-2, 1, 3), NpcPlacementSavedData.workshopOffset(data.get("dwarf_brom")));
        assertEquals(new BlockPos(-3, 1, 1), NpcPlacementSavedData.workshopOffset(data.get("cava")));
        assertEquals(new BlockPos(2, 1, 3), NpcPlacementSavedData.workshopOffset(data.get("huai")));
        assertNull(NpcPlacementSavedData.workshopOffset(new NpcPlacementSavedData.Placement(
                "huai", NpcPlacementSavedData.ABSOLUTE,12,0,-13)));
    }

    @Test void existingManualRegistrationsSurviveReloadAndStayInPlace() {
        for (String anchor : new String[]{"CENTER", NpcPlacementSavedData.ABSOLUTE}) {
            var data = new NpcPlacementSavedData();
            data.seedDefaults();
            var chosen = new NpcPlacementSavedData.Placement("dwarf_brom", anchor, 120, 7, -90);
            data.put(chosen);

            var loaded = NpcPlacementSavedData.load(data.save(new CompoundTag()));
            loaded.seedDefaults();

            assertEquals(chosen, loaded.get("dwarf_brom"));
            assertNull(NpcPlacementSavedData.workshopOffset(loaded.get("dwarf_brom")));
        }
    }

    @Test void anAlreadyMigratedTeacherKeepsItsWorkshopRegistrationAfterRestart() {
        var data = new NpcPlacementSavedData();
        data.seedDefaults();
        var workshop = new NpcPlacementSavedData.Placement("dwarf_brom", "CENTER", 62, -3, 51);
        data.put(workshop);

        var loaded = NpcPlacementSavedData.load(data.save(new CompoundTag()));
        loaded.seedDefaults();

        assertEquals(workshop, loaded.get("dwarf_brom"));
        assertNull(NpcPlacementSavedData.workshopOffset(loaded.get("dwarf_brom")));
    }
}
