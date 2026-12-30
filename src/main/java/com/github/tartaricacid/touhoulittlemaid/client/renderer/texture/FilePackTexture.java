package com.github.tartaricacid.touhoulittlemaid.client.renderer.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class FilePackTexture extends SizeTexture {
    private final Identifier texturePath;
    private final Path rootPath;
    private int width = 16;
    private int height = 16;

    public FilePackTexture(Path rootPath, Identifier texturePath) {
        super(texturePath);
        this.rootPath = rootPath;
        this.texturePath = texturePath;
    }

    @Override
    public boolean isExist() {
        File textureFile = rootPath.resolve("assets").resolve(texturePath.getNamespace()).resolve(texturePath.getPath()).toFile();
        return textureFile.isFile();
    }

    @Override
    public TextureContents loadContents(ResourceManager manager) throws IOException {
        Path assets = rootPath.resolve("assets").toAbsolutePath().normalize();
        Path path = assets.resolve(texturePath.getNamespace()).resolve(texturePath.getPath()).normalize();
        if (!path.startsWith(assets)) {
            throw new IOException("Texture outside model pack: " + texturePath);
        }
        try (InputStream input = Files.newInputStream(path)) {
            return decode(input);
        }
    }

    private TextureContents decode(InputStream input) throws IOException {
        var image = NativeImage.read(input);
        width = image.getWidth();
        height = image.getHeight();
        return new TextureContents(image, null);
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }
}
