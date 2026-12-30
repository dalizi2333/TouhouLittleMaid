package com.github.tartaricacid.touhoulittlemaid.client.resource.pojo;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;

import net.minecraft.resources.Identifier;

import java.util.List;
import javax.annotation.Nullable;

public interface IModelInfo {
    // 服务端也要解析模型包元数据。这里只生成标识，不初始化客户端动画库。
    static Identifier defaultAnimation(String name) {
        return Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "animation/" + name + ".animation.json");
    }

    static Identifier createCacheIconId(Identifier modelId) {
        String namespace = modelId.getNamespace();
        String path = modelId.getPath();
        return Identifier.fromNamespaceAndPath(namespace, path + "/cache");
    }

    Identifier getModelId();

    Identifier getCacheIconId();

    String getName();

    Identifier getModel();

    boolean isGeckoModel();

    @Nullable
    List<Identifier> getAnimation();

    Identifier getTexture();

    @Nullable
    List<Identifier> getExtraTextures();

    List<String> getDescription();

    float getRenderItemScale();

    <T extends IModelInfo> T decorate();

    <T extends IModelInfo> T extra(Identifier newModelId, Identifier texture);
}
