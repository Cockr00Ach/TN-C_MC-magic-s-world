package com.tnc.tnc.warrior.forge;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.ForgeRegistries;

/** One physical workpiece, one owner, no menus, no passive automation. */
public final class WarriorForgeEntity extends BlockEntity {
    public ItemStack work = ItemStack.EMPTY;
    public ForgeSession session;
    public UUID owner;
    public int selected, water, pose;
    private ResourceLocation selectedDesign;
    public long lastImpact = -1000, divineAt = -1000;
    public static final int ASSEMBLY_SHOW_TICKS = 44;
    public long assemblyShowAt = -1000;
    public ItemStack assemblyDisplay = ItemStack.EMPTY;
    public ForgeSession assemblyForm;
    public double impactU = .5;
    public int impactZone = 1;
    public double impactScore;
    public boolean impactHeavy;
    public long lastHoldStart = -1000, lastLift = -1000;
    public int liftTicks;
    public ForgeMaterial selectedMaterial = ForgeMaterial.SPIRIT;
    public int holdTicks;
    public boolean holding;
    private boolean slow;
    private final AnvilWorkShelf shelf = new AnvilWorkShelf();
    private long absentSince = -1;
    private int visibleShelfCount;
    private boolean publicAnvil;
    private net.minecraft.world.phys.shapes.VoxelShape billetOutline;
    private ForgeSession outlineSession;
    private int outlineStrokes;
    private net.minecraft.core.Direction outlineFacing;

    net.minecraft.world.phys.shapes.VoxelShape anvilOutline() {
        var facing = getBlockState().getValue(WarriorForgeBlock.FACING);
        if (session == null || session.stage != ForgeSession.Stage.SHAPING || session.strokes >= session.limit()) {
            return ForgeAnvilShape.base(facing);
        }
        if (session != outlineSession || outlineStrokes != session.strokes || outlineFacing != facing) {
            billetOutline = ForgeAnvilShape.withBillet(facing, session);
            outlineSession = session;
            outlineStrokes = session.strokes;
            outlineFacing = facing;
        }
        return billetOutline;
    }

    public boolean isPublicAnvil() {
        return level instanceof ServerLevel server
                ? kind() == WarriorForgeBlock.Kind.ANVIL && IslandSmithy.isPublicAnvilPosition(server, worldPosition)
                : publicAnvil;
    }

    public int storedWorkCount() {
        return level != null && level.isClientSide ? visibleShelfCount : shelf.size();
    }

    public boolean hasStoredWork(UUID maker) {
        return shelf.contains(maker);
    }

    public WarriorForgeEntity(BlockPos p, BlockState s) { super(WarriorForgeContent.ENTITY, p, s); }
    public WarriorForgeBlock.Kind kind() { return ((WarriorForgeBlock)getBlockState().getBlock()).kind; }
    public boolean mayUse(ServerPlayer p) {
        return (owner == null || owner.equals(p.getUUID())) && canReach(p);
    }
    private boolean canReach(ServerPlayer p) {
        return level == p.serverLevel() && p.isAlive() && !p.isSpectator()
                && p.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 36
                && !com.tnc.tnc.combat.DownedCombat.isDowned(p)
                && (!com.tnc.tnc.home.TownProtection.denied(p, worldPosition)
                    || (level == p.serverLevel() && IslandSmithy.isPublicStation(p.serverLevel(), worldPosition)));
    }
    public static int zone(double localX) { return Math.max(0, Math.min(2, (int)(localX * 3))); }
    private int aimedZone(ServerPlayer p) {
        var hit = p.pick(5, 1, false);
        if (!(hit instanceof BlockHitResult b) || b.getType() != HitResult.Type.BLOCK
                || !b.getBlockPos().equals(worldPosition)) return -1;
        // Only an anvil stroke needs a blade region. The hearth and bath are single controls.
        if (kind() != WarriorForgeBlock.Kind.ANVIL) return 1;
        double x = WarriorForgeBlock.localX(getBlockState(), worldPosition, b.getLocation());
        if (!billetHit(b.getLocation())) return -1;
        return session == null ? zone(x) : session.pattern.zoneAt(x, session.profileStep());
    }
    boolean billetHit(Vec3 hit) {
        if (session == null || !session.handForged || session.stage != ForgeSession.Stage.SHAPING) return true;
        double x = WarriorForgeBlock.localX(getBlockState(),worldPosition,hit);
        double u = (x-session.pattern.workStart(session.profileStep()))/session.pattern.workLength(session.profileStep());
        if (u < 0 || u > 1 || hit.y-worldPosition.getY() < ForgeBilletSection.ANVIL_FACE - .016) return false;
        var facing=getBlockState().getValue(WarriorForgeBlock.FACING);
        double z = .5 - (hit.x-worldPosition.getX()-.5)*facing.getStepX()
                - (hit.z-worldPosition.getZ()-.5)*facing.getStepZ();
        var section=ForgeBilletSection.at(session,(float)u);
        return z >= section.far().z()-.05 && z <= section.near().z()+.05;
    }

    boolean watching(ServerPlayer p) { return aimedZone(p) >= 0; }

    public ResourceLocation selectedWeaponId() {
        // Old stations saved only the index of one of the four workpiece profiles.
        return selectedDesign == null ? WarriorForgeContent.id(ForgePattern.values()[selected].item) : selectedDesign;
    }

    private static CompoundTag smithPreferences(ServerPlayer player) {
        var root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG, 10)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static ResourceLocation getCommissionDesign(ServerPlayer player) {
        String saved = smithPreferences(player).getString("TncForgeDesign");
        var design = saved.isEmpty() ? null : ResourceLocation.tryParse(saved);
        return design == null ? WarriorForgeContent.id("yue_bronze_jian") : design;
    }

