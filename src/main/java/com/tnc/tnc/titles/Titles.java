package com.tnc.tnc.titles;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.titles.Title.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class Titles {
    private static final String KEY="tnc.titles";
    private static CompoundTag child(CompoundTag tag,String key) {
        if(!tag.contains(key,10)) tag.put(key,new CompoundTag());
        return tag.getCompound(key);
    }
    static CompoundTag data(Player p) {
        return child(child(p.getPersistentData(),Player.PERSISTED_NBT_TAG),KEY);
    }
    static long now(Player p) { return p.level().getGameTime(); }
    public static Title active(Player p) {
        if(!(p instanceof ServerPlayer)) return null;
        return Title.of(data(p).getString("active"));
    }
    public static boolean has(Player p,Title title) { return active(p)==title; }
    static int count(ServerPlayer p,Title t) { return data(p).getInt(t.id); }
    static boolean owned(ServerPlayer p,Title t) { return count(p,t)>=t.goal; }
    static void progress(ServerPlayer p,Title t,int n) {
        if(owned(p,t)||p.isSpectator())return;
        boolean tracking=t.id.equals(data(p).getString("track"));
        if(tracking&&t.canTrack(n)&&n>count(p,t))TitleCombat.hint(p,t.label+"  "+n+" / "+t.goal);
        data(p).putInt(t.id,Math.min(t.goal,Math.max(0,n)));
        if(n>=t.goal) {
            data(p).remove("seen_"+t.id);
            if(tracking)data(p).remove("track");
            p.sendSystemMessage(Component.literal("§6称号解锁  §f"+t.label+"   §7在称号册中佩戴"));
            if(t.surprise())TitleNet.view(p,false);
        }
    }
    public static boolean earned(ServerPlayer p,Title t){return owned(p,t);}
    public static void tribal(ServerPlayer p,Title t,int amount){
        if(t.tribe()&&amount>0&&!owned(p,t))progress(p,t,count(p,t)+amount);
    }
    static void add(ServerPlayer p,Title t) { progress(p,t,count(p,t)+1); }
    static void unique(ServerPlayer p,Title t,String id) {
        if(owned(p,t))return;
        CompoundTag seen=child(data(p),"seen_"+t.id);
        if(!seen.contains(id)) {
            seen.putBoolean(id,true);
            add(p,t);
        }
    }
    static boolean ready(Player p,String key,int duration) {
        var n=data(p);
        if(n.getLong(key)>now(p))return false;
        n.putLong(key,now(p)+duration);
        return true;
    }
    static void combat(ServerPlayer p) { data(p).putLong("combat",now(p)+200); }
    static boolean fighting(Player p) { return data(p).getLong("combat")>now(p); }
    static TitleLoadout slots(ServerPlayer p) {
        var n=data(p);
        return new TitleLoadout(n.getString("show"),n.getString("active"),n.getBoolean("hidden"));
    }
    static String publicId(ServerPlayer p) {
        return slots(p).visible();
    }
    static long appearance(ServerPlayer p, String visible) {
        Title t=Title.of(visible);
        if (t==null) return 0L;
        var saved=data(p).getCompound("styles");
        return (saved.contains(t.id,4) ? TitleStyle.resolve(t,saved.getLong(t.id)) : TitleStyle.preset(t)).packed();
    }

    static void style(ServerPlayer p, String id, long bits) {
        Title t=Title.of(id);
        TitleStyle style=TitleStyle.unpack(bits);
        if (t==null || style==null || !ready(p,"request_style",2)) return;
        if (!owned(p,t)) {
            TitleNet.view(p,false);
            return;
        }
        long before=appearance(p,id);
        var saved=child(data(p),"styles");
        if (style.equals(TitleStyle.preset(t))) saved.remove(id);
        else saved.putLong(id,bits);
        if (before!=bits && id.equals(publicId(p))) TitleNet.broadcast(p);
        TitleNet.view(p,false);
    }

    static CompoundTag snapshot(ServerPlayer p) {
        var n=data(p);
        var out=new CompoundTag();
        for(Title t:values()){
            int value=n.getInt(t.id);
            if(!t.concealed(value))out.putInt(t.id,value);
        }
        var styles=new CompoundTag();
        var saved=n.getCompound("styles");
        for (Title t:values()) if(saved.contains(t.id,4) && owned(p,t)) styles.putLong(t.id,saved.getLong(t.id));
        out.put("styles",styles);
        out.putString("show",n.getString("show"));
        Title tracked=Title.of(n.getString("track"));
        if(tracked!=null&&tracked.canTrack(n.getInt(tracked.id)))out.putString("track",tracked.id);
        out.putString("active",n.getString("active"));
        out.putBoolean("hidden",n.getBoolean("hidden"));
        out.putFloat("record",recordFor(p).score);
        out.putString("best",n.getString("best"));
        for(int i=0;i<5;i++)for(String prefix:List.of("trade","flower")){
            String key=prefix+i;
            if(n.contains(key))out.putString(key,n.getString(key));
        }
        out.putInt("wait",(int)Math.max(0,n.getLong("combat")-now(p)));
        return out;
    }
    static void action(ServerPlayer p,String op,String id) {
        var n=data(p);
        if(!List.of("open","hide","show","active","refresh","track").contains(op)||!ready(p,"request_"+op,op.equals("refresh")?10:1))return;
        if(op.equals("track")){
            var t=Title.of(id);
            if(id.isEmpty()||t!=null&&t.canTrack(count(p,t)))n.putString("track",id);
        }
        var old=slots(p);
        var next=old.change(op,id,t->owned(p,t),fighting(p));
        if(!next.equals(old)){
            n.putString("show",next.show());n.putString("active",next.active());
            n.putBoolean("hidden",next.hidden());
            if(!old.active().equals(next.active())){
                n.remove("regen");n.remove("guard");n.remove("opener");n.remove("escape");
                TitleEffects.refresh(p);
            }
            if(!old.visible().equals(next.visible()))TitleNet.broadcast(p);
            else if(!old.active().equals(next.active()))TitleNet.name(p,p);
        }
        TitleNet.view(p,op.equals("open"));
    }

    static final class Record extends SavedData {
        float score=100;
        String player="";
        static Record load(CompoundTag n) {
            Record r=new Record();
            r.score=Math.max(100,n.getFloat("score"));r.player=n.getString("player");
            return r;
        }
        public CompoundTag save(CompoundTag n) {
            n.putFloat("score",score);n.putString("player",player);return n;
        }
    }
    static Record recordFor(ServerPlayer p){
        return p.server.overworld().getDataStorage().computeIfAbsent(Record::load,Record::new,"tnc_title_record");
    }
    static void record(ServerPlayer p,float actual,String weapon) {
        var r=recordFor(p);
        if(!Float.isFinite(actual)||actual<=r.score)return;
        var previous=r.player;
        r.score=actual;r.player=p.getStringUUID();r.setDirty();
        data(p).putString("best",String.format(Locale.ROOT,"%.1f · %s · %s",actual,weapon,java.time.LocalDate.now()));
        add(p,CROWN);
        if(!previous.equals(r.player))for(var other:p.server.getPlayerList().getPlayers())
            if(previous.equals(other.getStringUUID()))reconcile(other);
    }
    static void reconcile(ServerPlayer p) {
        if(recordFor(p).player.equals(p.getStringUUID()))add(p,CROWN);
        else if(owned(p,CROWN)){
            clear(p,CROWN);add(p,FORMER);
        }
    }
    static void clear(ServerPlayer p,Title t) {
        var n=data(p);
        n.remove(t.id);n.remove("seen_"+t.id);
        for(String k:List.of("show","active"))if(n.getString(k).equals(t.id))n.remove(k);
        TitleEffects.refresh(p);TitleNet.broadcast(p);
        if(t.surprise())TitleNet.view(p,false);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            // A pre-update save can still be tracking a now-hidden title.
            var tracked=Title.of(data(p).getString("track"));
            if(tracked!=null&&tracked.surprise())data(p).remove("track");
            reconcile(p);TitleEffects.refresh(p);TitleNet.broadcast(p);
        }
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(e.getEntity() instanceof ServerPlayer p){TitleEffects.refresh(p);TitleNet.broadcast(p);}
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getTarget() instanceof ServerPlayer other)TitleNet.name(other,p);
    }
    /** Allows quest rewards to grant a title without altering the current loadout. */
    public static void reward(ServerPlayer p,Title title) {
        if(title!=CROWN)progress(p,title,title.goal);
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e) {
        var root=Commands.literal("tnc_title").executes(c->{TitleNet.view(c.getSource().getPlayerOrException(),true);return 1;});
        for(String op:List.of("grant","revoke"))
            root.then(Commands.literal(op).requires(s->s.hasPermission(2))
              .then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("title",StringArgumentType.word())
              .suggests((c,b)->SharedSuggestionProvider.suggest(Arrays.stream(values()).filter(t->t!=CROWN).map(t->t.id),b))
              .executes(c->{
                var p=EntityArgument.getPlayer(c,"player");
                var t=Title.of(StringArgumentType.getString(c,"title"));
                if(t==null||t==CROWN){c.getSource().sendFailure(Component.literal("称号不存在或由全服纪录决定"));return 0;}
                if(op.equals("grant"))reward(p,t);else clear(p,t);
                c.getSource().sendSuccess(()->Component.literal(p.getScoreboardName()+" · "+t.labelFor(count(p,t))+" · "+op),false);
                return 1;
              }))));
        e.getDispatcher().register(root);
    }
}
