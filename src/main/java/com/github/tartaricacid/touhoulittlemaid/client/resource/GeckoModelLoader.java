package com.github.tartaricacid.touhoulittlemaid.client.resource;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockMotion;
import com.github.tartaricacid.touhoulittlemaid.client.resource.pojo.IModelInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;

/** 读取女仆包中标注 is_gecko 的公开基岩动画。几何和材质复用普通模型的加载路径。 */
public final class GeckoModelLoader {
    public static final Identifier DEFAULT_MAID_ANIMATION = IModelInfo.defaultAnimation("maid");
    public static final Identifier DEFAULT_CHAIR_ANIMATION = IModelInfo.defaultAnimation("chair");
    public static final Identifier DEFAULT_TAC_ANIMATION = IModelInfo.defaultAnimation("tac");
    private static BedrockMotion maids;
    private static BedrockMotion chairs;

    public static void reload() {
        maids = new BedrockMotion(false);
        chairs = new BedrockMotion(true);
        readDefault(maids, DEFAULT_MAID_ANIMATION);
        readDefault(maids, DEFAULT_TAC_ANIMATION);
        readDefault(chairs, DEFAULT_CHAIR_ANIMATION);
    }

    private static void readDefault(BedrockMotion target, Identifier id) {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(id)) {
            target.merge(id, stream);
        } catch (IOException e) {
            TouhouLittleMaid.LOGGER.warn("Missing default animation {}", id, e);
        }
    }

    private interface Source {
        InputStream open(String relativePath) throws IOException;
    }

    static List<Object> load(Path root, List<Identifier> files, boolean chair) {
        Path assets = root.resolve("assets").toAbsolutePath().normalize();
        return load(files, chair, path -> {
            Path target = assets.resolve(path).normalize();
            return target.startsWith(assets) && Files.isRegularFile(target) ? Files.newInputStream(target) : null;
        });
    }

    static List<Object> load(ZipFile zip, List<Identifier> files, boolean chair) {
        return load(files, chair, path -> {
            var entry = zip.getEntry("assets/" + path);
            return entry == null ? null : zip.getInputStream(entry);
        });
    }

    private static List<Object> load(List<Identifier> files, boolean chair, Source source) {
        BedrockMotion result = new BedrockMotion(chair);
        BedrockMotion defaults = chair ? chairs : maids;
        if (defaults != null) {
            result.inherit(defaults);
        }
        if (files != null) {
            for (Identifier id : files) {
                if (id.equals(DEFAULT_MAID_ANIMATION) || id.equals(DEFAULT_CHAIR_ANIMATION) || id.equals(DEFAULT_TAC_ANIMATION)) {
                    continue;
                }
                try (InputStream stream = source.open(id.getNamespace() + "/" + id.getPath())) {
                    if (stream != null) {
                        result.merge(id, stream);
                    } else {
                        TouhouLittleMaid.LOGGER.warn("Animation {} missing, using built-in motion", id);
                    }
                } catch (IOException ex) {
                    TouhouLittleMaid.LOGGER.warn("Could not read animation {}", id, ex);
                }
            }
        }
        return List.of(result);
    }
}
