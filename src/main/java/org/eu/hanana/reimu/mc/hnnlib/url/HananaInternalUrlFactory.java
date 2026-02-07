package org.eu.hanana.reimu.mc.hnnlib.url;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLStreamHandler;
import java.net.URLStreamHandlerFactory;
import java.util.ArrayList;
import java.util.List;

public class HananaInternalUrlFactory implements URLStreamHandlerFactory {
    public static final List<URLStreamHandlerFactory> factories = new ArrayList<>(){
        @Override
        public boolean add(URLStreamHandlerFactory factory) {
            log.info("Register URLStreamHandlerFactory :{}",factory);
            return super.add(factory);
        }
    };
    private static final Logger log = LoggerFactory.getLogger(HananaInternalUrlFactory.class);

    @Override
    public URLStreamHandler createURLStreamHandler(String protocol) {
        for (URLStreamHandlerFactory factory : factories) {
            URLStreamHandler urlStreamHandler = factory.createURLStreamHandler(protocol);
            if (urlStreamHandler!=null) return urlStreamHandler;
        }
        return null;
    }
}
