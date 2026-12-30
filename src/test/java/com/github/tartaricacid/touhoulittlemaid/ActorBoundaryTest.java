package com.github.tartaricacid.touhoulittlemaid;

import com.github.tartaricacid.touhoulittlemaid.compat.ysm.YsmCompat;
import com.github.tartaricacid.touhoulittlemaid.network.message.YsmMaidModelPackage;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

public class ActorBoundaryTest {
    @Test
    public void selectionCarriesIdentityAndLocalKeyOnly() {
        var identity = UUID.randomUUID();
        var data = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        try {
            for (String key : List.of("", "@example", "本地测试")) {
                var input = new YsmMaidModelPackage(37, identity, key, key.isEmpty() ? 0 : 2);
                YsmMaidModelPackage.STREAM_CODEC.encode(data, input);
                assertEquals(input, YsmMaidModelPackage.STREAM_CODEC.decode(data));
                assertFalse(data.isReadable());
            }
        } finally {
            data.release();
        }
    }

    @Test
    public void rejectPathsFormattingAndRemoteKeys() {
        for (String key : List.of("", "@example", "maid 02", "本地测试")) {
            assertTrue(key, YsmCompat.validFolder(key));
        }
        for (String key : List.of(".", "..", "raw/file", "raw\\file", "ysm:active", "@session", "a\nb",
                " mask", "test§a", "a".repeat(256))) {
            assertFalse(key, YsmCompat.validFolder(key));
        }
        assertEquals(0, YsmCompat.index(""));
        assertEquals(8, YsmCompat.index("08"));
        for (String value : List.of("+2", "-1", "2 ", "2.0", "2147483648")) {
            assertEquals(-1, YsmCompat.index(value));
        }
    }

    @Test
    public void commonDescriptorsResolveWithoutRenderingOrOptionalMods() throws Exception {
        URL code = TouhouLittleMaid.class.getProtectionDomain().getCodeSource().getLocation();
        String root = getClass().getPackageName() + ".";
        try (var isolated = new URLClassLoader(new URL[]{code}, getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("net.minecraft.client.") || name.startsWith("net.neoforged.neoforge.client.")
                        || name.startsWith("com.mojang.blaze3d.") || name.startsWith("com.tacz.")
                        || name.startsWith("com.elfmcys.ysm.") || name.startsWith("mods.flammpfeil.")
                        || name.startsWith("dev.engine_room.flywheel.backend.")
                        || (name.startsWith(root + "client.") && !name.startsWith(root + "client.resource.pojo."))) {
                    throw new ClassNotFoundException(name);
                }
                if (!name.startsWith(root)) return super.loadClass(name, resolve);
                Class<?> loaded = findLoadedClass(name);
                if (loaded == null) loaded = findClass(name);
                if (resolve) resolveClass(loaded);
                return loaded;
            }
        }) {
            for (String type : List.of("TouhouLittleMaid", "api.ILittleMaid", "api.backpack.IMaidBackpack",
                    "api.backpack.IMaidBackpack$Appearance", "entity.backpack.BackpackManager",
                    "entity.backpack.BigBackpack", "entity.backpack.CraftingTableBackpack", "entity.backpack.EmptyBackpack",
                    "entity.backpack.EnderChestBackpack", "entity.backpack.FurnaceBackpack", "entity.backpack.MiddleBackpack",
                    "entity.backpack.SmallBackpack", "entity.backpack.TankBackpack", "entity.passive.EntityMaid",
                    "compat.ysm.YsmCompat", "network.message.YsmMaidModelPackage", "network.NetworkHandler")) {
                Class<?> common = Class.forName(root + type, false, isolated);
                assertSame(isolated, common.getClassLoader());
                common.getDeclaredConstructors();
                common.getDeclaredFields();
                common.getDeclaredMethods();
            }
        }
    }
}
