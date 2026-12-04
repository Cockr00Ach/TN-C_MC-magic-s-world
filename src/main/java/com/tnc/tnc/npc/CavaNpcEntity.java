package com.tnc.tnc.npc;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.forge.ForgeJobData;
import com.tnc.tnc.warrior.forge.ForgeSession;
import com.tnc.tnc.warrior.forge.ForgeTeaching;
import com.tnc.tnc.warrior.forge.IslandSmithy;
import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * B. cava —— 铁匠老板（中立派系）。TN-C 第二个自己的 NPC。
 *
 * <p>剧情里他是槐的父亲：第一段第三场「一面没打完的盾」就在他的铁匠铺。
 * （见 {@code 剧情/开场_分离之后.md}；槐要出门历练，是他爹让去的。）
 *
 * <p>行为继承自 {@link TnDialogueNpc}，与 Self 完全一致；区别只有<b>皮肤</b>和<b>剧本</b>。
 */
public class CavaNpcEntity extends TnDialogueNpc {
    public static final String PREVIEW_SMITH_TAG = "tnc_forge_preview_smith";

    /** 剧本：{@code data/tnc/dialogues/cava.txt}（纯文本，编剧可直接改）。 */
    public static final ResourceLocation FIRST_DIALOGUE =
            ResourceLocation.fromNamespaceAndPath(TNMod.MODID, "cava");

    public CavaNpcEntity(EntityType<? extends CavaNpcEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions size) {
        return size.height * .8125f;
    }

    @Override
    public String skinName() {
        return "cava";
    }

    @Override
    public ResourceLocation dialogueId() {
        return FIRST_DIALOGUE;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!getTags().contains(PREVIEW_SMITH_TAG)) {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer visitor) {
                var held = visitor.getMainHandItem();
                if (held.is(WarriorForgeContent.BILLET) || held.getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem) {
                    var floor = IslandSmithy.floorCenter(visitor.serverLevel());
                    if (floor != null && blockPosition().closerThan(floor, 9)) {
                        var job = held.is(WarriorForgeContent.BILLET) ? ForgeJobData.from(held) : null;
                        visitor.sendSystemMessage(Component.literal("卡瓦：" + workshopAdvice(job)
                                + " 拿不准下一步，就问门边的布罗姆。"));
                        return InteractionResult.SUCCESS;
                    }
                }
            }
            return super.mobInteract(player, hand);
        }
        if (player instanceof ServerPlayer && hand == InteractionHand.MAIN_HAND) {
            player.sendSystemMessage(Component.literal("铁匠：先烧坯，再上砧，定形了才下水。想先练一锤？展示廊那四块坯子都烧好了，拿锤去试。"));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private static String workshopAdvice(ForgeSession job) {
        return String.join(" ", ForgeTeaching.lesson(job));
    }
}
