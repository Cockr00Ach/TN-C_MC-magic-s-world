package com.tnc.expedition;

import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.*;
import net.minecraft.ChatFormatting;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.mojang.brigadier.arguments.StringArgumentType;

@Mod.EventBusSubscriber(modid="tnc_expedition")
public final class Study {
    private record Lesson(String task,String question,String correct,String wrong) {}
    private static final List<Lesson> lessons=List.of(
        new Lesson("read_passive","穹顶刚碎，下一击马上就到。现在能靠它挡住吗？","不能。穹顶恢复前先撤到掩体后。","原地等待穹顶立即再生"),
        new Lesson("read_beam","远处星光只在你眼前亮起，要不要等同伴确认？","立即横向离开射线。被瞄准者才看得到那道星光。","等队友也看到星光再移动"),
        new Lesson("read_aim","准星附近同时有敌人和牧场动物，怎样判断锁到了谁？","先读准星旁的目标卡和标记，确认名称再决定是否施放。","只凭距离判定最近的目标"),
        new Lesson("read_orb","一只小怪躲进庄稼地，能用光球在田边截杀吗？","把它引离农田和牲畜再作战，光球的爆裂与草木枯萎都会波及周围。","贴着庄稼引爆光球"),
        new Lesson("read_shield","前方有箭，后方着火。举盾站住就安全了吗？","先脱离火焰，再转身面向箭矢。正面护盾挡不住火和背袭。","举盾后原地抵挡所有方向"),
        new Lesson("read_jump","鸦步标记在石缝里，松手却仍在原地，先查哪里？","检查落点能否容身，再选一块开阔平台。","对石缝反复释放"),
        new Lesson("read_authority","只想进领域躲避，打开裂隙后该按哪边？","右键进入。左键蓄积死亡之波，队友在附近时别试。","按住左键蓄力"),
        new Lesson("read_realm","刚被领域从致命伤中救下，立刻回战场还能再逃一次吗？","先看冷却。默认六十秒内再次遭受致命打击可能真正死亡。","立刻返回，领域能连续救援"),
        new Lesson("read_feathers","敌群已贴身包围，该辨认哪个按键？","不眠之眼开启时右键发动鸦之环，左键面向前方齐射。","按左键向前齐射"),
        new Lesson("read_rain","羽雨落下时队友穿过准星，该如何处理？","停止引导并移开视线。落点随视线改变，先让队友撤离。","保持引导，准星跟着同伴移动"),
        new Lesson("read_mortify","同伴还在范围内，能拿死灭给他演示冥界入口吗？","不能。玩家结局受服务端设置影响，不主动把同伴送入冥界。","贴近同伴，直接对他演示"),
        new Lesson("read_doppel","替身潜行归来，如何主动恢复本来面貌？","选中死灭，右键打开替身列表，再选择自己。","重新进入领域等待外貌改变")
    );
    private record Paper(Lesson lesson,String nonce,boolean first,long expires){}
    private static final Map<UUID,Paper> papers=new HashMap<>();
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event){
        var root=Commands.literal("omstudy");
        for(var lesson:lessons)root.then(Commands.literal(lesson.task.substring(5)).executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();
            if(p.isSpectator())return 0;
            var nonce=UUID.randomUUID().toString();
            boolean first=p.getRandom().nextBoolean();
            papers.put(p.getUUID(),new Paper(lesson,nonce,first,p.serverLevel().getGameTime()+1200));
            p.sendSystemMessage(Component.literal("✦ "+lesson.question).withStyle(ChatFormatting.GOLD));
            for(boolean a:new boolean[]{true,false}){
                String cmd="/omstudy answer "+nonce+(a?"a":"b");
                String text=(a?"  甲 · ":"  乙 · ")+(a==first?lesson.correct:lesson.wrong);
                p.sendSystemMessage(Component.literal(text).withStyle(s->s.withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,cmd))));
            }
            return 1;
        }));
        root.then(Commands.literal("answer").then(Commands.argument("key",StringArgumentType.word()).executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();
            var paper=papers.get(p.getUUID());
            String key=StringArgumentType.getString(ctx,"key");
            if(paper==null||!(key.equals(paper.nonce+"a")||key.equals(paper.nonce+"b"))||
                p.serverLevel().getGameTime()>paper.expires||p.isSpectator()){
                p.sendSystemMessage(Component.literal("请重新翻开这页手册。"));return 0;
            }
            papers.remove(p.getUUID());
            boolean pass=paper.first==key.endsWith("a");
            if(pass)FieldNotes.award(p,paper.lesson.task);
            p.sendSystemMessage(Component.literal(pass?"答得好。协会已收录你的答卷。":"再读一遍手册，想想战场上的同伴。"));
            return pass?1:0;
        })));
        event.getDispatcher().register(root);
    }
    @SubscribeEvent
    public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){papers.clear();}
    @SubscribeEvent
    public static void logout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)papers.remove(p.getUUID());
    }
}
