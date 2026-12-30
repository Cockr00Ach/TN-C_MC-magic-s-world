package com.tnc.tnc.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * 「跟着任务找目标人物」—— 纯逻辑部分（不碰渲染，可单测）。
 *
 * <h2>为什么不用现成的任务指路功能</h2>
 * {@code whisperingquests} 自带路点：它把目标点丢给 Xaero 小地图/世界地图
 * （{@code compat/XaeroMinimapIntegration}）。但**它只认 {@code location} 类型的
 * 任务目标，而且坐标是写在任务 JSON 里的固定值** ✗。
 *
 * <p>我们的主线恰恰**故意不用固定坐标** —— 天空岛与地面传送阵每个存档位置都不同，
 * 写死的坐标只在量它的那个存档里对得上（这条已经踩过一次，见
 * {@code docs/任务系统_交接.md} §十 1c）。而我们的目标是**会走动的 NPC**，
 * 坐标本来就不该是常量 ✓。
 *
 * <p>所以这里走另一条路：<b>任务里只记"要找哪一类 NPC"
 * （{@code npc.entity_type}），目标位置在客户端每帧从世界里现查</b> ✓ ——
 * 换来的是"换存档、NPC 被挪动、玩家把它推走"都不会失准 ✓。
 *
 * <h2>找人的顺序</h2>
 * <ol>
 *   <li>取当前**正在追踪**的任务（{@code ClientQuestData.trackedEntry()}）；
 *       没追踪就什么都不画 —— 这正是"我开始追踪那个任务"才出现标记 ✓；</li>
 *   <li>**第一步目标是 {@code dialogue}** 且任务写了 {@code npc.entity_type}
 *       ⇒ 在客户端已加载的实体里找**最近的一个**（位置每帧现查）✓；</li>
 *   <li>任务目标是 {@code location} 且带固定坐标 ⇒ 退回用那个坐标（引擎自带路点也管这条）✓；</li>
 *   <li>其余情况（{@code kill}、{@code collect} 这类）**不画人物标记** ✗ ——
 *       那些目标没有"要找的人"，硬指任务发布者只会把人带错地方。</li>
 * </ol>
 *
 * <p>远处使用服务端下发的当前存档坐标，近处切回 NPC 实际位置。
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "tnc", value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class QuestMarkerTarget {

    private record TutorialWaypoint(ResourceLocation dimension, Vec3 position, String label) {}
    private static TutorialWaypoint tutorialWaypoint;
    private static TutorialWaypoint commissionWaypoint;
    private static String commissionTrailLabel="";
    private static boolean commissionPending;
    public static void commissionWaypoint(ResourceLocation dimension, Vec3 position, String label){
        commissionTrailLabel=label;
        commissionPending=dimension!=null&&position==null;
        commissionWaypoint=dimension==null||position==null?null:new TutorialWaypoint(dimension,position,label);
    }
    public static String commissionTrailLabel(){return commissionTrailLabel;}
    public static boolean commissionTrailPending(){return commissionPending;}
    public static Optional<Marker> commissionMarker(Minecraft mc){
        var waypoint=commissionWaypoint;
        if(waypoint==null||mc.player==null||mc.level==null||!mc.level.dimension().location().equals(waypoint.dimension()))return Optional.empty();
        return Optional.of(new Marker(waypoint.position(),waypoint.label(),mc.player.distanceToSqr(waypoint.position())<1?0:mc.player.position().distanceTo(waypoint.position()),true));
    }

    /** The server supplies the mentor's world-dependent arena position after login. */
    public static void tutorialWaypoint(ResourceLocation dimension, Vec3 position, String label) {
        if (dimension == null || position == null || !Double.isFinite(position.x)
                || !Double.isFinite(position.y) || !Double.isFinite(position.z)) return;
        tutorialWaypoint = new TutorialWaypoint(dimension, position,
                label == null || label.isBlank() ? "莉娅 · 战士入门" : label);
    }

    public static void clearTutorialWaypoint() {
        tutorialWaypoint = null;
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        posts = null;
        clearTutorialWaypoint();
        commissionWaypoint(null,null,"");
    }

    private QuestMarkerTarget() {
    }

    /** 一个要标记的目标。 */
    public record Marker(Vec3 position, String label, double distance, boolean sameDimension) {
    }

    /**
     * 解析当前该标记的目标；没有就不画。
     *
     * @param mc 客户端实例
     * @return 目标位置 + 显示名；没有追踪任务、或找不到目标时为空
     */
    private static net.minecraft.nbt.CompoundTag posts;
    public static void storyUpdate(net.minecraft.nbt.CompoundTag data) {
        if (data.contains("Line")) { StorySubtitles.receive(data); return; }
        if (!data.contains("Token")) { posts = data; return; }
        Minecraft mc = Minecraft.getInstance();
        long token = data.getLong("Token");
        mc.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(ready -> {
            mc.setScreen(null);
            com.tnc.tnc.story.StoryNetwork.answer(token,ready);
        }, net.minecraft.network.chat.Component.literal("画窗彼端 · 你准备好了吗？"),
           net.minecraft.network.chat.Component.literal("穿过画窗将直面时间守护者，接连迎战鹤、虎、龙。战败会回到这扇窗前。"),
           net.minecraft.network.chat.Component.literal("准备好了，入画"),
           net.minecraft.network.chat.Component.literal("回去准备")));
    }
    private static Optional<Marker> post(Minecraft mc,String key,String name) {
        if(posts==null || !mc.level.dimension().location().toString().equals(posts.getString("Dimension")))return Optional.empty();
        var points=posts.getCompound("Points");
        if(!points.contains(key))return Optional.empty();
        Vec3 at=Vec3.atCenterOf(net.minecraft.core.BlockPos.of(points.getLong(key))).add(0,1,0);
        return Optional.of(new Marker(at,name,mc.player.getEyePosition().distanceTo(at),true));
    }

    public static Optional<Marker> resolve(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return Optional.empty();
        }

        Optional<Entry> tracked = trackedEntry();
        if (tracked.isEmpty()) {
            return Optional.empty();
        }
        Entry entry = tracked.get();

        if (entry.id().equals("ysjxmodel:main/warrior_entry_title") ||
                entry.id().startsWith("ysjxmodel:main/warrior_guild_visit_")) {
            var guild=post(mc,"warriorGuild","石砧协会 · 晋级铁砧长");
            if(guild.isPresent())return guild;
            return post(mc,"return","返回天空岛");
        }
        if (entry.id().equals("tnc:main/s2_16") || entry.id().equals("tnc:main/s2_15"))
            return post(mc,"tower4","晦雷界 · 祭坛静坐");
        if (entry.id().equals("tnc:main/s2_09")) {
            for (int i=1;i<=4;i++) {
                var route=post(mc,"tower"+i,i==4?"核心祭坛":"稳定塔 "+i+" / 3");
                if(route.isPresent())return route;
            }
        }
        if(entry.id().equals("tnc:main/s2_17")) {
            return post(mc,"inkWindow","入画 · 右键准备");
        }
        // 1) 找人：只有**对话**目标才存在"要找的人"。kill / collect 这类目标没有 NPC 可找，
        //    如果还去指任务发布者，等于把人往反方向带 ✗（这一步就是"目标点不对"的来源之一）。
        //    读不到目标类型时（老版本 mod 没有 type()）按旧行为处理，宁可多画也别整条消失。
        ResourceLocation npcType = entry.npcEntityTypeId();
        boolean warriorTutorial = "tnc:side/warrior_initiation".equals(entry.id());
        boolean personObjective = warriorTutorial || "tnc:island_errand".equals(entry.firstObjectiveType()) || entry.firstObjectiveType() == null || entry.firstObjectiveIsDialogue();
        if (npcType != null && personObjective) {
            Entity nearest = nearestOfType(mc, npcType, player, warriorTutorial ? "莉娅 · 战士入门" : "tnc:main/casino_first".equals(entry.id()) ? "赌场前台 · 小金" : null);
            if (nearest != null) {
                String label = entry.npcDisplayName() != null && !entry.npcDisplayName().isBlank()
                        ? entry.npcDisplayName()
                        : entry.title();
                Vec3 aim = nearest.getEyePosition();
                return Optional.of(new Marker(aim, label,
                        player.getEyePosition().distanceTo(aim), true));
            }
        }

        if (npcType != null && personObjective && !warriorTutorial) {
            var remote=post(mc,npcType.toString(),entry.npcDisplayName()==null || entry.npcDisplayName().isBlank()
                    ? entry.title() : entry.npcDisplayName());
            if (remote.isPresent()) return remote;
            var route=post(mc,"return","返回天空岛");
            if (route.isPresent()) return route;
        }

        if (warriorTutorial && tutorialWaypoint != null) {
            var waypoint = tutorialWaypoint;
            return Optional.of(new Marker(waypoint.position(), waypoint.label(),
                    player.getEyePosition().distanceTo(waypoint.position()),
                    mc.level.dimension().location().equals(waypoint.dimension())));
        }

        // 2) 退回固定坐标（location 目标）
        Vec3 fixed = entry.objectivePosition();
        if (fixed != null) {
            return Optional.of(new Marker(fixed, entry.title(),
                    player.getEyePosition().distanceTo(fixed), true));
        }

        return Optional.empty();
    }

    /**
     * 在**客户端已加载**的实体里找这一类型中离玩家最近的一个。
     *
     * <p>用遍历而不是 {@code level.getEntities} 的 AABB 版本：超视距时本来也找不到，
     * 而这样写不需要猜一个搜索半径 ✓。
     */
    private static Entity nearestOfType(Minecraft mc, ResourceLocation typeId, LocalPlayer player, String requiredName) {
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == player || !entity.isAlive()) {
                continue;
            }
            // The tutorial mentor's permanent custom name is synchronized to clients.
            if (requiredName != null && (entity.getCustomName() == null
                    || !requiredName.equals(entity.getCustomName().getString()))) {
                continue;
            }
            ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES
                    .getKey(entity.getType());
            if (!typeId.equals(id)) {
                continue;
            }
            double distance = player.distanceToSqr(entity);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    //  对 whisperingquests 客户端的**只读**访问
    //
    //  全程反射：那个 mod 是第三方、我们不加编译依赖（与 WhisperingQuestBridge 同一套理由）。
    //  拿不到就当"没有追踪任务"处理 —— 少画一个标记，不是故障 ✓。
    // ------------------------------------------------------------------

    /** 追踪中的任务：id / 标题 / 要找的 NPC 类型 / 第一步目标的类型 / 固定坐标。 */
    public record Entry(String id, String title, String npcDisplayName,
                        ResourceLocation npcEntityTypeId, String firstObjectiveType,
                        Vec3 objectivePosition) {

        /** 第一步目标是不是"和某个人对话" —— 只有这种目标才谈得上找人。 */
        public boolean firstObjectiveIsDialogue() {
            return "dialogue".equals(firstObjectiveType);
        }
    }

    private static final String CLIENT_DATA = "com.lirxowo.whisperingquests.client.ClientQuestData";

    private static volatile boolean lookedUp;
    private static java.lang.reflect.Method trackedEntry;
    private static java.lang.reflect.Method entryTitle;
    private static java.lang.reflect.Method entryNpcType;
    private static java.lang.reflect.Method entryNpcName;
    private static java.lang.reflect.Method entryObjectives;
    private static java.lang.reflect.Method objectiveType;
    private static java.lang.reflect.Method objectivePosition;

    private static Optional<Entry> trackedEntry() {
        if (!lookedUp) {
            resolveApi();
        }
        if (trackedEntry == null) {
            return Optional.empty();
        }
        try {
            Object optional = trackedEntry.invoke(null);
            if (!(optional instanceof Optional<?> opt) || opt.isEmpty()) {
                return Optional.empty();
            }
            Object e = opt.get();
            String id = String.valueOf(e.getClass().getMethod("id").invoke(e));
            String title = asString(invoke(e, entryTitle));
            String npcName = asString(invoke(e, entryNpcName));
            ResourceLocation npcType = (ResourceLocation) invoke(e, entryNpcType);
            Objectives objectives = readObjectives(e);
            return Optional.of(new Entry(id, title, npcName, npcType,
                    objectives.firstType(), objectives.position()));
        } catch (ReflectiveOperationException | RuntimeException error) {
            return Optional.empty();     // 对方改了签名 ⇒ 少画标记，不报错刷屏
        }
    }

    /** {@link #readObjectives} 的结果：第一步目标的类型 + 第一个带坐标的目标。 */
    private record Objectives(String firstType, Vec3 position) {
    }

    /**
     * 读任务的目标列表。
     *
     * <p>{@code firstType} 决定"这条任务到底该不该显示人物标记"；
     * {@code position} 只对 {@code location} 目标有值（对话目标没有坐标）。
     */
    private static Objectives readObjectives(Object entry) throws ReflectiveOperationException {
        if (entryObjectives == null) {
            return new Objectives(null, null);
        }
        Object objectives = entryObjectives.invoke(entry);
        if (!(objectives instanceof java.util.List<?> list)) {
            return new Objectives(null, null);
        }
        String firstType = null;
        if (!list.isEmpty() && objectiveType != null) {
            firstType = asString(objectiveType.invoke(list.get(0)));
        }
        Vec3 position = null;
        if (objectivePosition != null) {
            for (Object objective : list) {
                Object pos = objectivePosition.invoke(objective);
                if (pos instanceof net.minecraft.core.BlockPos bp) {
                    position = new Vec3(bp.getX() + 0.5D, bp.getY(), bp.getZ() + 0.5D);
                    break;
                }
            }
        }
        return new Objectives(firstType, position);
    }

    private static Object invoke(Object target, java.lang.reflect.Method m)
            throws ReflectiveOperationException {
        return m == null ? null : m.invoke(target);
    }

    private static String asString(Object o) {
        return o instanceof String s ? s : null;
    }

    private static synchronized void resolveApi() {
        if (lookedUp) {
            return;
        }
        try {
            Class<?> data = Class.forName(CLIENT_DATA);
            trackedEntry = data.getMethod("trackedEntry");

            Class<?> entryClass = Class.forName(CLIENT_DATA + "$Entry");
            entryTitle = entryClass.getMethod("title");
            entryNpcType = entryClass.getMethod("npcEntityTypeId");
            entryNpcName = entryClass.getMethod("npcDisplayName");
            entryObjectives = entryClass.getMethod("objectives");

            Class<?> objectiveClass = Class.forName(CLIENT_DATA + "$ObjectiveEntry");
            objectivePosition = objectiveClass.getMethod("position");
            // type() 是 3.x 才有的：老版本拿不到就按旧行为处理（不按目标类型过滤），
            // 不要因为少这一个方法就让整块标记全灭。
            try {
                objectiveType = objectiveClass.getMethod("type");
            } catch (NoSuchMethodException absent) {
                objectiveType = null;
            }

            com.mojang.logging.LogUtils.getLogger()
                    .info("TN-C quest marker: whisperingquests client API resolved");
        } catch (ReflectiveOperationException | RuntimeException error) {
            // 不带 @Redirect 之类的兜底：拿不到就不画标记，记一条 WARN 便于排查 ✓
            com.mojang.logging.LogUtils.getLogger().warn(
                    "TN-C quest marker: whisperingquests client API unavailable ({}); "
                            + "no quest markers will be drawn", error.toString());
            trackedEntry = null;
        }
        lookedUp = true;
    }
}
