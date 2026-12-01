package com.tnc.tnc.npc;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.forge.ForgeJobData;
import com.tnc.tnc.warrior.forge.ForgeSession;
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
                if (held.is(WarriorForgeContent.BILLET) || held.is(WarriorForgeContent.HAMMER)) {
                    var floor = IslandSmithy.floorCenter(visitor.serverLevel());
                    if (floor != null && blockPosition().closerThan(floor, 9)) {
                        var job = held.is(WarriorForgeContent.BILLET) ? ForgeJobData.from(held) : null;
                        visitor.sendSystemMessage(Component.literal("卡瓦：" + workshopAdvice(job)
                                + " 门口的布罗姆带入门课，右键他能看完整流程和柄件配方。"));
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
        if (job == null) return "头一炉做剑，带四块铁锭和一块煤。面向铺子，左手是炉，中间是砧，右手是水槽。拿着坯子来，我给你看下一手。";
        return switch (job.stage) {
            case HEATING -> "把坯子送进左炉，空手鼓风。烧到六百五十至八百五十之间就夹出来。";
            case SHAPING -> job.heat < 650 ? "坯子凉了。放回左炉，等钢烧热再落锤。"
                    : "把" + job.pattern.title + "放上中间的砧。照亮起的那一段打，还差" + (12 - job.strokes) + "锤。";
            case QUENCHING -> "把坯放进右手水槽。潜行持锤右键，调到「" + job.pattern.poseName() + "」。站直，持锤按住入水，水纹收紧再松手。";
            case ASSEMBLY -> {
                var grip = switch (job.pattern) {
                    case JIAN -> "剑柄";
                    case MACE -> "锤柄";
                    default -> "长柄";
                };
                yield "火色退净了。带上" + grip + "回砧，对准中段，持锤压住约一秒再松开。";
            }
            case READY -> "做好了，空手从砧上取回来。";
        };
    }
}
