package com.github.tartaricacid.touhoulittlemaid.util;

import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import net.minecraft.resources.Identifier;

import java.io.IOException;

/** Resource pack identifiers keep their namespaced string representation. */
public final class MaidIdentifierAdapter extends TypeAdapter<Identifier> {
    public static final TypeAdapter<Identifier> INSTANCE = new MaidIdentifierAdapter().nullSafe();

    @Override
    public void write(JsonWriter out, Identifier value) throws IOException {
        out.value(value.toString());
    }

    @Override
    public Identifier read(JsonReader in) throws IOException {
        String text = in.nextString();
        Identifier value = Identifier.tryParse(text);
        if (value == null) {
            throw new JsonParseException("Invalid identifier at " + in.getPreviousPath());
        }
        return value;
    }
}
