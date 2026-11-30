package com.tnc.tnc.npc;

import com.tnc.tnc.TNMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

/**
 * 矮人 NPC 的共用底盘：小个子、宽肩膀、铁匠铺那一套。
 *
 * <p>卡瓦（{@link CavaNpcEntity}）是第一只矮人，他的体型/站姿/眼睛高度都是手调的；这里把
 * 那几条规则抽出来，子类只需要给一个 id，就能得到"同款身材 + 自己的皮肤 + 自己的剧本"：
 *
 * <ul>
 *   <li>皮肤：{@code textures/entity/<id>_bedrock.png}（256×256，给烘焙模型用）
 *       和 {@code textures/entity/<id>.png}（64×64，给通用 NPC 渲染器兜底）；</li>
 *   <li>剧本：{@code data/tnc/dialogues/<id>.txt}。</li>
 * </ul>
 *
 * <p>模型一律复用 {@code geo/entity/cava.geo.json} 那套方块 UV —— 矮人只有一张脸，
 * 换的是衣服颜色，不是几何。见 {@code CavaSmithRenderer#create(context, skin)}。
 */
public abstract class DwarfNpcEntity extends TnDialogueNpc {

    private final String id;

    protected DwarfNpcEntity(EntityType<? extends DwarfNpcEntity> type, Level level, String id) {
        super(type, level);
        this.id = id;
    }

    /** 皮肤/剧本共用的短 id，例如 {@code dwarf_brom}。 */
    public String id() {
        return id;
    }

    @Override
    public String skinName() {
        return id;
    }

    @Override
    public ResourceLocation dialogueId() {
        return ResourceLocation.fromNamespaceAndPath(TNMod.MODID, id);
    }

    /** 和卡瓦一致：眼睛在身高的 81.25% 处（矮人躯干短、头大，用默认值会显得脖子太长）。 */
    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * .8125f;
    }
}
