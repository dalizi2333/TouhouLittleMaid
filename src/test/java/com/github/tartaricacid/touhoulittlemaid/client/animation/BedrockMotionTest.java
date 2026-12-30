package com.github.tartaricacid.touhoulittlemaid.client.animation;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.model.BedrockPart;
import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockExpressions.Frame;
import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockExpressions.State;
import com.github.tartaricacid.touhoulittlemaid.client.animation.script.ModelRendererWrapper;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.minecraft.resources.Identifier;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BedrockMotionTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/touhou_little_maid");
    private static final Path PACK = ASSETS.resolve("tlm_custom_pack/touhou_little_maid-1.0.0/assets/geckolib/animation");

    @Test
    public void bundledAnimationFilesCompileWithoutRejectedTracks() throws IOException {
        List<Path> files = new ArrayList<>();
        for (String id : List.of("maid", "chair", "tac")) {
            files.add(ASSETS.resolve("animation/" + id + ".animation.json"));
        }
        try (var paths = Files.list(PACK)) {
            paths.filter(path -> path.toString().endsWith(".json")).sorted().forEach(files::add);
        }
        assertEquals(60, files.size());
        int total = 0;
        List<String> failures = new ArrayList<>();
        for (Path file : files) {
            BedrockMotion motion = new BedrockMotion(false);
            try (var stream = Files.newInputStream(file)) {
                motion.merge(Identifier.fromNamespaceAndPath("test", file.getFileName().toString()), stream);
            }
            if (motion.failures() != 0) failures.add(file.getFileName() + " (" + motion.failures() + ")");
            total += motion.clipCount();
        }
        assertTrue(failures.toString(), failures.isEmpty());
        assertEquals(1718, total);
    }

    @Test
    public void missingScaleDefaultsToOneButAuthoredZeroStillHides() {
        var expressions = new BedrockExpressions();
        var scale = expressions.scalar(new JsonPrimitive("v.player_scale??1"));
        var zero = expressions.scalar(new JsonPrimitive("v.player_scale=0;"));
        var arithmetic = expressions.scalar(new JsonPrimitive("v.missing+5"));
        var temporary = expressions.scalar(new JsonPrimitive("t.scale??0.75"));
        var frame = new Frame(null, Map.of(), new State(1), 0, 0, 0, 0);
        assertEquals(expressions.firstError(), 0, expressions.failures());
        assertEquals(1, scale.get(frame), 0);
        zero.get(frame);
        assertEquals(0, scale.get(frame), 0);
        assertEquals(5, arithmetic.get(frame), 0);
        assertEquals(0.75f, temporary.get(frame), 0);
    }

    @Test
    public void variablesAndSpringsBelongToOneActor() {
        BedrockExpressions expressions = new BedrockExpressions();
        var increment = expressions.scalar(new JsonPrimitive("v.step = v.step + 1; return v.step;"));
        var angle = expressions.scalar(new JsonPrimitive("math.sin(q.head_yaw) + query.life_time"));
        var spring = expressions.scalar(new JsonPrimitive("tlm.second_order('skirt', q.head_yaw, 2, 0.7, 0)"));
        assertEquals(expressions.firstError(), 0, expressions.failures());
        State a = new State(1);
        State b = new State(2);
        var first = new Frame(null, Map.of(), a, 40, 90, 0, 0);
        var second = new Frame(null, Map.of(), b, 40, 0, 0, 0);
        assertEquals(3, angle.get(first), 1e-5f);
        assertEquals(1, increment.get(first), 0);
        assertEquals(2, increment.get(first), 0);
        assertEquals(1, increment.get(second), 0);
        assertEquals(90, spring.get(first), 1e-5f);
        assertEquals(0, spring.get(second), 1e-5f);
        var later = new Frame(null, Map.of(), a, 41, 0, 0, 0);
        spring.get(later);
        later = new Frame(null, Map.of(), a, 42, 0, 0, 0);
        float lagged = spring.get(later);
        assertEquals(lagged, spring.get(later), 0);
        assertTrue(lagged > 0 && lagged < 90);
        assertEquals(0, spring.get(second), 0);
    }

    @Test
    public void interpolatesInSecondsConvertsUnitsAndWrapsWithoutRepeatingCues() {
        var expression = new BedrockExpressions();
        var clip = new BedrockClip(JsonParser.parseString("""
                {"loop":true, "animation_length":1,
                 "timeline":{"0.25":"v.events = v.events + 1;"},
                 "bones":{"head":{"rotation":{"0":[0,0,0],"1":[90,0,0]},
                                   "position":[8,4,0],"scale":[2,1,1]}}}
                """).getAsJsonObject(), expression);
        var count = expression.scalar(new JsonPrimitive("v.events"));
        var actor = new State(1);
        for (int i = 0; i < 3; i++) {
            var part = new BedrockPart();
            var frame = new Frame(null, Map.of("head", new ModelRendererWrapper(part)), actor, 10, 0, 0, 0);
            clip.apply(frame, i == 2 ? 1.5f : 0.5f, i == 0 ? -1 : 0.5f);
            assertEquals(Math.PI / 4, part.xRot, 1e-5);
            assertEquals(0.5f, part.offsetX, 0);
            assertEquals(-0.25f, part.offsetY, 0);
            assertEquals(2, part.xScale, 0);
            assertEquals(i == 2 ? 2 : 1, count.get(frame), 0);
        }
        assertEquals(0, expression.failures());
    }
}
