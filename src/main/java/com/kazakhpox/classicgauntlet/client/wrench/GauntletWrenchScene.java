package com.kazakhpox.classicgauntlet.client.wrench;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The wrench focus model from Create Thaumaturgy ({@code create_thaumaturgy:wand_scene/wrench_focus.json})
 * animated with the gauntlet's own Blockbench-style animations
 * ({@code classic_gauntlet:wand_scene/gauntlet_wrench.json}). Bone maths match Create Thaumaturgy's
 * wand scene: translate(origin - parentOrigin + position) . rotateZYX(rest + rotation) . scale.
 */
final class GauntletWrenchScene {
    static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath("create_thaumaturgy", "wand_scene/wrench_focus.json");
    static final ResourceLocation ANIMATIONS =
            ResourceLocation.fromNamespaceAndPath("classic_gauntlet", "wand_scene/gauntlet_wrench.json");

    record Texture(ResourceLocation id, boolean bright) {}

    record Quad(float[] xyz, float[] uv, Vector3f normal, int texture) {}

    record Bone(String name, int parent, Vector3f origin, Vector3f rest, Quad[] quads) {}

    record Key(float time, boolean smooth, Vector3f value) {}

    record Channels(Key[] rotation, Key[] position, Key[] scale) {}

    record Animation(float length, boolean loop, Map<Integer, Channels> bones) {}

    record Playing(Animation animation, float time) {}

    final Texture[] textures;
    final Bone[] bones;
    final Map<String, Animation> animations = new HashMap<>();

    private static @Nullable GauntletWrenchScene loaded;

    static @Nullable GauntletWrenchScene get() {
        return loaded;
    }

    static void reload(ResourceManager resources) {
        try {
            JsonObject model = read(resources, MODEL);
            JsonObject anims = read(resources, ANIMATIONS);
            loaded = model == null || anims == null ? null : new GauntletWrenchScene(model, anims);
        } catch (RuntimeException e) {
            loaded = null;
            com.kazakhpox.classicgauntlet.ClassicGauntlet.LOGGER.error("Failed to load gauntlet wrench scene", e);
        }
    }

    private static @Nullable JsonObject read(ResourceManager resources, ResourceLocation id) {
        var res = resources.getResource(id);
        if (res.isEmpty()) {
            return null;
        }
        try (Reader reader = res.get().openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            throw new RuntimeException("Cannot read " + id, e);
        }
    }

    private GauntletWrenchScene(JsonObject model, JsonObject anims) {
        JsonArray tex = model.getAsJsonArray("textures");
        textures = new Texture[tex.size()];
        for (int i = 0; i < tex.size(); i++) {
            JsonObject t = tex.get(i).getAsJsonObject();
            textures[i] = new Texture(ResourceLocation.parse(t.get("id").getAsString()), t.get("bright").getAsBoolean());
        }
        JsonArray bs = model.getAsJsonArray("bones");
        bones = new Bone[bs.size()];
        for (int i = 0; i < bs.size(); i++) {
            JsonObject b = bs.get(i).getAsJsonObject();
            JsonArray qs = b.getAsJsonArray("quads");
            Quad[] quads = new Quad[qs.size()];
            for (int q = 0; q < qs.size(); q++) {
                JsonObject o = qs.get(q).getAsJsonObject();
                float[] xyz = new float[12];
                float[] uv = new float[8];
                JsonArray vs = o.getAsJsonArray("vertices");
                JsonArray us = o.getAsJsonArray("uvs");
                for (int v = 0; v < 4; v++) {
                    Vector3f p = vec(vs.get(v));
                    xyz[v * 3] = p.x;
                    xyz[v * 3 + 1] = p.y;
                    xyz[v * 3 + 2] = p.z;
                    JsonArray u = us.get(v).getAsJsonArray();
                    uv[v * 2] = u.get(0).getAsFloat();
                    uv[v * 2 + 1] = u.get(1).getAsFloat();
                }
                quads[q] = new Quad(xyz, uv, vec(o.get("normal")), o.get("texture").getAsInt());
            }
            bones[i] = new Bone(b.get("name").getAsString(), b.get("parent").getAsInt(),
                    vec(b.get("origin")), vec(b.get("rotation")), quads);
        }
        for (Map.Entry<String, JsonElement> e : anims.getAsJsonObject("animations").entrySet()) {
            JsonObject a = e.getValue().getAsJsonObject();
            Map<Integer, Channels> channels = new HashMap<>();
            for (Map.Entry<String, JsonElement> c : a.getAsJsonObject("bones").entrySet()) {
                int bone = bone(c.getKey());
                if (bone < 0) {
                    continue;
                }
                JsonObject ch = c.getValue().getAsJsonObject();
                channels.put(bone, new Channels(keys(ch, "rotation"), keys(ch, "position"), keys(ch, "scale")));
            }
            animations.put(e.getKey(), new Animation(
                    a.get("length").getAsFloat(), a.has("loop") && a.get("loop").getAsBoolean(), channels));
        }
    }

