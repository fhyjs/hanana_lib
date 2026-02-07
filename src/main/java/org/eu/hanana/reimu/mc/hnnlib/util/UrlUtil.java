package org.eu.hanana.reimu.mc.hnnlib.util;

import org.eu.hanana.reimu.mc.hnnlib.url.HananaInternalUrlFactory;

import java.net.URLStreamHandlerFactory;

public class UrlUtil {
    public static void registerDefaultFactory(URLStreamHandlerFactory factory){
        HananaInternalUrlFactory.factories.add(factory);
    }
}
