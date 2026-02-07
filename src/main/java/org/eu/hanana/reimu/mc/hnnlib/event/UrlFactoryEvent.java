package org.eu.hanana.reimu.mc.hnnlib.event;

import net.neoforged.bus.api.Event;
import org.eu.hanana.reimu.mc.hnnlib.url.HananaInternalUrlFactory;
import org.eu.hanana.reimu.mc.hnnlib.url.HananaUrlFactory;

public  class UrlFactoryEvent extends Event {
    public void register(HananaUrlFactory hananaUrlFactory){
        HananaInternalUrlFactory.factories.add(hananaUrlFactory);
    }
}
