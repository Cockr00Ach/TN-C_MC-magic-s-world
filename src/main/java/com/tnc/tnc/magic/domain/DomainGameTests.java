package com.tnc.tnc.magic.domain;

import com.tnc.tnc.magic.StaticCharge;
import com.tnc.tnc.magic.fire.FireHeat;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("tncfirerefine")
@PrefixGameTestTemplate(false)
public final class DomainGameTests {
    private static final String TEMPLATE = "fireball_test_empty";
    private static void open(GameTestHelper h, ServerPlayer p, String path) {
        h.assertTrue(DomainService.cast(p, ResourceLocation.fromNamespaceAndPath("tnc", path)), "Cast failed: " + path);
        h.assertTrue(DomainSpells.active(p) == DomainSpells.byPath(path), "Wrong active domain: " + path);
    }

    private static ServerPlayer caster(GameTestHelper h, Vec3 at) {
        // GameTestHelper's built-in mock hardcodes isCreative=true/isSpectator=false,
        // so it cannot verify survival self-damage or spectator cancellation.
        ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(),
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Domain"+UUID.randomUUID().toString().substring(0,8)));
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(player.server,
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {}
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet, net.minecraft.network.PacketSendListener listener) {}
        };
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(false);
        player.setPos(at);
        h.getLevel().addNewPlayer(player);
        h.assertTrue(player.level() == h.getLevel(), "Mock caster must belong to this real test level");
        h.assertTrue(h.getLevel().getEntity(player.getUUID()) == player,
                "Production hand resolves its caster through the actual UUID entity table");
        h.assertTrue(!player.isCreative() && !player.isSpectator(), "Safety fixture is a real survival player");
        return player;
    }

    private static Zombie enemy(GameTestHelper h, Vec3 at) {
        Zombie target = EntityType.ZOMBIE.create(h.getLevel());
        h.assertTrue(target != null, "Zombie fixture must be registered");
        target.setPos(at); target.setNoAi(true); target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        target.setHealth(100);
        h.assertTrue(h.getLevel().addFreshEntity(target), "Enemy must enter the real level");
        return target;
    }

    private static DomainField field(GameTestHelper h, ServerPlayer player) {
        var fields = h.getLevel().getEntitiesOfClass(DomainField.class, player.getBoundingBox().inflate(15),
                f -> !f.isRemoved() && f.ownerId() == player.getId());
        h.assertTrue(fields.size() == 1, "Expected one registered field, got " + fields.size());
        return fields.get(0);
    }

    @GameTest(template=TEMPLATE, batch="seven_domains")
    public static void domainsReplaceOldAttacksAndTrackRealRecipients(GameTestHelper h) {
        Vec3 at = h.absoluteVec(new Vec3(7.5,3,7.5));
        ServerPlayer owner = caster(h, at), ally = caster(h, at.add(1,0,0));
        Zombie target = enemy(h, at.add(-3,0,0)), corner = enemy(h, at.add(6,0,6));
        try {
            open(h, owner, DomainSpells.WATER);
            h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !corner.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Water must respect the circle, not its bounding box");
            h.assertTrue(ally.hasEffect(MobEffects.MOVEMENT_SPEED) && field(h,owner).targets().length >= 6,
                    "Server did not mark both friendly wakes and the enemy ripple");
            var water = field(h,owner);
            owner.setPos(at.add(0,0,2));
            DomainService.tickDomain(owner);
            h.assertTrue(water.position().distanceToSqr(owner.position()) < .001, "Boundary didn't move");
            open(h, owner, DomainSpells.WIND);
            h.assertTrue(water.isRemoved() && ally.hasEffect(MobEffects.JUMP) && ally.hasEffect(MobEffects.SLOW_FALLING),
                    "Switch left the old field or missed wind buffs");
            open(h, owner, DomainSpells.EARTH);
            h.assertTrue(owner.getAbsorptionAmount()>ally.getAbsorptionAmount() && ally.getAbsorptionAmount()>0,
                    "Earth shield ignored the group");
            open(h, owner, DomainSpells.LIGHTNING);
            h.assertTrue(target.hasEffect(StaticCharge.effect()) && !corner.hasEffect(StaticCharge.effect()), "No real charge");
            open(h, owner, DomainSpells.DARK);
            h.assertTrue(target.hasEffect(MobEffects.BLINDNESS) && ally.hasEffect(MobEffects.BLINDNESS)
                    && !owner.hasEffect(MobEffects.BLINDNESS), "Incorrect blindness recipients");
            h.assertTrue(target.getHealth() == 100, "Support domains must not deal the old passive damage");
            open(h, owner, DomainSpells.FIRE);
            h.assertTrue(FireHeat.of(target) >= 10 && FireHeat.of(corner)==0, "Fire must use the detonation heat pool");
            var fire = field(h,owner);
            owner.removeAllEffects();
            DomainService.tickDomain(owner);
            h.assertTrue(fire.isRemoved() && DomainSpells.active(owner)==null, "Dispel resurrected the field");
        } finally {
            DomainService.forget(owner.getUUID());
            FireHeat.clear(target); FireHeat.clear(corner);
            target.discard(); corner.discard(); owner.discard(); ally.discard();
        }
        h.succeed();
    }

    @GameTest(template=TEMPLATE, batch="domain_light")
    public static void lightHasTwoIndependentSingleUses(GameTestHelper h) {
        Vec3 at = h.absoluteVec(new Vec3(7.5,3,7.5));
        ServerPlayer owner = caster(h,at), ally = caster(h,at.add(2,0,0));
        try {
            open(h,owner,DomainSpells.LIGHT);
            ally.addEffect(new MobEffectInstance(MobEffects.POISON, 50));
            h.assertTrue(!ally.hasEffect(MobEffects.POISON), "First debuff passed");
            ally.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50));
            h.assertTrue(ally.hasEffect(MobEffects.WEAKNESS), "Debuff immunity refilled");
            float hp = ally.getHealth();
            // A newly added ServerPlayer rejects normal hits before Forge's hurt event for 60 ticks.
            // This source bypasses *vanilla* spawn protection, not the domain event.
            ally.hurt(ally.damageSources().fellOutOfWorld(), 2);
            h.assertTrue(ally.getHealth()==hp, "First hit passed");
            DomainService.tickDomain(owner);
            int[] marks = field(h,owner).targets();
            boolean spent = false;
            for (int i=0; i<marks.length; i+=2)
                if (marks[i]==ally.getId()) spent = marks[i+1]==DomainField.ALLY;
            h.assertTrue(spent, "Both charges must be consumed and disappear from the visual state");
            ally.invulnerableTime=0;
            ally.hurt(ally.damageSources().fellOutOfWorld(), 2);
            h.assertTrue(ally.getHealth()<hp, "Shield refilled");
        } finally {
            DomainService.forget(owner.getUUID());
            owner.discard(); ally.discard();
        }
        h.succeed();
    }
}
