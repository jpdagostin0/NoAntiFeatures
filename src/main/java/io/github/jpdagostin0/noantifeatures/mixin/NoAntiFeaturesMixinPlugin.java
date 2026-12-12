package io.github.jpdagostin0.noantifeatures.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Supplies the mixin list from {@code noantifeatures.mixins.idx}, which the build generates from the
 * compiled mixin classes. Mixins Stonecutter commented out for this version never get compiled, so
 * they are simply absent; {@code client.*} mixins are skipped on dedicated servers.
 * Plain Java on purpose: it loads before the Kotlin runtime on NeoForge.
 */
public final class NoAntiFeaturesMixinPlugin implements IMixinConfigPlugin {
    private static final String INDEX = "/noantifeatures.mixins.idx";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        boolean server = MixinEnvironment.getCurrentEnvironment().getSide() == MixinEnvironment.Side.SERVER;
        List<String> mixins = new ArrayList<>();
        try (InputStream in = NoAntiFeaturesMixinPlugin.class.getResourceAsStream(INDEX)) {
            if (in == null) return mixins;
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                if (server && line.startsWith("client.")) continue;
                mixins.add(line);
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not read " + INDEX, e);
        }
        return mixins;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
