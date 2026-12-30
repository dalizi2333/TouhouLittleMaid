package com.github.tartaricacid.touhoulittlemaid.molang.runtime;

import java.util.HashMap;
import java.util.Map;

public class HashMapStruct implements Struct {
    private final Map<String, Object> properties;
    private final boolean isRightValue;

    public HashMapStruct() {
        this(false);
    }

    public HashMapStruct(boolean isRightValue) {
        this.properties = new HashMap<>();
        this.isRightValue = isRightValue;
    }

    private HashMapStruct(Map<String, Object> properties) {
        this.properties = properties;
        this.isRightValue = false;
    }

    @Override
    public Object getProperty(String name) {
        return properties.get(name);
    }

    @Override
    public void putProperty(String name, Object value) {
        properties.put(name, value);
    }

    @Override
    public Struct copy() {
        if (isRightValue) {
            return new HashMapStruct(properties);
        } else {
            return new HashMapStruct(new HashMap<>(properties));
        }
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("struct{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : properties.entrySet()) {
            if (!first) {
                builder.append(", ");
            }
            first = false;
            builder.append(String.format("%s=%s", entry.getKey(), entry.getValue() == null ? "null" : entry.getValue().toString()));
        }
        builder.append("}");
        return builder.toString();
    }
}
