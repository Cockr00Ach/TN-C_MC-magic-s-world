package com.tnc.animalclient;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Mob;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Only TN-C's own names are reflected. Never assume a vanilla data watcher index. */
final class Signals {
    private final Map<String,Optional<Method>> methods=new HashMap<>();
    private EntityDataAccessor<?> show;
    private boolean tried;

    boolean showing(Mob mob) {
        if (!tried) {
            tried=true;
            try {
                var f=mob.getClass().getDeclaredField("SHOW");
                f.setAccessible(true);
                show=(EntityDataAccessor<?>)f.get(null);
            } catch (ReflectiveOperationException | RuntimeException e) {
                AnimalClient.LOG.warn("Cannot read Wildling.SHOW",e);
            }
        }
        return show!=null && mob.getEntityData().get(show) instanceof Number n && n.intValue()!=0;
    }

    private Object call(Mob mob,String name,boolean partial,float dt) {
        var found=methods.computeIfAbsent(name,k->{
            try {
                var type=mob==null?Class.forName("com.tnc.tnc.mana.sight.client.ManaSightClient"):mob.getClass();
                return Optional.of(partial?type.getMethod(k,float.class):type.getMethod(k));
            } catch (ReflectiveOperationException e) {
                AnimalClient.LOG.warn("TN-C animation signal not available: {}",k);
                return Optional.empty();
            }
        });
        if (found.isEmpty()) return null;
        try {
            return partial?found.get().invoke(mob,dt):found.get().invoke(mob);
        } catch (ReflectiveOperationException e) {
            methods.put(name,Optional.empty());
            AnimalClient.LOG.warn("TN-C animation signal disabled: {}",name,e);
            return null;
        }
    }
    boolean flag(Mob mob,String name) {return Boolean.TRUE.equals(call(mob,name,false,0));}
    float amount(Mob mob,String name,float dt) {
        return call(mob,name,true,dt) instanceof Number n?n.floatValue():0;
    }
    int schoolSize(Mob mob) {
        return call(mob,"schoolSize",false,0) instanceof Number n?Math.max(1,Math.min(44,n.intValue())):1;
    }
}
