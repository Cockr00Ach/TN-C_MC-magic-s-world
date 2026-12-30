package com.tnc.tnc.npc;

import com.tnc.tnc.dialogue.DialogueLoader;
import com.tnc.tnc.dialogue.DialogueNetwork;
import com.tnc.tnc.dialogue.DialoguePicker;
import com.tnc.tnc.dialogue.DialogueProgress;
import com.tnc.tnc.dialogue.DialogueScript;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * 剧情 NPC 的公共基类 —— 站着不动、不会消失、杀不死、右键对话。
 *
 * <p>把 Self / cava / riggen 这些**只有皮肤和剧本不同**的 NPC 共用的部分收在这里，
 * 每个 NPC 子类只要给两样东西：
 * <ul>
 *   <li>{@link #skinName()} —— 贴图文件名（{@code textures/entity/<名字>.png}）</li>
 *   <li>{@link #dialogueId()} —— 剧本 id（{@code data/tnc/dialogues/<名字>.txt}）</li>
 * </ul>
 *
 * <h2>"不许消失"的四条路（都是踩过才知道的）</h2>
 * 原版/Forge 会让生物消失的路径有四条，这里**逐条堵死**：
 * <ol>
 *   <li>{@link #removeWhenFarAway} —— 玩家走远</li>
 *   <li>{@link #isPersistenceRequired} —— 距离卸载的总开关</li>
 *   <li>{@link #requiresCustomPersistence} —— Forge 给自定义实体的钩子</li>
 *   <li>{@link #shouldDespawnInPeaceful} —— ★ 和平难度下会被 discard()，最容易漏</li>
 * </ol>
 */
public abstract class TnDialogueNpc extends PathfinderMob {

    protected TnDialogueNpc(EntityType<? extends TnDialogueNpc> type, Level level) {
        super(type, level);
        // 生成即钉死持久化标志位（不只靠方法返回值）
        this.setPersistenceRequired();
    }

    /** 贴图文件名（不含路径与扩展名）：{@code assets/tnc/textures/entity/<名字>.png}。 */
    public abstract String skinName();

    /** 剧本 id：{@code data/tnc/dialogues/<名字>.txt}。 */
    public abstract ResourceLocation dialogueId();

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    // ------------------------------------------------------------------ 不许消失

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public void remove(net.minecraft.world.entity.Entity.RemovalReason reason) {
        if (!this.level().isClientSide
                && reason != RemovalReason.UNLOADED_TO_CHUNK
                && reason != RemovalReason.CHANGED_DIMENSION) {
            com.mojang.logging.LogUtils.getLogger().warn(
                    "TN-C npc: {} removed! reason={} pos={} (persistent={})",
                    skinName(), reason, this.blockPosition(), this.isPersistenceRequired());
        }
        super.remove(reason);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!this.level().isClientSide) {
            // 穿上这个 NPC 该有的装备（盔甲层已在 TnNpcRenderer 里挂好，穿上就看得见）。
            // 只做一次：原版实体加入世界只调用一次，读档不会重穿。
            TnNpcEquipment.equip(this);
            com.mojang.logging.LogUtils.getLogger().info(
                    "TN-C npc: {} added at {} (dim={})",
                    skinName(), this.blockPosition(), this.level().dimension().location());
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        // 创造模式可以打掉（放错了要能清），其他伤害免疫
        if (source.getEntity() instanceof Player player && player.isCreative()) {
            return super.hurt(source, amount);
        }
        return false;
    }

    // ------------------------------------------------------------------ 对话

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        // Keep the speaker visually engaged during the whole dialogue. The old scripts
        // opened correctly but NPCs kept their idle heading, which made introductions
        // feel detached from the player.
        this.lookAt(serverPlayer, 30.0F, 30.0F);
        // 服务端决定播哪条剧本，再把整条推给客户端（原因见 DialoguePackets 的注释）。
        // ★ 2026-09-29：不再固定播 dialogueId() —— 交给 DialoguePicker 按**任务进度**挑：
        //   同一个 NPC 写了 self / self_02 / self_03 …，序号大的门槛不满足就往下回落。
        //   这样"做完第一个任务才能听到那句话"是剧本文件里写门槛，不用改 Java ✓。
        //
        // ⚠️ 挑剧本用的是 **scriptPrefix()（= 剧本名前缀）**，**不是 skinName()** ✗ ——
        //   这两个**不一定同名**：庄鹊让的皮肤叫 `zhuangquerang_humanoid`
        //   （64×64 降级皮肤，名里带 _humanoid 是故意的），剧本却叫 `zhuangquerang`。
        //   早先这里传了 skinName() ⇒ 她右键时**一条剧本都匹配不到**、完全没法对话
        //   （日志原话：`DialoguePicker: no script at all for npc 'zhuangquerang_humanoid'`）。
        Optional<DialogueScript> script = DialoguePicker.pickFor(serverPlayer, scriptPrefix());
        if (script.isEmpty()) {
            player.displayClientMessage(Component.literal(
                    "\u00a7c[TN-C] \u5267\u672c\u52a0\u8f7d\u5931\u8d25\uff1a" + dialogueId()
                            + "\uff08\u770b\u65e5\u5fd7\uff09"), false);
            return InteractionResult.SUCCESS;
        }
        var selected=script.get();if(this instanceof SelfNpcEntity)selected=com.tnc.tnc.adventure.TownServices.introduce(serverPlayer,selected);
        DialogueNetwork.openFor(serverPlayer, selected, this.getUUID());
        return InteractionResult.SUCCESS;
    }

    /**
     * 这个 NPC 的**剧本名前缀** —— 决定 {@code data/tnc/dialogues/} 下哪些文件归他。
     *
     * <p>默认取 {@link #dialogueId()} 的路径段（{@code tnc:zhuangquerang} → {@code zhuangquerang}）✓。
     * 想换个前缀的 NPC 可以覆盖它 —— 但**永远不要用 skinName() 顶替** ✗：
     * 皮肤名是贴图文件名，剧本名是剧本文件名，两者是两回事（见 {@link #mobInteract} 的说明）。
     */
    protected String scriptPrefix() {
        return dialogueId().getPath();
    }

    /**
     * 这个玩家是否已经看过 {@link #dialogueId()} 那条剧本（给任务/条件判断用）。
     *
     * <p>⚠️ 注意：玩家实际看到的可能是 {@code DialoguePicker} 挑出来的**另一段**
     * （{@code self_02} 之类），不一定是 {@code dialogueId()} ✓。
     * 这个方法保留原语义（专指"首场"），需要"看过任意一段"时用
     * {@link DialogueProgress#hasSeen} 配具体 id。
     */
    public boolean playerHasSeen(ServerPlayer player) {
        return DialogueProgress.hasSeen(player, dialogueId());
    }
}
