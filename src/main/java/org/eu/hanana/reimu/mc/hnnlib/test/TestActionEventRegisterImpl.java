package org.eu.hanana.reimu.mc.hnnlib.test;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import org.eu.hanana.reimu.mc.hnnlib.HananaLib;
import org.eu.hanana.reimu.mc.hnnlib.api.IActionEventRegister;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TestActionEventRegisterImpl implements IActionEventRegister {
    @Override
    public @Nullable List<HoverEvent.Action> getHoverActions() {
        HananaLib.LOGGER.info("Registering Hover Events");
        return null;
    }

    @Override
    public @Nullable List<ClickEvent.Action> getClickActions() {
        HananaLib.LOGGER.info("Registering Click Events");
        return null;
    }
}
