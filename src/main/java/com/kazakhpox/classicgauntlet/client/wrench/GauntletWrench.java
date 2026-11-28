package com.kazakhpox.classicgauntlet.client.wrench;

import com.kazakhpox.classicgauntlet.ClassicGauntlet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws Create Thaumaturgy's wrench focus held in front of the fist of a Caster's Gauntlet, with gauntlet-specific animations: {@code summon} when the gauntlet is
 * raised, a looping {@code hover}, and {@code snap} whenever the wrench is used.
 */
public final class GauntletWrench {
    /**
     * Anchor in front of the fist, in gauntlet model pixels. The arm enters the gauntlet at the top
     * (y = 6) and the knuckles face down (y = 0), so "in front of the hand" is below y = 0.
     */
    private static final float ANCHOR_X = 8f, ANCHOR_Y = -0.5f, ANCHOR_Z = 8f;
    /** Rotation of the scene's "up" axis: 180 degrees around X points it forward, out of the fist. */
    private static final float PITCH = 180f;
    /** Turn around the wrench's own long axis so its face looks at the player. */
    private static final float YAW = 225f; // 180 = facing the player, +45 = turned counter-clockwise as the player sees it
    /** Scene height of the wand focus top: the wrench grows from here. */
    private static final float SCENE_BASE_Y = 23f;
    private static final float SCALE = 0.55f;
    /** Ticks a gauntlet may go unrendered before raising it again replays the summon. */
    private static final long RESUMMON_GAP = 4;

    private static boolean enabled;
    private static LivingEntity drawing;
    private static final Map<Integer, Long> lastSeen = new HashMap<>();
    private static final Map<Integer, Long> summonedAt = new HashMap<>();
    private static final Map<Integer, Long> snappedAt = new HashMap<>();

    private GauntletWrench() {}

    public static void init(IEventBus modBus) {
        if (!ModList.get().isLoaded("create_thaumaturgy")) {
            return;
        }
        enabled = true;
        modBus.addListener((RegisterClientReloadListenersEvent e) ->
                e.registerReloadListener((ResourceManagerReloadListener) GauntletWrenchScene::reload));
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            try {
                WrenchCompat.hookSnap(GauntletWrench::snapped);
            } catch (LinkageError err) {
                ClassicGauntlet.LOGGER.warn("Create Thaumaturgy snap hook unavailable", err);
            }
        }));
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Pre<?, ?> e) -> drawing = e.getEntity());
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Post<?, ?> e) -> drawing = null);
    }

    private static void snapped(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            snappedAt.put(entityId, mc.level.getGameTime());
        }
    }

    /** Called from the gauntlet's item renderer, with the pose in model space (1 unit = 16 px). */
    public static void render(ItemStack stack, ItemDisplayContext ctx, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (!enabled || !inHand(ctx)) {
            return;
        }
        GauntletWrenchScene scene = GauntletWrenchScene.get();
        Minecraft mc = Minecraft.getInstance();
        if (scene == null || mc.level == null) {
            return;
        }
        try {
            if (!WrenchCompat.hasWrench(stack)) {
                return;
            }
        } catch (RuntimeException | LinkageError e) {
            return;
        }

        int id = ctx.firstPerson() && mc.player != null ? mc.player.getId() : drawing != null ? drawing.getId() : -1;
        long tick = mc.level.getGameTime();
        float now = tick + mc.getTimer().getGameTimeDeltaPartialTick(false);
        Long seen = lastSeen.put(id, tick);
        if (seen == null || tick - seen > RESUMMON_GAP) {
            summonedAt.put(id, tick);
        }

        List<GauntletWrenchScene.Playing> playing = GauntletWrenchScene.list();
        boolean summoning = false;
        GauntletWrenchScene.Animation hover = scene.animation("hover");
        if (hover != null) {
            playing.add(new GauntletWrenchScene.Playing(hover, (now / 20f) % hover.length()));
        }
        GauntletWrenchScene.Animation summon = scene.animation("summon");
        Long s = summonedAt.get(id);
        if (summon != null && s != null && (now - s) / 20f < summon.length()) {
            playing.add(new GauntletWrenchScene.Playing(summon, (now - s) / 20f));
            summoning = true;
        }
        GauntletWrenchScene.Animation snap = scene.animation("snap");
        Long sn = snappedAt.get(id);
        if (snap != null && sn != null && (now - sn) / 20f < snap.length()) {
            playing.add(new GauntletWrenchScene.Playing(snap, (now - sn) / 20f));
        }

        Matrix4f[] bones = scene.pose(playing);
        pose.pushPose();
        pose.translate(ANCHOR_X / 16f, ANCHOR_Y / 16f, ANCHOR_Z / 16f);
        pose.mulPose(Axis.XP.rotationDegrees(PITCH)); // scene "up" points forward, out of the fist
        pose.mulPose(Axis.YP.rotationDegrees(YAW)); // face the player, not away from them
        pose.scale(SCALE / 16f, SCALE / 16f, SCALE / 16f);
        pose.translate(0f, -SCENE_BASE_Y, 0f);
        for (int b = 0; b < scene.bones.length; b++) {
            GauntletWrenchScene.Bone bone = scene.bones[b];
            if (bone.quads().length == 0 || (!summoning && scene.under(b, "mirror"))) {
                continue;
            }
            pose.pushPose();
            if (scene.under(b, "mirror")) {
                // The model puts the portal at -Z, between the player and the wrench;
                // swing it round the wrench axis to the far side so it no longer hides the animation.
                pose.mulPose(Axis.YP.rotationDegrees(180f));
            }
            pose.mulPose(bones[b]);
            PoseStack.Pose last = pose.last();
            for (GauntletWrenchScene.Quad q : bone.quads()) {
                GauntletWrenchScene.Texture tex = scene.textures[q.texture()];
                VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(tex.id()));
                int l = tex.bright() ? LightTexture.FULL_BRIGHT : light;
                Vector3f n = q.normal();
                for (int v = 0; v < 4; v++) {
                    vc.addVertex(last, q.xyz()[v * 3], q.xyz()[v * 3 + 1], q.xyz()[v * 3 + 2])
                            .setColor(-1)
                            .setUv(q.uv()[v * 2], q.uv()[v * 2 + 1])
                            .setOverlay(overlay)
                            .setLight(l)
                            .setNormal(last, n.x, n.y, n.z);
                }
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static boolean inHand(ItemDisplayContext ctx) {
        return ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
    }
}
