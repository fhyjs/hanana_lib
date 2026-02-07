package org.eu.hanana.reimu.mc.hnnlib.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import org.jetbrains.annotations.NotNull;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ActionEventUtil {
    private static final Map<String,HoverEvent.Action>  HEA_Cache=new HashMap<>();
    private static final Map<String, ClickEvent.Action> CEA_Cache=new HashMap<>();

    /**
     * @param name The name of this action, lowercase letters & numbers or '_' is available.
     * @param codec The codec of argument, must non-null when creating action.
     * @return The new action.
     */
    @NotNull
    public static HoverEvent.Action createOrGetHoverEventAction(String name, @NotNull MapCodec<? extends HoverEvent> codec){
        if (!HEA_Cache.containsKey(name)) {
            Constructor<?> c = HoverEvent.Action.class.getDeclaredConstructors()[0];
            c.setAccessible(true);
            MethodHandle h;
            try {
                h = MethodHandles.lookup().unreflectConstructor(c);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
            int ordinal=0;
            for (HoverEvent.Action value : HoverEvent.Action.values()) {
                if (value.ordinal()>ordinal) ordinal=value.ordinal();
            }
            ordinal+=HEA_Cache.size()+1;
            try {
                HEA_Cache.put(name,(HoverEvent.Action) h.invokeExact(name.toUpperCase(Locale.ROOT), ordinal,name,true,codec));
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        }
        return HEA_Cache.get(name);
    }
    /**
     * @param name The name of this action, lowercase letters & numbers or '_' is available.
     * @param codec The codec of argument, must non-null when creating action.
     * @return The new action.
     */
    @NotNull
    public static ClickEvent.Action createOrGetClickEventAction(String name, @NotNull MapCodec<? extends ClickEvent> codec){
        if (!CEA_Cache.containsKey(name)) {
            Constructor<?> c = ClickEvent.Action.class.getDeclaredConstructors()[0];
            c.setAccessible(true);
            MethodHandle h;
            try {
                h = MethodHandles.lookup().unreflectConstructor(c);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
            int ordinal=0;
            for (ClickEvent.Action value : ClickEvent.Action.values()) {
                if (value.ordinal()>ordinal) ordinal=value.ordinal();
            }
            ordinal+=CEA_Cache.size()+1;
            try {
                CEA_Cache.put(name,(ClickEvent.Action) h.invokeExact(name.toUpperCase(Locale.ROOT), ordinal,name,true,codec));
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        }

        return CEA_Cache.get(name);
    }
}
