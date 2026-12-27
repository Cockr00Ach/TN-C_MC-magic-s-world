package com.tnc.tnc.dialogue;

import com.tnc.tnc.TNMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;

/**
 * 对话的网络包 —— <b>共用 {@link com.tnc.tnc.network.MagicStoneNetwork#CHANNEL} 那一条通道</b>。
 *
 * <h2>⚠️ 这里踩过一个会崩游戏的坑（2026-09-21）</h2>
 * 我原本在 {@link DialogueNetwork} 里又写了一次
 * {@code NetworkRegistry.newSimpleChannel(tnc:main, ...)} —— 结果是启动时抛：
 * <pre>
 *   java.lang.IllegalArgumentException: NetworkDirection Channel {tnc:main} already registered
 * </pre>
 * Forge 的 {@code newSimpleChannel} 内部维护一张**全局**的 channel 表，同名再建一次直接抛异常。
 * 而这个异常发生在 <b>mod 构造期</b>，后果不是"少个包"，而是：
 * <pre>
 *   Failed to create mod instance. ModID: tnc
 *   Failed to complete lifecycle event CONSTRUCT
 *   => mod 状态变成 broken
 *   => Cowardly refusing to send event ModelEvent$ModifyBakingResult to a broken mod state
 *   => ModelBakery 大批模型加载失败、别的 mod（paramagic）读自己的 shader 也失败
 *   => 最后 Unhandled game exception，游戏起不来
 * </pre>
 * 也就是说：<b>一个注册错误会把整个包的启动带下水</b>，而且日志里最显眼的报错
 * （paramagic 的 ShaderException）根本不是原因，是后果。
 *
 * <p>正确做法：**一个 mod 只用一条 SimpleChannel**，所有包挂在它上面，用不同的包 id 区分。
 * 包 id 从 100 开始，和魔法石的 0/1 错开。
 */
public final class DialogueNetwork {

    private DialogueNetwork() {
    }

    /** 把对话的四个包注册到**已有的**主通道上（由 MagicStoneNetwork.register 统一调用）。 */
    public static void registerPackets(net.minecraftforge.network.simple.SimpleChannel channel, int firstId) {
        int id = firstId;
        channel.messageBuilder(DialoguePackets.OpenDialogue.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DialoguePackets.OpenDialogue::encode)
                .decoder(DialoguePackets.OpenDialogue::decode)
                .consumerMainThread(DialoguePackets.OpenDialogue::handle)
                .add();

        channel.messageBuilder(DialoguePackets.DialogueDone.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DialoguePackets.DialogueDone::encode)
                .decoder(DialoguePackets.DialogueDone::decode)
                .consumerMainThread(DialoguePackets.DialogueDone::handle)
                .add();

        // 台词动作（2026-09-22）：客户端报"这一行有动作"，服务端让那个 NPC 做出来。
        // ⚠️ 加包**必须**接在同一个 id 计数器后面（这里接在 101 之后）——
        //    随便挑个号会和已注册的包撞上，症状是启动时那条"already registered"异常。
        channel.messageBuilder(DialoguePackets.ActionRequest.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DialoguePackets.ActionRequest::encode)
                .decoder(DialoguePackets.ActionRequest::decode)
                .consumerMainThread(DialoguePackets.ActionRequest::handle)
                .add();
    }

    /**
     * 服务端 → 某个玩家：播这条剧本，并告诉他<b>是哪个 NPC 在说</b>。
     *
     * <p>为什么要带上 NPC 的 UUID（2026-09-22 动画系统MMM 加）：台词里的动作指令
     * （{@code @act}）要作用在"正在说话的那个人"身上，客户端得知道那是谁 ✓。
     * 用 UUID 而不是实体 id：id 在实体卸载后会被复用 ✗。
     */
    public static void openFor(ServerPlayer player, DialogueScript script, java.util.UUID speaker) {
        com.tnc.tnc.network.MagicStoneNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new DialoguePackets.OpenDialogue(script, speaker));
    }

    /** 兼容旧调用：不知道说话人是谁时（uuid 为 null = 台词动作会被服务端忽略）。 */
    public static void openFor(ServerPlayer player, DialogueScript script) {
        openFor(player, script, null);
    }

    /** 客户端 → 服务端：播完了。 */
    public static void notifyDone(ResourceLocation scriptId) {
        com.tnc.tnc.network.MagicStoneNetwork.CHANNEL.sendToServer(
                new DialoguePackets.DialogueDone(scriptId));
    }

    /**
     * 玩家看完一段后，把 {@code @next} 接上（用户 2026-09-22：给庄鹊让加第二段剧情）。
     *
     * <h2>为什么由服务端接力，而不是客户端自己播</h2>
     * 剧本放哪几段、下一段是什么，都是**服务端**的事（跟"哪些人该说话"同一类信息）。
     * 客户端只负责播完回报；服务端收到 DONE 后再决定要不要接着推一段。
     * 这样以后加条件分支（比如"只有接过任务才播第二段"）也只改服务端。
     *
     * <p>找不到 {@code @next} 指向的剧本时**只报错、不静默**：静默失效是这个项目最大的坑，
     * 而且剧本 id 打错在编辑器里根本看不出来。
     */
    public static void playNext(ServerPlayer player, DialogueScript current) {
        ResourceLocation next = current.next();
        if (next == null) {
            return;
        }
        var script = DialogueLoader.get(player.server.getResourceManager(), next);
        if (script.isEmpty()) {
            com.mojang.logging.LogUtils.getLogger().error(
                    "TN-C dialogue: {} 的 @next 指向 {} —— 剧本不存在，接不下去（检查文件名与 @id）",
                    current.id(), next);
            return;
        }
        var continuation = script.get();
        if (!continuation.gatesAllow(player)) return;
        for (var quest : continuation.quests()) {
            if (quest.getNamespace().equals("tnc") && quest.getPath().startsWith("main/")
                    && !com.tnc.tnc.dialogue.compat.WhisperingQuestBridge.isQuestActive(player, quest)) {
                // A quest whose next step is deferred can still be resumed by speaking to the guide.
                return;
            }
        }
        openFor(player, continuation);
    }

    /** 客户端 → 服务端：这一行台词带动作，请让 {{@code npc}} 做出来（见 {@code ActionRequest}）。 */
    public static void action(java.util.UUID npc, String action) {
        com.tnc.tnc.network.MagicStoneNetwork.CHANNEL.sendToServer(
                new DialoguePackets.ActionRequest(npc, action));
    }

    /** 只用于日志/诊断：确认我们挂在哪条通道上。 */
    public static String channelName() {
        return TNMod.MODID + ":main";
    }
}
