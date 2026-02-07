package org.eu.hanana.reimu.mc.hnnlib.coremod;

import net.neoforged.neoforgespi.transformation.ClassProcessorProvider;

public class HananaTransformersProviderImpl implements ClassProcessorProvider {
    @Override
    public void createProcessors(Context context, Collector collector) {
        collector.add(new TransformerUrlSetFactory());
    }
}
