package org.eu.hanana.reimu.mc.hnnlib.url;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.net.URLStreamHandlerFactory;

public abstract class HananaUrlFactory implements URLStreamHandlerFactory {
    @Override
    public URLStreamHandler createURLStreamHandler(String protocol) {
        if (protocol().equals(protocol)) return createURLStreamHandler();
        return null;
    }
    public abstract URLStreamHandler createURLStreamHandler();
    public abstract String protocol();

    @Override
    public String toString() {
        return "HananaUrlFactory [%s:]".formatted(protocol());
    }
}
