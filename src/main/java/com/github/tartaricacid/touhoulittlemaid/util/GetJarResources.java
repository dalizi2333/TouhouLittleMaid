package com.github.tartaricacid.touhoulittlemaid.util;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import net.neoforged.fml.ModList;
import org.apache.commons.io.FileUtils;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class GetJarResources {
    private GetJarResources() {
    }

    /**
     * 复制本模组的文件到指定文件夹
     *
     * @param filePath jar 里面的文件地址
     * @param destPath 想要复制到的目录
     * @param fileName 复制后的文件名
     */
    public static void copyTouhouLittleMaidFile(String filePath, Path destPath, String fileName) {
        URL url = TouhouLittleMaid.class.getResource(filePath);
        try {
            if (url != null) {
                FileUtils.copyURLToFile(url, destPath.resolve(fileName).toFile());
            }
        } catch (IOException e) {
            TouhouLittleMaid.LOGGER.error("Failed to copy built-in resource {}", filePath, e);
        }
    }

    @Nullable
    public static InputStream readTouhouLittleMaidFile(String filePath) {
        URL url = TouhouLittleMaid.class.getResource(filePath);
        try {
            if (url != null) {
                return url.openStream();
            }
        } catch (IOException e) {
            TouhouLittleMaid.LOGGER.error("Failed to read built-in resource {}", filePath, e);
        }
        return null;
    }

    public static void copyFolder(String sourcePath, Path targetPath) throws IOException {
        var contents = ModList.get().getModFileById(TouhouLittleMaid.AIC_ID).getFile().getContents();
        String prefix = (sourcePath.startsWith("/") ? sourcePath.substring(1) : sourcePath) + "/";
        Path root = targetPath.toAbsolutePath().normalize();
        // FML 的虚拟模组文件只保证能枚举文件，目录不一定可转换为 URL。
        int[] copied = {0};
        try {
            contents.visitContent(prefix, (name, resource) -> {
                if (!name.startsWith(prefix) || name.endsWith("/")) return;
                Path file = root.resolve(name.substring(prefix.length())).normalize();
                try {
                    if (!file.startsWith(root)) throw new IOException("Invalid built-in pack path");
                    Files.createDirectories(file.getParent());
                    try (var stream = resource.open()) {
                        Files.copy(stream, file, StandardCopyOption.REPLACE_EXISTING);
                    }
                    copied[0]++;
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        if (copied[0] == 0) throw new IOException("Empty built-in pack " + prefix);
        TouhouLittleMaid.LOGGER.info("Installed {} built-in pack files", copied[0]);
    }
}