    public static ForgeMaterial getCommissionMaterial(ServerPlayer player) {
        return ForgeMaterial.RADIANT.name().equals(smithPreferences(player).getString("TncForgeMaterial"))
                ? ForgeMaterial.RADIANT : ForgeMaterial.SPIRIT;
    }

    static void remember(ServerPlayer smith, ForgeWeaponCatalog.Entry entry) {
        smithPreferences(smith).putString("TncForgeDesign", entry.id().toString());
        ForgeDesignNetwork.syncPreferences(smith);
    }

    public boolean selectDesign(ServerPlayer smith, ResourceLocation id) {
        if (kind() != WarriorForgeBlock.Kind.HEARTH || !canReach(smith)) return false;
        var entry = ForgeWeaponCatalog.find(id);
        if (!ForgeBlueprints.require(smith,entry)) return false;
        remember(smith,entry);
        if (work.isEmpty()) {
            selectedDesign = entry.id();
            selected = entry.pattern().ordinal();
            changed();
        }
        smith.displayClientMessage(net.minecraft.network.chat.Component.literal("已选 ")
                .append(entry.title()).append(" · 投入 " + entry.pattern().iron + " 块铁料" + entry.extraCost()), true);
        return true;
    }

    public void interact(ServerPlayer p, BlockHitResult hit) {
        var hand = p.getMainHandItem();
        if (!canReach(p)) { tell(p, "当前无法操作这个工位"); return; }
        if (kind() == WarriorForgeBlock.Kind.HEARTH && p.isShiftKeyDown()) {
            if (hand.isEmpty()) {
                ForgeDesignNetwork.open(p,this);
                return;
            }
            if (isSpiritIron(hand)) {
                var next = getCommissionMaterial(p) == ForgeMaterial.RADIANT ? ForgeMaterial.SPIRIT : ForgeMaterial.RADIANT;
                smithPreferences(p).putString("TncForgeMaterial",next.name());
                ForgeDesignNetwork.syncPreferences(p);
                if (work.isEmpty()) {
                    selectedMaterial = next;
                    changed();
                }
                tell(p,next == ForgeMaterial.RADIANT ? "下一炉 · 曜纹复合坯，投灵纹铁时另收 2 个曜纹金" : "下一炉 · 灵纹铁");
                return;
            }
        }
        if (shelf.contains(p.getUUID())) {
            if (hand.isEmpty()) {
                var item = shelf.claim(p.getUUID());
                changed();
                giveWork(p, item);
                sound(SoundEvents.CHAIN_HIT, .32f, 1.18f);
                tell(p, "已领回你寄存的工件");
                return;
            }
            tell(p, "架上还有你的物件，先空手右键领回。");
            return;
        }
        if (owner != null && !owner.equals(p.getUUID())) {
            tell(p, isPublicAnvil() ? "砧上有人作业。制作者离开砧边超过 12 格约一分钟，工件会自动寄存。"
                    : "工件仍由原制作者操作");
            return;
        }
        if (kind() == WarriorForgeBlock.Kind.HEARTH && !hand.isEmpty()) {
            var pearl = ForgeSpirit.pearl(hand);
            if (pearl != null) {
                if (work.isEmpty() || session == null || !p.getUUID().equals(owner)) {
                    tell(p,"请先投入自己的铁料，再放幻兽珠"); return;
                }
                if (!session.infuse(pearl)) {
                    tell(p,session.spirit == null ? "初火已封 · 复热不能补珠" : "已融入" + session.spirit.title + " · 每坯限一珠");
                    return;
                }
                hand.shrink(1);
                changed();
                sound(SoundEvents.AMETHYST_BLOCK_CHIME,.9f,1.2f);
                ForgeQuest.INFUSE.award(p);
                tell(p,pearl.title+"幻兽珠已熔入 · 取坯后继续锻造");
                return;
            }
        }
        if (kind() == WarriorForgeBlock.Kind.BELLOWS) {
            var furnace = adjacentHearth();
            if (furnace == null || furnace.session == null) { tell(p,"先持铁料右键旁边的赤膛炉"); return; }
            if (!furnace.mayUse(p)) { tell(p,"请由开炉的铁匠压风箱"); return; }
            if (furnace.session.pump()) {
                lastImpact = level.getGameTime();
                furnace.changed(); changed();
                sound(SoundEvents.FIRECHARGE_USE,.42f,.76f);
                ((ServerLevel)level).sendParticles(ParticleTypes.FLAME,furnace.worldPosition.getX()+.5,
                        furnace.worldPosition.getY()+1,furnace.worldPosition.getZ()+.5,7,.14,.08,.14,.025);
            }
            return;
        }
        if (kind() == WarriorForgeBlock.Kind.PRESS) { useStand(p,hand); return; }
        if (hand.isEmpty() && work.isEmpty() && shelf.size() > 0) {
            tell(p, "架上没有你的寄存件。砧面空着，持坯右键即可开工。");
            return;
        }
        if ((hand.getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem)) {
            if (p.isShiftKeyDown()) {
                if (work.isEmpty()) { slow = !slow; tell(p, slow ? "慢速练习：窗口放宽，最高品质不受限" : "标准操作节奏"); changed(); }
                else if (kind() == WarriorForgeBlock.Kind.BATH) { pose = (pose + 1) % 4; tell(p, "入水姿态：" + ForgePattern.values()[pose].poseName()); changed(); }
                else if (session != null && !session.handForged && session.stage == ForgeSession.Stage.SHAPING && session.strokes == 12) {
                    boolean repaired = session.correct(session.pattern.zoneAt(WarriorForgeBlock.localX(getBlockState(), worldPosition, hit.getLocation()), session.profileStep()));
                    tell(p, repaired ? "偏斜已修正；还可修正 " + (2-session.corrections) + " 次" : "这里没有可修偏斜，或已用完两次修正"); changed();
                }
            }
            return;
        }
        if (kind() == WarriorForgeBlock.Kind.BATH && hand.is(Items.WATER_BUCKET)) {
            if (!work.isEmpty()) { tell(p, "先取出工件，再换槽液"); return; }
            if (!p.isCreative()) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            water = 10; changed(); sound(SoundEvents.BUCKET_EMPTY, 1, 1); tell(p, "清水已添满 · 可淬火10次"); return;
        }
        if (work.isEmpty() && hand.is(WarriorForgeContent.BILLET)) {
            if (!accept(p, hand)) tell(p, "这件工件不属于你，或当前工序不适合此工位");
            return;
        }
        if (!work.isEmpty()) {
            if (!hand.isEmpty()) { tell(p, "使用锻造锤操作；空手右键取出工件"); return; }
            if (kind() == WarriorForgeBlock.Kind.HEARTH && session != null && session.stage == ForgeSession.Stage.HEATING) {
                if (!session.handForged && session.heat < 650) {
                    if (session.pump()) { sound(SoundEvents.FIRECHARGE_USE, .6f, .7f); changed(); }
                    tell(p, "风箱提温 · 热度 " + session.heat + " / 可锻650～850"); return;
                }
                if (!session.takeFromFire()) return;
                if (!session.reheatingForQuench) ForgeQuest.DRAW.award(p);
                if (session.handForged) {
                    if (session.reheatingForQuench) tell(p,"回炉取坯 · 保留火候 "+Math.round(session.heatScore)+" 分，送水槽重淬或直接装柄");
                    else ForgeResultBurst.heat(p,worldPosition,session.heatScore);
                }
                changed();
            }
            if (kind() == WarriorForgeBlock.Kind.ANVIL && session != null && session.stage == ForgeSession.Stage.SHAPING) {
                if (session.strokes == session.limit()) session.toQuench();
            }
            take(p); return;
        }
        if (kind() == WarriorForgeBlock.Kind.HEARTH) {
            var design = ForgeWeaponCatalog.find(getCommissionDesign(p));
            if (design == null) {
                tell(p,"原选兵器已不可用。潜行空手右键炉口，重新选择兵器");
                return;
            }
            var pattern = design.pattern();
            if (!ForgeBlueprints.require(p,design)) return;
            boolean basicBlank = design.rank()==1 && hand.is(WarriorForgeContent.CORES[1]);
            boolean advancedBlank = design.blank()!=null && hand.is(design.blank());
            if (advancedBlank && !p.isCreative() && count(p,Items.IRON_INGOT)<pattern.iron) { tell(p,"开炉还需铁锭 ×"+pattern.iron); return; }
            if (advancedBlank || basicBlank || ((hand.is(Items.IRON_INGOT) || isSpiritIron(hand)) && hand.getCount() >= pattern.iron)) {
                ForgeMaterial material = advancedBlank || basicBlank || hand.is(Items.IRON_INGOT) ? ForgeMaterial.BASE : getCommissionMaterial(p);
                Item gold = ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id("radiant_gold"));
                if (material == ForgeMaterial.RADIANT && !p.isCreative() && (gold == null || gold == Items.AIR || count(p, gold) < 2)) {
                    tell(p, "曜纹复合坯还需要曜纹金2份；本次未扣任何材料。潜行持灵纹铁右键可切回灵导"); return;
                }
                if (!p.isCreative() && design.blank() != null && count(p, design.blank()) < 1) {
                    tell(p, "缺少" + design.rank() + "级武器胚。制胚台合成：任意" + (design.rank()-1) + "级战士武器 + 金属 + 首领专属材料");
                    return;
                }
                var billet = new ItemStack(WarriorForgeContent.BILLET);
                var tag = billet.getOrCreateTag(); tag.putUUID("Maker", p.getUUID()); tag.putString("MakerName", p.getGameProfile().getName());
                tag.putUUID("WorkId", UUID.randomUUID());
                if (!p.isCreative()) {
                    if (design.blank() != null) consume(p, design.blank(), 1);
                    if (advancedBlank) consume(p,Items.IRON_INGOT,pattern.iron);
                    else hand.shrink(basicBlank ? 1 : pattern.iron);
                    if (material == ForgeMaterial.RADIANT) consume(p, gold, 2);
                }
                owner = p.getUUID();
                selectedDesign = design.id();
                selected = pattern.ordinal();
                selectedMaterial = getCommissionMaterial(p);
                session = new ForgeSession(pattern, material);
                session.selectWeapon(design.id());
                session.handForged = true;
                session.slow = slow;
                work = billet;
                ForgeQuest.FIRE.award(p);
                changed(); sound(SoundEvents.FLINTANDSTEEL_USE, .7f, 1); tell(p, "铁坯已入炉 · 右键风箱压过300°，游标到亮芯时空手取坯");
                return;
            }
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("当前 ").append(design.title())
                    .append(" · 持 " + pattern.iron + " 块铁料" + design.extraCost() + " 右键开炉"),true);
        } else tell(p, kind() == WarriorForgeBlock.Kind.BATH ? "水桶添液，放入已定形工件；潜行持锤换姿态" : "放入热坯；锤子短按轻敲、按住再松开重锤");
    }

    public WarriorForgeEntity adjacentHearth() {
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof WarriorForgeEntity furnace
                    && furnace.kind() == WarriorForgeBlock.Kind.HEARTH) return furnace;
        return null;
    }

    private void useStand(ServerPlayer p, ItemStack hand) {
        if (hand.isEmpty()) { take(p); return; }
        if (work.isEmpty()) {
            if (hand.is(WarriorForgeContent.SWORD_GRIP) || hand.is(WarriorForgeContent.LONG_GRIP) || hand.is(WarriorForgeContent.MACE_GRIP)) {
                assemblyDisplay = ItemStack.EMPTY;
                work = hand.split(1); owner = p.getUUID(); changed();
                ForgeQuest.GRIP.award(p);
                sound(SoundEvents.WOOD_PLACE,.6f,.8f); tell(p,"柄件已夹稳，持淬好的坯子右键插入");
            } else tell(p,"先把工作台做好的柄放进底座");
            return;
        }
        var job = ForgeJobData.from(hand);
        if (job != null) job.keepPreviousQuench();
        if (job == null || job.stage != ForgeSession.Stage.ASSEMBLY || !hand.getOrCreateTag().hasUUID("Maker")
                || !p.getUUID().equals(hand.getTag().getUUID("Maker"))) { tell(p,"持自己淬好的坯子插入，空手可取回柄件"); return; }
        var needed = job.pattern == ForgePattern.JIAN ? WarriorForgeContent.SWORD_GRIP :
                job.pattern == ForgePattern.MACE ? WarriorForgeContent.MACE_GRIP : WarriorForgeContent.LONG_GRIP;
        if (!work.is(needed)) { tell(p,"柄型不合：" + ForgeGuidePages.gripRecipe(job.pattern)); return; }
        var design = ForgeWeaponCatalog.find(job.weaponId());
        if (design == null) { tell(p, "这件坯子的兵器已不可用，仍可空手取回柄件"); return; }
        var item = design.item();
        job.assemble(ForgeSession.ASSEMBLY_IDEAL_TICKS,true);
        var result = item.getDefaultInstance().copyWithCount(1);
        ForgeWeaponData.finish(result,hand,job);
        ForgeQuest.finished(p,job);
        ForgeResultBurst.assemble(p.serverLevel(),worldPosition,job);
        hand.shrink(1);
        session = job; work = result;
        assemblyShowAt = level.getGameTime();
        assemblyDisplay = result.copyWithCount(1);
        if (job.quality() == ForgeQuality.PRIMORDIAL) divineAt = level.getGameTime();
        changed(); sound(SoundEvents.IRON_TRAPDOOR_CLOSE,.58f,1.35f);
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal(job.title() + " · " + job.quality().title
                + "  " + Math.round(job.score()) + " 分  |  " + summary()));
        take(p);
    }

    public boolean accept(ServerPlayer p, ItemStack billet) {
        if (shelf.contains(p.getUUID())) return false;
        if (!work.isEmpty() || !billet.hasTag() || !billet.getTag().hasUUID("Maker") || !billet.getTag().getUUID("Maker").equals(p.getUUID())) return false;
        var s = ForgeJobData.from(billet); if (s == null) return false;
        boolean appropriate = switch (kind()) {
            case BELLOWS, PRESS -> false;
            case HEARTH -> s.stage == ForgeSession.Stage.HEATING || s.stage == ForgeSession.Stage.SHAPING && s.heat < 650
                    || s.handForged && s.stage == ForgeSession.Stage.ASSEMBLY && s.quenched;
            case ANVIL -> s.stage == ForgeSession.Stage.SHAPING || !s.handForged && s.stage == ForgeSession.Stage.ASSEMBLY;
            case BATH -> s.stage == ForgeSession.Stage.QUENCHING || s.stage == ForgeSession.Stage.ASSEMBLY;
        };
        if (!appropriate) return false;
        if (kind() == WarriorForgeBlock.Kind.HEARTH && s.beginQuenchReheat())
            tell(p,"淬火坯已回炉。空手夹出，送回水槽。成功出水后换上新附魔。");
        if (kind() == WarriorForgeBlock.Kind.HEARTH && s.stage == ForgeSession.Stage.SHAPING) s.reheat();
        work = billet.copyWithCount(1); billet.shrink(1); owner = p.getUUID(); session = s;
        if (kind() == WarriorForgeBlock.Kind.ANVIL && s.stage == ForgeSession.Stage.SHAPING)
            ForgeQuest.ANVIL.award(p);
        changed(); sound(SoundEvents.ANVIL_PLACE, .6f, .8f); return true;
    }

    public boolean beginHold(ServerPlayer p) {
        if (!mayUse(p) || p.isShiftKeyDown() || session == null || work.isEmpty() || aimedZone(p) < 0) return false;
        if (kind() == WarriorForgeBlock.Kind.HEARTH) {
            if (!session.handForged && session.pump()) { changed(); sound(SoundEvents.FIRECHARGE_USE, .5f, .7f); }
            return false;
        }
        if (kind() == WarriorForgeBlock.Kind.BATH) {
            if (water <= 0) { tell(p, "槽内没有水，工件与材料未消耗"); return false; }
            if (session.stage != ForgeSession.Stage.QUENCHING && session.stage != ForgeSession.Stage.ASSEMBLY) return false;
            // The first hiss coincides with the rendered tip touching water.
        }
        if (kind() == WarriorForgeBlock.Kind.ANVIL && session.stage == ForgeSession.Stage.ASSEMBLY && gripSlot(p) < 0) {
            missingGrip(p); return false;
        }
        if (!canHoldHammer(p)) return false;
        lastHoldStart = level.getGameTime(); holding = true; holdTicks = 0; changed();
        return true;
    }

    boolean canHoldHammer(Player player) {
        if (session == null || work.isEmpty() || player.isShiftKeyDown() || player.isSpectator()
                || (owner != null && !owner.equals(player.getUUID()))) return false;
        return switch (kind()) {
            case HEARTH, BELLOWS, PRESS -> false;
            case BATH -> water > 0 && (!session.handForged || !session.quenched) && (session.stage == ForgeSession.Stage.QUENCHING || session.stage == ForgeSession.Stage.ASSEMBLY);
            case ANVIL -> session.stage == ForgeSession.Stage.SHAPING
                    || (session.stage == ForgeSession.Stage.ASSEMBLY && gripSlot(player) >= 0);
        };
    }

    public void release(ServerPlayer p, int heldTicks) {
        if (!mayUse(p) || session == null) return;
        holding=false; holdTicks=0;
        int zone = aimedZone(p); if (zone < 0) { changed(); return; }
        if (kind() == WarriorForgeBlock.Kind.ANVIL && session.stage == ForgeSession.Stage.SHAPING) {
            var hit = (BlockHitResult)p.pick(5,1,false);
            double x = WarriorForgeBlock.localX(getBlockState(),worldPosition,hit.getLocation());
            impactU = Math.max(0,Math.min(1,(x-session.pattern.workStart(session.profileStep()))/session.pattern.workLength(session.profileStep())));
            if (session.handForged && session.strokes == 0 && p.getMainHandItem().getItem() instanceof ForgeHammerItem hammer)
                session.budget = hammer.strikeBudget();
            double before = session.earnedHammerPoints();
            double score = session.handForged ? session.strikeAt(impactU,heldTicks) : session.strike(zone, heldTicks);
            if (score < 0) { tell(p, !session.handForged && session.heat < 650 ? "金属太冷，取回坯料到赤膛炉复热" : "让锤头回位。锤数用完后空手取坯。"); return; }
            lastImpact = level.getGameTime(); impactZone = zone; impactScore = score;
            if (session.strokes == 1) ForgeQuest.STRIKE.award(p);
            if (session.strokes == session.limit()) ForgeQuest.SHAPE.award(p);
            impactHeavy = heldTicks >= session.heavyThresholdTicks();
            p.swing(InteractionHand.MAIN_HAND, true);
            strikeFeedback((ServerLevel) level, zone, score);
            if (session.handForged) {
                if (session.strokes == session.limit()) {
                    session.lastBonus = session.bonusForRoll(level.random.nextInt(64));
                    sound(SoundEvents.AMETHYST_BLOCK_CHIME,.9f,1.18f);
                    ((ServerLevel)level).sendParticles(ParticleTypes.END_ROD,worldPosition.getX()+.5,worldPosition.getY()+ForgeBilletSection.ANVIL_TOP+.08,worldPosition.getZ()+.5,15,.28,.12,.1,.024);
                    if (session.lastBonus == session.bonusCap()) p.serverLevel().getServer().getPlayerList().broadcastSystemMessage(
                            net.minecraft.network.chat.Component.literal(p.getScoreboardName()+" 的"+session.title()+"落下满值末锤  +"+session.lastBonus)
                                    .withStyle(net.minecraft.ChatFormatting.GOLD),false);
                    tell(p,"定形 · 覆盖 "+Math.round(session.shapeScore)+"% · 末锤 +"+session.lastBonus+" · 空手取坯");
                } else tell(p,"余锤 "+(session.limit()-session.strokes)+" · 看坯身厚薄，再选落点");
                ForgeResultBurst.hammer(p,worldPosition,session,session.earnedHammerPoints()-before);
                changed(); return;
            }
            tell(p, (score >= 90 ? "压实！" : "落锤 " + Math.round(score) + "分") + " · " + session.strokes + "/12 · " + (session.strokes == 12 ? "定形完成：可潜行持锤修偏，空手取去淬火" : hint())); changed();
        } else if (kind() == WarriorForgeBlock.Kind.BATH && finishBath(heldTicks)) {
            ForgeQuest.QUENCH.award(p);
            lastLift = level.getGameTime(); liftTicks = Math.min(72000, Math.max(0, heldTicks));
            if (session.handForged) {
                ForgeWeaponData.rollFreshQuench(work,session,level.random);
                var message = net.minecraft.network.chat.Component.literal("出水 · ");
                for (var rune : work.getOrCreateTag().getList("QuenchRunes",10)) {
                    var t = (CompoundTag)rune;
                    var id = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentId(t);
                    var enchant = ForgeRegistries.ENCHANTMENTS.getValue(id);
                    if (enchant != null) message.append(enchant.getFullname(t.getInt("lvl"))).append("  ");
                }
                ForgeResultBurst.quench(p.serverLevel(),worldPosition,work);
                p.sendSystemMessage(message);
                sound(session.quenchScore == 100 ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.BUCKET_FILL,.58f,1.24f);
            }
            water--;
            changed();
            tell(p, "淬火 " + Math.round(session.quenchScore) + "分 · " + (session.quenchScore >= 90 ? "冷亮锋线贯通" : pose != session.pattern.pose() ? "姿态不合兵器形制" : "提起时机偏离收束水纹") + (session.handForged ? " · 附魔 "+session.enchantCount+" 项 · 空手取坯装柄，或回炉重淬" : " · 可持锤重淬，或空手取回装柄"));
        } else if (kind() == WarriorForgeBlock.Kind.BATH && session.reheatingForQuench) {
            changed();
            tell(p,water <= 0 ? "槽内缺水，原附魔已保留。" : "本次重淬未成，原附魔已保留。调好姿态，约四秒提起。");
        } else if (kind() == WarriorForgeBlock.Kind.ANVIL && session.stage == ForgeSession.Stage.ASSEMBLY) {
            var design = ForgeWeaponCatalog.find(session.weaponId());
            if (design == null) { tell(p, "这件坯子的兵器已不可用，请空手取回"); return; }
            var item = design.item();
            int slot = gripSlot(p);
            if (slot < 0) { missingGrip(p); changed(); return; }
            if (!session.assemble(heldTicks, zone == 1)) {
                tell(p, heldTicks < ForgeSession.ASSEMBLY_MIN_TICKS
                        ? "松得太早，柄还没坐实。再压一次，到金线松手。"
                        : "压得太久，松开重来。到金线就松手。");
                changed();
                return;
            }
            if (!p.isCreative()) p.getInventory().getItem(slot).shrink(1);
            var result = item.getDefaultInstance().copyWithCount(1); ForgeWeaponData.finish(result, work, session);
            ForgeQuest.finished(p,session);
            work = result;
            if (session.quality() == ForgeQuality.PRIMORDIAL) divineAt = level.getGameTime();
            changed();
            sound(zone == 1 ? SoundEvents.CHAIN_HIT : SoundEvents.WOOD_HIT, .48f, zone == 1 ? 1.15f : .84f);
            if (session.quality() == ForgeQuality.PRIMORDIAL) sound(SoundEvents.PLAYER_LEVELUP, .4f, 1.25f);
            tell(p, "你锻成了【" + session.quality().title + "·" + session.title() + "】！空手右键领取 · " + summary());
        }
    }
    private void strikeFeedback(ServerLevel world, int zone, double score) {
        float pitch = (impactHeavy ? .95f : 1.04f) + (zone - 1) * .045f + (score >= 90 ? .035f : -.04f);
        sound(impactHeavy ? WarriorForgeContent.HEAVY_STRIKE : WarriorForgeContent.LIGHT_STRIKE,
                impactHeavy ? .78f : .57f, pitch);
        ForgeBilletSection.Point ridge = session.handForged ? ForgeBilletSection.at(session,(float)impactU).ridge() : ForgeBilletSection.strikeContact(session,zone,impactHeavy);
        Vec3 at = WarriorForgeBlock.worldPoint(getBlockState(), worldPosition, ridge.x(),ridge.y(),ridge.z());
        int count = (impactHeavy ? 13 : 6) + (score >= 90 ? 4 : 0);
        world.sendParticles(WarriorForgeContent.HOT_SCALE, at.x, at.y + (session.handForged ? ForgeBilletSection.ANVIL_TOP : 0), at.z, count,
                .027, .009, .026, impactHeavy ? .157 : .094);
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()),
                at.x, at.y + (session.handForged ? ForgeBilletSection.ANVIL_TOP : 0), at.z, impactHeavy ? 4 : 2, .045, .012, .035, .037);
    }

    private Vec3 bathContact(int filled, int ticks) {
        float x = ForgeBathMotion.contactX(session.pattern, pose, session.profileStep(), filled, ticks);
        return WarriorForgeBlock.worldPoint(getBlockState(), worldPosition, x, ForgeBathMotion.surfaceY(filled) + .015, .5);
    }

    private void bathFeedback(ServerPlayer player, int ticks) {
        if (water == 0 || !ForgeBathMotion.touchesWater(session.pattern, pose, session.profileStep(), water, ticks)) return;
        var world = (ServerLevel) level;
        Vec3 at = bathContact(water, ticks);
        boolean first = !ForgeBathMotion.touchesWater(session.pattern, pose, session.profileStep(), water, ticks - 1);
        int signal = 80 - session.quenchToleranceTicks();
        if (first) {
            world.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 6, .07, .012, .04, .045);
            world.sendParticles(WarriorForgeContent.STEAM, at.x, at.y, at.z, 6, .035, .012, .035, .025);
            sound(SoundEvents.FIRE_EXTINGUISH, .52f, .91f);
        }
        // Thin out the boil ahead of the timing window so the inward ripple can be read.
        if (!first && ticks < signal - 16 && ticks % (ticks < 36 ? 4 : 8) == 0) {
            world.sendParticles(WarriorForgeContent.STEAM, at.x, at.y, at.z,
                    ticks < 36 ? 4 : 1, .055, .016, .035, .025);
        }
        if (ticks == signal) {
            world.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 3, .026, .004, .025, .006);
            sound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, .34f, 1.26f);
            tell(player, "水纹收束 · 现在提起！");
        }
    }

    private void bathLiftFeedback(ServerLevel world, int age) {
        // On the final bath use the lifting mesh still follows the lowest waterline.
        int surface = Math.max(1, water);
        int angle = session.pose;
        if (!ForgeBathMotion.tipLeavesWater(session.pattern, angle, session.profileStep(), surface, liftTicks, age)) return;
        float tip = ForgeBathMotion.tipX(session.pattern, angle, session.profileStep());
        Vec3 at = WarriorForgeBlock.worldPoint(getBlockState(), worldPosition,
                tip, ForgeBathMotion.surfaceY(surface) + .035, .5);
        world.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + .05, at.z, 3, .02, .025, .02, .01);
        if (session.quenchReady(liftTicks)) {
            world.sendParticles(WarriorForgeContent.STEAM, at.x, at.y, at.z, 2, .018, .01, .018, .009);
            sound(SoundEvents.CHAIN_HIT, .32f, 1.38f);
        } else if (liftTicks < 80) {
            world.sendParticles(WarriorForgeContent.STEAM, at.x, at.y, at.z, 6, .045, .027, .04, .025);
            sound(SoundEvents.FIRE_EXTINGUISH, .30f, 1.19f);
        } else {
            sound(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, .36f, .94f);
        }
    }

    private boolean finishBath(int ticks) {
        if(water<=0)return false;
        var before=session.stage;
        if(before==ForgeSession.Stage.ASSEMBLY && session.handForged)return false;
        if(before==ForgeSession.Stage.ASSEMBLY)session.requench();
        if(session.finishQuench(ticks,pose))return true;
        session.stage=before;return false;
    }
    public Item grip() { return session.pattern == ForgePattern.JIAN ? WarriorForgeContent.SWORD_GRIP : session.pattern == ForgePattern.MACE ? WarriorForgeContent.MACE_GRIP : WarriorForgeContent.LONG_GRIP; }
    public int gripSlot(Player player) {
        Item needed = grip();
        return player.getOffhandItem().is(needed) ? net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND
                : inventorySlot(player, needed);
    }
    private void missingGrip(ServerPlayer p) {
        ForgeTeaching.unlockRecipes(p);
        tell(p, "装柄缺料 · " + ForgeGuidePages.gripRecipe(session.pattern));
    }
    public static int find(ServerPlayer p, Item item) { return inventorySlot(p, item); }
    private static int inventorySlot(Player player, Item item) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            if (player.getInventory().getItem(i).is(item)) return i;
        }
        return -1;
    }
    static boolean isSpiritIron(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.equals(WarriorForgeContent.id("spirit_iron"));
    }
    private static int count(ServerPlayer p, Item item) {
        int count = 0;
        for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(item)) count += p.getInventory().getItem(i).getCount();
        return count;
    }
    private static void consume(ServerPlayer p, Item item, int count) {
        for (int i = 0; i < 36 && count > 0; i++) {
            var stack = p.getInventory().getItem(i); if (!stack.is(item)) continue;
            int take = Math.min(count, stack.getCount()); stack.shrink(take); count -= take;
        }
    }
    public String hint() {
        if (session == null) return "";
        return session.material.title + " · " + (session.pattern==ForgePattern.MACE?"第"+(session.strokes/3+1)+"棱面 · ":"") + session.pattern.zoneName(session.pattern.zone(session.strokes)) + " · " + (session.pattern.heavy(session.strokes) ? String.format(java.util.Locale.ROOT,"按住约%.2f秒，亮区松开重锤",session.heavyThresholdTicks()/20.) : "亮区短按轻敲") + " · 等余音回弹再落锤";
    }
    public String summary() { if(session.handForged)return "火候 "+Math.round(session.heatScore)+" · 覆盖 "+Math.round(session.shapeScore)+"% · 末锤 +"+session.lastBonus+" · 淬火 "+Math.round(session.quenchScore)+" · 附魔 "+session.enchantCount+" 项"; return String.format(java.util.Locale.ROOT,"火候%.0f / 锻打%.0f / 定形%.0f / 淬火%.0f / 装配%.0f",session.heatScore,session.hammerScore,session.shapeScore,session.quenchScore,session.assemblyScore); }
    public void take(ServerPlayer p) {
        if (!mayUse(p) || !p.getMainHandItem().isEmpty() || work.isEmpty()) return;
        syncWork(); var result = work;
        clearActive();
        changed();
        sound(SoundEvents.ITEM_PICKUP,.5f,1);
        giveWork(p, result);
    }
    static void giveWork(ServerPlayer p, ItemStack result) {
        p.setItemInHand(InteractionHand.MAIN_HAND, result);
        if (ForgeWeaponData.needsName(result)) ForgeNamingNetwork.open(p, result);
    }
    private void clearActive() {
        work = ItemStack.EMPTY; session = null; owner = null;
        holding = false; holdTicks = 0; lastImpact = -1000; lastLift = -1000; lastHoldStart = -1000;
        absentSince = -1;
    }
    void onPublicAnvilRemoved(java.util.function.BiConsumer<UUID, ItemStack> deposit) {
        syncWork();
        if (owner != null && !work.isEmpty()) deposit.accept(owner, work);
        else if (!work.isEmpty()) Block.popResource(level, worldPosition, work);
        clearActive();
        shelf.drain(deposit);
        setChanged();
    }
    private void checkShelf(ServerLevel world, ServerPlayer maker) {
        if (!IslandSmithy.isPublicStation(world,worldPosition)) return;
        long now = world.getGameTime();
        boolean nearby = maker != null && maker.serverLevel() == world && maker.isAlive()
                && !maker.isSpectator() && maker.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 144;
        long since = AnvilWorkShelf.absenceSince(absentSince, now, nearby);
        if (absentSince != since) { absentSince = since; setChanged(); }
        if (!AnvilWorkShelf.due(since, now)) return;
        syncWork();
        if (!shelf.store(owner, work)) return;
        clearActive();
        changed();
        sound(SoundEvents.CHAIN_PLACE, .38f, .85f);
        if (maker != null) tell(maker, "卡瓦把你的物件挂在工位旁，空手右键原工位即可领回。");
    }
    private void syncWork() { if (!work.isEmpty() && session != null && work.is(WarriorForgeContent.BILLET)) work.getOrCreateTag().put(ForgeJobData.KEY, ForgeJobData.save(session)); }
    public void dropWork() { syncWork(); if (!work.isEmpty()) { var dropped=work; work=ItemStack.EMPTY; Block.popResource(level,worldPosition,dropped); } }
    public void changed() { syncWork(); setChanged(); if (level != null) level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3); }
    private void sound(SoundEvent sound,float volume,float pitch) { level.playSound(null,worldPosition,sound,SoundSource.BLOCKS,volume,pitch); }
    private static void tell(ServerPlayer p,String message) { p.displayClientMessage(net.minecraft.network.chat.Component.literal(message),true); }
    public static void tick(Level l,BlockPos pos,BlockState state,WarriorForgeEntity be) {
        if (!be.assemblyDisplay.isEmpty() && l.getGameTime() - be.assemblyShowAt >= ASSEMBLY_SHOW_TICKS) {
            be.assemblyDisplay = ItemStack.EMPTY;
        }
        if (be.owner == null) return;
        var p=((ServerLevel)l).getServer().getPlayerList().getPlayer(be.owner);
        if (l.getGameTime() % 20 == 0) be.checkShelf((ServerLevel)l,p);
        if (be.session == null || be.session.stage == ForgeSession.Stage.READY) return;
        long liftAge = l.getGameTime() - be.lastLift;
        if (be.kind() == WarriorForgeBlock.Kind.BATH && be.session.quenched && !be.holding
                && be.lastLift >= be.lastHoldStart && liftAge > 0 && liftAge <= ForgeBathMotion.LIFT_DURATION) {
            be.bathLiftFeedback((ServerLevel) l, (int) liftAge);
        }
        if (be.session.handForged && be.session.stage == ForgeSession.Stage.HEATING) {
            be.session.tick(); be.setChanged(); if (l.getGameTime()%ForgeSession.FIRE_SYNC_TICKS == 0) be.changed(); return;
        }
        if (p == null || p.level() != l || !be.mayUse(p) || !be.watching(p)) {
            if(be.holding){be.holding=false;be.holdTicks=0;be.changed();}return;
        }
        int previousHold = be.holdTicks;
        be.holding=p.isUsingItem() && (p.getUseItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem) && ForgeHammerItem.isHoldingAt(p, be);
        be.holdTicks=be.holding?p.getTicksUsingItem():0;
        if (be.kind() == WarriorForgeBlock.Kind.ANVIL && be.session.stage == ForgeSession.Stage.ASSEMBLY
                && previousHold < ForgeSession.ASSEMBLY_MIN_TICKS && be.holdTicks >= ForgeSession.ASSEMBLY_MIN_TICKS) {
            be.sound(SoundEvents.WOOD_PLACE, .32f, .75f);
        }
        be.session.tick(); be.setChanged();
        if (l.getGameTime()%4==0) be.changed();
        if (be.kind() == WarriorForgeBlock.Kind.BATH && be.holding) be.bathFeedback(p, be.holdTicks);
    }
    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        if (shelf.size() > 0) shelf.save(t);
        if (absentSince >= 0) t.putLong("AbsentSince", absentSince);
        writeActive(t);
    }
    private void writeActive(CompoundTag t) {
        syncWork(); t.put("Work",work.save(new CompoundTag()));
        if (owner!=null)t.putUUID("Owner",owner); if(session!=null)t.put("Session",ForgeJobData.save(session));
        if (selectedDesign != null) t.putString("SelectedDesign",selectedDesign.toString());
        t.putInt("Selected",selected);t.putInt("Water",water);t.putInt("Pose",pose);t.putBoolean("Slow",slow);
        t.putLong("LastImpact",lastImpact);t.putInt("ImpactZone",impactZone);t.putDouble("ImpactScore",impactScore);t.putLong("DivineAt",divineAt);
        t.putBoolean("ImpactHeavy",impactHeavy);t.putLong("LastHoldStart",lastHoldStart);t.putLong("LastLift",lastLift);t.putInt("LiftTicks",liftTicks);
        t.putString("SelectedMaterial",selectedMaterial.name());
        t.putInt("HoldTicks",holdTicks);t.putBoolean("Holding",holding);
    }
    @Override public void load(CompoundTag t) {
        super.load(t);work=ItemStack.of(t.getCompound("Work"));owner=t.hasUUID("Owner")?t.getUUID("Owner"):null;
        shelf.load(t);
        absentSince = t.contains("AbsentSince", 4) ? t.getLong("AbsentSince") : -1;
        visibleShelfCount = t.getInt("ShelfCount");
        assemblyDisplay = ItemStack.of(t.getCompound("AssemblyDisplay"));
        assemblyShowAt = t.getLong("AssemblyShowAt");
        assemblyForm = assemblyDisplay.hasTag() ? ForgeJobData.load(assemblyDisplay.getTag().getCompound(ForgeWeaponData.KEY)) : null;
        publicAnvil = t.getBoolean("PublicAnvil");
        session=t.contains("Session",10)?ForgeJobData.load(t.getCompound("Session")):null;
        selectedDesign = t.contains("SelectedDesign",8) ? ResourceLocation.tryParse(t.getString("SelectedDesign")) : null;
        selected=Math.max(0,Math.min(3,t.getInt("Selected")));water=Math.max(0,Math.min(10,t.getInt("Water")));pose=Math.max(0,Math.min(3,t.getInt("Pose")));slow=t.getBoolean("Slow");
        lastImpact=t.contains("LastImpact")?t.getLong("LastImpact"):-1000;impactZone=Math.max(0,Math.min(2,t.getInt("ImpactZone")));impactScore=ForgeQuality.clamp(t.getDouble("ImpactScore"));divineAt=t.contains("DivineAt")?t.getLong("DivineAt"):-1000;
        impactHeavy=t.getBoolean("ImpactHeavy");lastHoldStart=t.contains("LastHoldStart")?t.getLong("LastHoldStart"):-1000;lastLift=t.contains("LastLift")?t.getLong("LastLift"):-1000;liftTicks=Math.max(0,Math.min(72000,t.getInt("LiftTicks")));
        selectedMaterial=t.contains("SelectedMaterial")?ForgeMaterial.load(t.getString("SelectedMaterial")):ForgeMaterial.SPIRIT;
        if(selectedMaterial==ForgeMaterial.BASE)selectedMaterial=ForgeMaterial.SPIRIT;
        holdTicks=Math.max(0,Math.min(72000,t.getInt("HoldTicks")));holding=t.getBoolean("Holding");
    }
    @Override public CompoundTag getUpdateTag() {
        var tag = new CompoundTag();
        writeActive(tag);
        if (!assemblyDisplay.isEmpty() && level != null && level.getGameTime() - assemblyShowAt < ASSEMBLY_SHOW_TICKS) {
            tag.put("AssemblyDisplay", assemblyDisplay.save(new CompoundTag()));
            tag.putLong("AssemblyShowAt", assemblyShowAt);
        }
        tag.putInt("ShelfCount", shelf.size());
        if (isPublicAnvil()) tag.putBoolean("PublicAnvil", true);
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() {
        boolean ceremony = divineAt >= 0 && level != null && level.getGameTime() - divineAt < 240;
        return new AABB(worldPosition).inflate(ceremony ? 48 : 2);
    }
}
