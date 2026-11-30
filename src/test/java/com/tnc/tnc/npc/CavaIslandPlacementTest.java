package com.tnc.tnc.npc;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.*;

class CavaIslandPlacementTest {
    @Test void placementUsesTheSavesIslandRouterForBothRealmAndLegacyWorlds() throws Exception {
        // Inspect the server entry point without starting a Minecraft world.
        var type = new ClassNode();
        try (var input = getClass().getResourceAsStream("/com/tnc/tnc/npc/NpcPlacementSavedData.class")) {
            assertNotNull(input);
            new ClassReader(input).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        var placement = type.methods.stream().filter(method -> method.name.equals("ensureOne")).findFirst().orElseThrow();
        boolean usesIslandRouter = false;
        for (var instruction : placement.instructions) {
            if (instruction instanceof FieldInsnNode field && field.owner.equals("net/minecraft/world/level/Level")) {
                assertNotEquals("OVERWORLD", field.name, "Realm saves keep their anchored smith in Skyhaven");
            }
            if (instruction instanceof MethodInsnNode method && method.owner.equals("com/tnc/tnc/world/SkyIslandWorlds")
                    && method.name.equals("island")) usesIslandRouter = true;
        }
        assertTrue(usesIslandRouter, "Placement must follow the same saved dimension choice as the workshop");
    }
}
