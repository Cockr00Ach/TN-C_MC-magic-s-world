package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.warrior.WarriorAnimation;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;

import static org.junit.jupiter.api.Assertions.*;

/** Replays the real pose entry with equipment and client state supplied without a game world. */
public class WarriorFirstPersonPoseTest {
    @Test void unclassifiedBladeDoesNotInheritThePreviousWeaponsChargePose() throws Exception {
        // An untagged axe and a bronze sword in flight both have a blade but no combat family.
        // The server's prior charge can still be present in the client animation mirror.
        for (boolean left : new boolean[]{false, true}) {
            var pose = seededPose();
            var before = new org.joml.Matrix4f(pose.last().pose());
            var normals = new org.joml.Matrix3f(pose.last().normal());
            assertDoesNotThrow(() -> replay(null, left, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, pose));
            assertEquals(before, pose.last().pose());
            assertEquals(normals, pose.last().normal());
        }
    }

    @Test void classifiedSwordStillUsesTheLiveChargePoseForEitherMainHand() throws Exception {
        for (boolean left : new boolean[]{false, true}) {
            var pose = seededPose();
            var before = new org.joml.Matrix4f(pose.last().pose());
            replay(WarriorWeaponFamily.LONGSWORD, left, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, pose);
            assertNotEquals(before, pose.last().pose(), "A valid held sword must keep its charge animation");
        }
    }

    @Test void inventoryRenderingKeepsItsOriginalPose() throws Exception {
        var pose = seededPose();
        var before = new org.joml.Matrix4f(pose.last().pose());
        replay(WarriorWeaponFamily.LONGSWORD, false, ItemDisplayContext.GUI, pose);
        assertEquals(before, pose.last().pose());
    }

    private static PoseStack seededPose() {
        var pose = new PoseStack();
        pose.translate(.2, -.1, .35);
        pose.scale(.8f, .9f, 1.1f);
        return pose;
    }

    public static WarriorAnimationClient.Active charging(int entityId) {
        return new WarriorAnimationClient.Active(WarriorAnimation.SWORD_CHARGE, 0, 20, true);
    }

    // The charge regression uses neither authored swings nor live walk/stance data.
    public static WarriorComboAnimations.Clip noSwing(WarriorAnimationClient.Active active, ItemStack stack) {
        return null;
    }

    public static void stillAvatar(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                   boolean left, WarriorWeaponFamily family, float influence, PoseStack pose) {}

    private static void replay(WarriorWeaponFamily family, boolean left, ItemDisplayContext context,
                               PoseStack pose) throws Exception {
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        try (var input = WarriorFirstPersonPose.class.getResourceAsStream("WarriorFirstPersonPose.class")) {
            assertNotNull(input);
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override public MethodVisitor visitMethod(int access, String name, String desc,
                                                            String signature, String[] exceptions) {
                    return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                        @Override public void visitFieldInsn(int opcode, String owner, String name, String desc) {
                            if (owner.equals("net/minecraft/client/Minecraft") && name.equals("player")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitInsn(Opcodes.ACONST_NULL);
                            } else if (owner.equals("net/minecraftforge/registries/ForgeRegistries") && name.equals("ITEMS")) {
                                super.visitInsn(Opcodes.ACONST_NULL);
                            } else super.visitFieldInsn(opcode, owner, name, desc);
                        }

                        @Override public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean itf) {
                            if (owner.equals("net/minecraft/client/Minecraft") && name.equals("getInstance")) {
                                super.visitInsn(Opcodes.ACONST_NULL);
                            } else if (owner.equals("net/minecraft/client/Minecraft") && name.equals("getFrameTime")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitInsn(Opcodes.FCONST_0);
                            } else if (owner.equals("com/tnc/tnc/warrior/WarriorWeapons") && name.equals("bladed")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitInsn(Opcodes.ICONST_1);
                            } else if (owner.equals("com/tnc/tnc/warrior/WarriorWeapons") && name.equals("family")) {
                                super.visitInsn(Opcodes.POP);
                                if (family == null) super.visitInsn(Opcodes.ACONST_NULL);
                                else super.visitFieldInsn(Opcodes.GETSTATIC, "com/tnc/tnc/warrior/WarriorWeaponFamily",
                                        family.name(), "Lcom/tnc/tnc/warrior/WarriorWeaponFamily;");
                            } else if (owner.equals("net/minecraft/world/entity/LivingEntity") && name.equals("getMainArm")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitFieldInsn(Opcodes.GETSTATIC, "net/minecraft/world/entity/HumanoidArm",
                                        (left ? HumanoidArm.LEFT : HumanoidArm.RIGHT).name(), "Lnet/minecraft/world/entity/HumanoidArm;");
                            } else if (name.equals("getId") && owner.startsWith("net/minecraft/world/entity/")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitInsn(Opcodes.ICONST_0);
                            } else if (owner.equals("com/tnc/tnc/warrior/client/WarriorAnimationClient") && name.equals("active")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "com/tnc/tnc/warrior/client/WarriorFirstPersonPoseTest",
                                        "charging", desc, false);
                            } else if (owner.equals("com/tnc/tnc/warrior/client/WarriorChargeVisual") && name.equals("scale")) {
                                super.visitInsn(Opcodes.POP2);
                                super.visitInsn(Opcodes.FCONST_1);
                            } else if (owner.equals("com/tnc/tnc/warrior/client/WarriorMartialClips") && name.equals("clip")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(WarriorFirstPersonPoseTest.class),
                                        "noSwing", desc, false);
                            } else if (owner.equals("com/tnc/tnc/warrior/client/WarriorCarryView") && name.equals("apply")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(WarriorFirstPersonPoseTest.class),
                                        "stillAvatar", desc, false);
                            } else if (owner.equals("net/minecraft/world/item/ItemStack") && name.equals("getItem")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitInsn(Opcodes.ACONST_NULL);
                            } else if (owner.equals("net/minecraftforge/registries/IForgeRegistry") && name.equals("getKey")) {
                                super.visitInsn(Opcodes.POP2);
                                super.visitInsn(Opcodes.ACONST_NULL);
                            } else super.visitMethodInsn(opcode, owner, name, desc, itf);
                        }
                    };
                }
            }, 0);
        }
        Class<?> replay = java.lang.invoke.MethodHandles.lookup()
                .defineHiddenClass(writer.toByteArray(),true).lookupClass();
        replay.getMethod("apply", LivingEntity.class, ItemStack.class, ItemDisplayContext.class, boolean.class, PoseStack.class)
                .invoke(null, null, null, context, left, pose);
    }
}
