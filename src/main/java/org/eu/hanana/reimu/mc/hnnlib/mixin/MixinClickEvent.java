package org.eu.hanana.reimu.mc.hnnlib.mixin;

import net.minecraft.network.chat.ClickEvent;

import org.eu.hanana.reimu.mc.hnnlib.HananaLib;
import org.eu.hanana.reimu.mc.hnnlib.api.IActionEventRegister;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

@Mixin(ClickEvent.Action.class)
public class MixinClickEvent {
    @Unique
    private static Object hanana$object;
    @Unique
    private static boolean chatimage$internal;
    @Unique
    private static ClickEvent.Action[] chatimage$cache;
    @Inject(method = {"values"},at=@At("RETURN"), cancellable = true)
    private static void values(CallbackInfoReturnable<ClickEvent.Action[]> cir){

        if (chatimage$internal) return;
        if (chatimage$cache != null) {
            cir.setReturnValue(chatimage$cache);
            return;
        }
        if (hanana$object==null) hanana$object= new Object();
        //noinspection SynchronizeOnNonFinalField
        synchronized (hanana$object) {
            chatimage$internal = true;
            ArrayList<ClickEvent.Action> actionsHoverEvent = new ArrayList<>(List.of(cir.getReturnValue()));

            // 使用Java原生的ServiceLoader扫描META-INF/services/下的配置
            ServiceLoader<IActionEventRegister> serviceLoader = ServiceLoader.load(IActionEventRegister.class);
            // 遍历所有实现类并缓存
            for (IActionEventRegister service : serviceLoader) {
                List<ClickEvent.Action> clickActions = service.getClickActions();
                if (clickActions!=null)
                    actionsHoverEvent.addAll(clickActions);
            }
            //actionsHoverEvent.add(Actions.getViewImage());

            chatimage$cache = actionsHoverEvent.toArray(new ClickEvent.Action[0]);
            cir.setReturnValue(chatimage$cache);
            HananaLib.LOGGER.info("Click events:");
            for (ClickEvent.Action action : actionsHoverEvent) {
                HananaLib.LOGGER.info(String.valueOf(action));
            }
            chatimage$internal = false;
        }
    }
}
