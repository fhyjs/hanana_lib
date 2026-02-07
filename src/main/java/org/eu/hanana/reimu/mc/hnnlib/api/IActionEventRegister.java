package org.eu.hanana.reimu.mc.hnnlib.api;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface IActionEventRegister {
    @Nullable List<HoverEvent.Action> getHoverActions();
    @Nullable List<ClickEvent.Action> getClickActions();
}
