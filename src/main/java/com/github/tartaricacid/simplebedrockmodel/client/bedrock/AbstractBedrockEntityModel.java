package com.github.tartaricacid.simplebedrockmodel.client.bedrock;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.pojo.*;
import net.minecraft.world.entity.Entity;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;

import java.io.InputStream;

/** 实体脚本仍读取活动实体，调用方只在提取阶段执行。 */
public abstract class AbstractBedrockEntityModel<T extends Entity> extends AbstractBedrockModel {
    public float attackTime;
    public boolean riding;
    public boolean young;

    public AbstractBedrockEntityModel(InputStream stream) {
        super(stream);
    }

    public AbstractBedrockEntityModel(BedrockModelPOJO pojo) throws InvalidVersionSpecificationException {
        super(pojo);
    }

    public AbstractBedrockEntityModel(BedrockModelPOJO pojo, BedrockVersion version) {
        super(pojo, version);
    }

    public AbstractBedrockEntityModel() {
    }

    public abstract void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch);
}