    private static Vector3f vec(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    private static Key[] keys(JsonObject ch, String name) {
        if (!ch.has(name)) {
            return new Key[0];
        }
        JsonArray arr = ch.getAsJsonArray(name);
        Key[] out = new Key[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            JsonArray k = arr.get(i).getAsJsonArray();
            out[i] = new Key(k.get(0).getAsFloat(), "catmullrom".equals(k.get(1).getAsString()), vec(k.get(2)));
        }
        return out;
    }

    int bone(String name) {
        for (int i = 0; i < bones.length; i++) {
            if (bones[i].name.equals(name)) {
                return i;
            }
        }
        return -1;
    }

    boolean under(int bone, String ancestor) {
        for (int b = bone; b >= 0; b = bones[b].parent) {
            if (bones[b].name.equals(ancestor)) {
                return true;
            }
        }
        return false;
    }

    @Nullable Animation animation(String name) {
        return animations.get(name);
    }

    /** Bone matrices for the given simultaneously playing animations. */
    Matrix4f[] pose(List<Playing> playing) {
        Matrix4f[] out = new Matrix4f[bones.length];
        for (int i = 0; i < bones.length; i++) {
            Bone b = bones[i];
            Vector3f pos = new Vector3f();
            Vector3f rot = new Vector3f(b.rest);
            Vector3f scale = new Vector3f(1f);
            for (Playing p : playing) {
                Channels c = p.animation.bones.get(i);
                if (c == null) {
                    continue;
                }
                pos.add(sample(c.position, p.time, 0f));
                rot.add(sample(c.rotation, p.time, 0f));
                scale.mul(sample(c.scale, p.time, 1f));
            }
            Matrix4f m = new Matrix4f();
            Vector3f offset = new Vector3f(b.origin);
            if (b.parent >= 0) {
                offset.sub(bones[b.parent].origin);
                m.set(out[b.parent]);
            }
            m.translate(offset.add(pos));
            m.rotateZYX(rot.z * DEG, rot.y * DEG, rot.x * DEG);
            m.scale(nonZero(scale.x), nonZero(scale.y), nonZero(scale.z));
            out[i] = m;
        }
        return out;
    }

    private static final float DEG = (float) (Math.PI / 180.0);

    private static float nonZero(float f) {
        return Math.abs(f) < 1.0e-4f ? 1.0e-4f : f;
    }

    static Vector3f sample(Key[] keys, float t, float fallback) {
        if (keys.length == 0) {
            return new Vector3f(fallback);
        }
        if (t <= keys[0].time) {
            return new Vector3f(keys[0].value);
        }
        int last = keys.length - 1;
        if (t >= keys[last].time) {
            return new Vector3f(keys[last].value);
        }
        int i = 0;
        while (keys[i + 1].time < t) {
            i++;
        }
        Key k0 = keys[i];
        Key k1 = keys[i + 1];
        float f = (t - k0.time) / Math.max(1.0e-6f, k1.time - k0.time);
        if (!k0.smooth && !k1.smooth) {
            return new Vector3f(k0.value).lerp(k1.value, f);
        }
        Vector3f p0 = keys[Math.max(0, i - 1)].value;
        Vector3f p3 = keys[Math.min(last, i + 2)].value;
        return new Vector3f(
                catmull(p0.x, k0.value.x, k1.value.x, p3.x, f),
                catmull(p0.y, k0.value.y, k1.value.y, p3.y, f),
                catmull(p0.z, k0.value.z, k1.value.z, p3.z, f));
    }

    private static float catmull(float p0, float p1, float p2, float p3, float t) {
        float t2 = t * t;
        float t3 = t2 * t;
        return 0.5f * (2 * p1 + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
    }

    static List<Playing> list() {
        return new ArrayList<>(3);
    }
}
