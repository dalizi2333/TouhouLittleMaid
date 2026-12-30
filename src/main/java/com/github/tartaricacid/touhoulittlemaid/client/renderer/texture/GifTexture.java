package com.github.tartaricacid.touhoulittlemaid.client.renderer.texture;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.client.decoder.GifDecoder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TickableTexture;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;

public final class GifTexture extends DynamicTexture implements TickableTexture {
    private final GifDecoder decoder;
    private int frame;
    private int delay;

    private GifTexture(Identifier path, GifDecoder decoder) {
        super(path.toString(), decoder.getFrameSize().width, decoder.getFrameSize().height, true);
        this.decoder = decoder;
        showFrame();
    }

    public static void register(TextureManager textures, Identifier path) {
        if (textures.byPath.get(path) instanceof GifTexture) {
            return;
        }
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(path)) {
            GifDecoder decoder = new GifDecoder();
            decoder.read(stream);
            if (decoder.getFrameCount() == 0) {
                throw new IOException("No GIF frames");
            }
            textures.register(path, new GifTexture(path, decoder));
        } catch (IOException | RuntimeException ex) {
            TouhouLittleMaid.LOGGER.warn("Could not load emoji {}", path, ex);
        }
    }

    @Override
    public void tick() {
        if (--delay <= 0 && decoder.getFrameCount() > 1) {
            frame = (frame + 1) % decoder.getFrameCount();
            showFrame();
        }
    }

    private void showFrame() {
        var image = decoder.getFrame(frame);
        var pixels = getPixels();
        if (pixels != null) {
            for (int y = 0; y < pixels.getHeight(); ++y) {
                for (int x = 0; x < pixels.getWidth(); ++x) {
                    pixels.setPixel(x, y, image.getRGB(x, y));
                }
            }
            upload();
        }
        delay = Math.max(1, decoder.getDelay(frame) / 50);
    }
}
