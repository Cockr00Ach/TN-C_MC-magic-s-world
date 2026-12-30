package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.ComboTracker;
import com.tnc.tnc.warrior.WarriorComboInputPacket;
import com.tnc.tnc.warrior.WarriorMove;
import com.tnc.tnc.warrior.WarriorStepPacket;
import com.tnc.tnc.warrior.WarriorWeapons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * 长剑连招的客户端输入。
 *
 * <p>默认键：<b>Q = 左斩击、E = 右斩击、左键 = 横斩击</b>（可在「选项 → 控制 → TN-C」改）。
 * 三个键都可改，所以界面上的连招串（QEZ…）只是"默认键"的说明，判定永远按实际绑定走。
 *
 * <p><b>为什么要"接管"Q/E</b>：Q 是原版丢弃、E 是打开背包。拿着长剑又加入磨砺时，
 * 这两个键在战斗里必须是斩击；否则连招第一下就把剑丢出去了。做法是在
 * {@link TickEvent.ClientTickEvent} 的 START（原版 {@code handleKeybinds} 之前）
 * 把原版那两个键的点击<b>吃掉</b>——只在"我们的连招键恰好绑在同一个键上"时才吃，
 * 玩家把连招改到别的键，Q/E 立刻恢复原版功能。
 *
 * <p><b>只认 {@code isDown()} 的上升沿，不认 {@code consumeClick()}</b>：GLFW 的
 * 自动重复（{@code GLFW_REPEAT}）会往点击计数里塞事件，按住 E 不放就会被当成
 * "一直短按 E"——连招缓冲里堆满 E，长按永远判不出来。点击计数仍然要清，
 * 否则会漏给别人（见 {@link #drainClicks}）。
 *
 * <p>关掉界面（{@code screen != null}）或未加入磨砺时不接管，背包和丢弃照常。
 */
@Mod.EventBusSubscriber(modid = TNMod.MODID, value = Dist.CLIENT)
public final class WarriorComboKeys {

    public static final KeyMapping INSPECT = new KeyMapping("key.tnc.inspect_weapon",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, "key.categories.tnc");
    public static final KeyMapping LEFT = new KeyMapping("key.tnc.combo_left",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Q, "key.categories.tnc");
    public static final KeyMapping RIGHT = new KeyMapping("key.tnc.combo_right",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_E, "key.categories.tnc");
    /**
     * 战斗步法：<b>按下即中断自己的动作</b>、短按冲一大段、长按接加速跑。
     *
     * <p><b>默认左 Ctrl，不是 Shift</b>：Shift 是原版潜行键，同一个键既潜行又冲刺必然冲突
     * ——按住 Shift 想蹲，结果人冲出去了。所以步法单独占一个键，潜行保持原版，两边都不打架。
     *
     * <p>左 Ctrl 是原版疾跑键，但不冲突：两个动作的意图是一致的（都是"往前冲"），
     * 而且本 mod 不再吞任何原版按键，疾跑照常。真要分开，在「选项 → 控制」里改任意一边即可。
     */
    public static final KeyMapping STEP = new KeyMapping("key.tnc.combo_step",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, "key.categories.tnc");

    /** 长按期间每隔这么多 tick 续一次（服务端只用来续架势窗口，不产生输入）。 */
    private static WarriorMove chargeKey=WarriorMove.LEFT;
    private static WarriorMove chargeMove=WarriorMove.HORIZONTAL;
    private static final WarriorRightChargeInput CHARGE=new WarriorRightChargeInput();
    private static final WarriorParryInput PARRY=new WarriorParryInput();
    private static final WarriorComboGuard INPUT = new WarriorComboGuard();
    private static long tick;

    // Camera ownership can change between a GLFW event and Minecraft.handleKeybinds.
    private static boolean reserveBindings(Minecraft mc) {
        if(mc.player==null || mc.level==null || mc.screen!=null || mc.getOverlay()!=null
                || !mc.isWindowActive() || !mc.player.isAlive() || mc.player.isSpectator()) return false;
        var active=WarriorAnimationClient.active(mc.player.getId());
        return WarriorUltimateCamera.filming(mc)
                || active!=null && active.animation()==com.tnc.tnc.warrior.WarriorAnimation.ULTIMATE
                || TemperingClient.enrolled() && (com.tnc.tnc.bronze.BronzeTwinWeapon.blocked(mc.player)
                || WarriorWeapons.family(mc.player.getMainHandItem())!=null);
    }
    private static boolean stepWasDown;
    private WarriorComboKeys(){}

    private record InputOwner(LocalPlayer player, ClientLevel level, int slot, Item item) {
        InputOwner(Minecraft minecraft) {
            this(minecraft.player, minecraft.level, minecraft.player.getInventory().selected,
                    minecraft.player.getMainHandItem().getItem());
        }

        boolean matches(Minecraft minecraft) {
            return player == minecraft.player && level == minecraft.level
                    && slot == player.getInventory().selected && item == player.getMainHandItem().getItem();
        }
    }

    private static InputOwner chargeOwner,parryOwner;
    private static InputOwner rushOwner;
    private static long rushPressed;
    private static boolean rushing;

    private static void stopRush(Minecraft mc){
        if(rushing && mc.getConnection()!=null)WarriorStepPacket.send(WarriorStepPacket.RUSH_END);
        rushing=false;
        rushOwner=null;
    }

    private static long stepDownAt = -1;
    private static boolean stepPending;
    private static boolean stepCharged;

    /** 现在该不该把 Q/E 当出招：在游戏里、没开界面、有战士天赋、手持武器。 */
    static boolean combatReady(Minecraft minecraft) {
        return minecraft != null && minecraft.player != null && minecraft.level != null
                && minecraft.player.isAlive() && !minecraft.player.isSpectator()
                && minecraft.screen == null && minecraft.getOverlay() == null && minecraft.isWindowActive()
                && !WarriorUltimateCamera.filming(minecraft)
                && TemperingClient.enrolled()
                && !com.tnc.tnc.bronze.BronzeTwinWeapon.blocked(minecraft.player)
                && WarriorWeapons.family(minecraft.player.getMainHandItem()) != null;
    }

    /** 现在这个方向键还按着吗（给"长按保持架势"用，见 {@link WarriorAnimationClient}）。 */
    public static boolean holding(WarriorMove move) {
        return CHARGE.active() && chargeKey==move || move==WarriorMove.RIGHT && PARRY.active();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        tick++;
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            resetInput();
            return;
        }
        boolean ready = combatReady(minecraft);
        if(rushOwner!=null){
            long held=tick-rushPressed;
            if(!ready || !rushOwner.matches(minecraft) || !minecraft.options.keyAttack.isDown()
                    || minecraft.options.keyUse.isDown() || STEP.isDown() || PARRY.active()
                    || (CHARGE.active() && chargeKey!=WarriorMove.HORIZONTAL)){
                stopRush(minecraft);
            }else if(held>=ComboTracker.HOLD_TICKS && (held-ComboTracker.HOLD_TICKS)%4==0){
                WarriorStepPacket.send(WarriorStepPacket.RUSH);
                rushing=true;
            }
        }
        while(INSPECT.consumeClick())if(ready)WarriorHandling.inspect(minecraft.player);
        int protectedKeys=INPUT.beforeVanilla(reserveBindings(minecraft));
        if ((protectedKeys & 1)!=0) swallowConflicts(minecraft.options, LEFT);
        if ((protectedKeys & 2)!=0) swallowConflicts(minecraft.options, RIGHT);

        updateCharge(minecraft,chargeDown(minecraft));
        var parry=PARRY.update(minecraft.options.keyUse.isDown(),ready&&!minecraft.player.isShiftKeyDown()
                &&parryOwner!=null&&parryOwner.matches(minecraft),tick);
        switch(parry){
            case RELEASE->WarriorComboInputPacket.send(WarriorMove.RIGHT,WarriorComboInputPacket.PARRY_RELEASE);
            case KEEPALIVE->WarriorComboInputPacket.send(WarriorMove.RIGHT,WarriorComboInputPacket.PARRY_KEEPALIVE);
            default->{}
        }
        if(!PARRY.active())parryOwner=null;
        if(!ready)stepPending=false;
        boolean stepNow = STEP.isDown();
        // 自动重复的点击一律丢掉：只认 isDown 的上升/下降沿
        drainClicks(LEFT);
        drainClicks(RIGHT);
        drainClicks(STEP);

        if (stepNow && !stepWasDown) {
            stepPending = ready && WarriorComboClient.dodgeCooldown()==0;
            stepDownAt = tick;
            if (stepPending) {
                cancelParry(minecraft.options.keyUse.isDown());
                CHARGE.cancel(chargeDown(minecraft));
                chargeOwner=null;
                WarriorStepPacket.send(WarriorStepPacket.TAP);
            }
        }
        stepWasDown = stepNow;
        if (!ready || !stepNow) stepPending=false;
        if (stepPending && tick-stepDownAt>=ComboTracker.HOLD_TICKS) {
            WarriorStepPacket.send(WarriorStepPacket.SPRINT);
            stepPending=false;
        }
    }

    /** 清掉一个键上堆积的点击计数（自动重复会塞很多），谁都不许拿它当"按下"。 */
    private static void drainClicks(KeyMapping mapping) {
        while (mapping.consumeClick()) {
            // 故意空转：只清点击计数
        }
    }

    private static boolean chargeDown(Minecraft minecraft) {
        var binding=switch(chargeKey){
            case LEFT -> LEFT;
            case RIGHT -> RIGHT;
            case HORIZONTAL -> minecraft.options.keyAttack;
        };
        var key=binding.getKey();
        return key.getType()==InputConstants.Type.MOUSE
                ? GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(),key.getValue())==GLFW.GLFW_PRESS
                : binding.isDown();
    }

    private static void cancelCharge(){
        if(CHARGE.active()){
            boolean charged=CHARGE.held();
            CHARGE.cancel(chargeDown(Minecraft.getInstance()));
            chargeOwner=null;
            if(charged || chargeKey==chargeMove)WarriorStepPacket.send(WarriorStepPacket.CANCEL);
        }
    }

    private static void cancelParry(boolean down) {
        if(PARRY.cancel(down))WarriorComboInputPacket.send(WarriorMove.RIGHT,WarriorComboInputPacket.PARRY_RELEASE);
        parryOwner=null;
    }

    private static boolean bow(Minecraft mc){
        return WarriorWeapons.family(mc.player.getMainHandItem())==com.tnc.tnc.warrior.WarriorWeaponFamily.BOW;
    }

    private static void pressMove(WarriorMove move) {
        var mc=Minecraft.getInstance();
        cancelParry(mc.options.keyUse.isDown());
        // Resolve overlapping short presses in order. A held draw is cancelled, never fired by another key.
        if(CHARGE.active()&&!CHARGE.held())updateCharge(mc,false);
        cancelCharge();
        CHARGE.cancel(false);
        boolean ranged=bow(mc);
        if(ranged || move==WarriorMove.LEFT){
            chargeKey=move;
            chargeMove=ranged?move:WarriorMove.HORIZONTAL;
            if(CHARGE.begin(tick)){
                chargeOwner=new InputOwner(mc);
                if(ranged)WarriorComboInputPacket.send(move,WarriorComboInputPacket.CHARGE_START);
            }
        }else WarriorComboInputPacket.send(move);
    }

    private static void updateCharge(Minecraft mc,boolean down){
        boolean held=CHARGE.held();
        boolean valid=chargeOwner!=null && combatReady(mc) && chargeOwner.matches(mc);
        switch(CHARGE.update(down,valid,tick)){
            case HOLD -> WarriorComboInputPacket.send(chargeMove,WarriorComboInputPacket.HOLD);
            case KEEPALIVE -> WarriorComboInputPacket.send(chargeMove,WarriorComboInputPacket.KEEPALIVE);
            case RELEASE -> {
                if(held)WarriorComboInputPacket.send(chargeMove,WarriorComboInputPacket.RELEASE);
                else WarriorComboInputPacket.send(chargeKey);
            }
            case CANCEL -> {if(held || chargeKey==chargeMove)WarriorStepPacket.send(WarriorStepPacket.CANCEL);}
            default -> {}
        }
        if(!CHARGE.active())chargeOwner=null;
    }

    private static void input(Minecraft mc,int action,boolean q,boolean e,boolean attack){
        WarriorMove move=q?WarriorMove.LEFT:e?WarriorMove.RIGHT:attack?WarriorMove.HORIZONTAL:null;
        if(move==null)return;
        if(q || e) {
            int keys=INPUT.event(q,e,action==GLFW.GLFW_PRESS,action==GLFW.GLFW_RELEASE,reserveBindings(mc));
            // Keyboard clicks have already been queued. Mouse clicks are drained at tick start.
            if((keys & 1)!=0) swallowConflicts(mc.options,LEFT);
            if((keys & 2)!=0) swallowConflicts(mc.options,RIGHT);
        }
        if(action==GLFW.GLFW_RELEASE){
            if(attack && rushOwner!=null && rushOwner.matches(mc) && combatReady(mc) && bow(mc)
                    && tick-rushPressed<ComboTracker.HOLD_TICKS)WarriorComboInputPacket.send(WarriorMove.HORIZONTAL);
            if(attack)stopRush(mc);
            if(move==chargeKey && CHARGE.active())updateCharge(mc,false);
        }else if(action==GLFW.GLFW_PRESS && combatReady(mc)){
            if(move==WarriorMove.HORIZONTAL && !bow(mc) && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                    && !(hit.getEntity() instanceof net.minecraft.world.entity.LivingEntity))return;
            if(move==WarriorMove.HORIZONTAL && !com.tnc.tnc.warrior.WarriorReach.heavy(WarriorWeapons.family(mc.player.getMainHandItem()))
                    && (bow(mc) || mc.hitResult==null || mc.hitResult.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK)){
                rushOwner=new InputOwner(mc);
                rushPressed=tick;
                if(bow(mc))return;
            }else stopRush(mc);
            pressMove(move);
        }
    }

    private static void resetInput() {
        INPUT.clear();
        stopRush(Minecraft.getInstance());
        CHARGE.cancel(false);
        PARRY.cancel(false);
        chargeOwner=null;
        parryOwner=null;
        stepPending=false;
        stepWasDown=false;
    }
    /** Physical press events retain very short combo taps that polling isDown can miss. */
    @SubscribeEvent public static void key(InputEvent.Key event){
        var minecraft=Minecraft.getInstance();
        int key=event.getKey(),scan=event.getScanCode();
        if(minecraft.options.keyUse.matches(key,scan)){
            if(event.getAction()==GLFW.GLFW_RELEASE)cancelParry(false);
            return;
        }
        input(minecraft,event.getAction(),LEFT.matches(key,scan),RIGHT.matches(key,scan),
                minecraft.options.keyAttack.matches(key,scan));
    }
    /** Run after block/entity interactions: chests and trading retain their ordinary right click. */
    @SubscribeEvent public static void use(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event){
        var mc=Minecraft.getInstance();
        if(!event.getLevel().isClientSide || event.getEntity()!=mc.player
                || event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND || !combatReady(mc)
                || mc.player.isShiftKeyDown())return;
        event.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);event.setCanceled(true);
        if(PARRY.begin(tick)){
            cancelCharge();
            parryOwner=new InputOwner(mc);
            WarriorComboInputPacket.send(WarriorMove.RIGHT,WarriorComboInputPacket.PARRY_START);
        }
    }
    @SubscribeEvent public static void attackKey(InputEvent.InteractionKeyMappingTriggered event){
        var mc=Minecraft.getInstance();
        // Only a bow consumes the attack key. Melee keeps native hit and mining events.
        if(event.isAttack() && combatReady(mc) && bow(mc)){
            event.setCanceled(true);
            event.setSwingHand(false);
        }
        if(event.isUseItem()&&combatReady(Minecraft.getInstance())&&(PARRY.active()||PARRY.blocked())){
            event.setCanceled(true);event.setSwingHand(false);
        }
    }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Pre event){
        var minecraft=Minecraft.getInstance();
        int button=event.getButton();
        if(minecraft.options.keyUse.matchesMouse(button)){
            if(event.getAction()==GLFW.GLFW_RELEASE)cancelParry(false);
            return;
        }
        input(minecraft,event.getAction(),LEFT.matchesMouse(button),RIGHT.matchesMouse(button),
                minecraft.options.keyAttack.matchesMouse(button));
    }

    @SubscribeEvent public static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event){resetInput();}
    @SubscribeEvent public static void clone(net.minecraftforge.client.event.ClientPlayerNetworkEvent.Clone event){resetInput();}

    /**
     * 把与连招键同键的原版按键点击全部吃掉，而不只是 Q/E 这两个默认对。
     *
     * <p>玩家把连招改到别的键（比如 F、1、聊天键）时，原版动作同样会在
     * {@code handleKeybinds} 里触发；这里统一清掉。攻击/使用两个鼠标键位不动：
     * 左键本身就是横斩，吃掉反而会让原版攻击失效。
     */
    private static void swallowConflicts(net.minecraft.client.Options options, KeyMapping combo) {
        if (combo.isUnbound()) {
            return;
        }
        for (KeyMapping mapping : options.keyMappings) {
            if (mapping == LEFT || mapping == RIGHT || mapping == STEP || mapping == combo) {
                continue;
            }
            if (mapping == options.keyAttack || mapping == options.keyUse) {
                continue;
            }
            if (!combo.getKey().equals(mapping.getKey())) {
                continue;
            }
            while (mapping.consumeClick()) {
                // 故意空转：只清点击计数
            }
        }
    }

    /** 按键注册入口，由 {@code TNMod.ClientModEvents} 显式调用（不用嵌套类自动订阅，见 WarriorPracticeKeys）。 */
    public static final class Registration {
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(INSPECT);
            event.register(LEFT);
            event.register(RIGHT);
            event.register(STEP);
        }
    }
}
