package io.themegax.slowmo.client;

import io.themegax.slowmo.SlowmoMain;
import io.themegax.slowmo.client.mixin.SoundEngineAccessor;
import io.themegax.slowmo.client.mixin.SoundManagerAccessor;
import io.themegax.slowmo.config.SlowmoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import static io.themegax.slowmo.SlowmoMain.DEFAULT_TICKRATE;

/** Sound pitch and screen saturation that follow the world tickrate, fading over the configured time. */
public final class SlowmoEffects {
    private static final float MIN_SATURATION = 0.5f;
    private static final float MAX_SATURATION = 1f;
    private static final float MIN_PITCH = 0.2f;
    private static final float MAX_PITCH = 5f;

    private static final int SATURATION_STEPS = 20; // post_effect/saturation_1..20.json, 0.025 apart
    private static final Identifier[] SATURATION_EFFECTS = new Identifier[SATURATION_STEPS + 1];

    static {
        for (int i = 1; i <= SATURATION_STEPS; i++) {
            SATURATION_EFFECTS[i] = SlowmoMain.id("saturation_" + i);
        }
    }

    /** Current pitch multiplier from the world tickrate (1 = normal). */
    public static float soundPitch = 1f;
    private static float startPitch = 1f;
    private static float goalPitch = 1f;
    private static long pitchFadeStart;
    private static float appliedPitch = 1f;

    /** Current screen saturation (1 = normal). */
    public static float saturation = 1f;
    private static float startSaturation = 1f;
    private static float goalSaturation = 1f;
    private static long saturationFadeStart;

    private SlowmoEffects() {
    }

    public static void onFrame(Minecraft client) {
        SlowmoConfig config = SlowmoConfig.get();
        float worldTickrate = client.level != null ? client.level.tickRateManager().tickrate() : DEFAULT_TICKRATE;
        float ratio = worldTickrate / DEFAULT_TICKRATE;
        long now = Util.getMillis();
        float fadeTime = Math.max(1, config.fadeTimeMillis);

        float newGoalSaturation = client.level != null ? Mth.clamp(ratio, MIN_SATURATION, MAX_SATURATION) : 1f;
        if (newGoalSaturation != goalSaturation) {
            startSaturation = saturation;
            goalSaturation = newGoalSaturation;
            saturationFadeStart = now;
        }
        saturation = Mth.lerp(Math.min(1f, (now - saturationFadeStart) / fadeTime), startSaturation, goalSaturation);

        float newGoalPitch = config.doClampPitch ? Mth.clamp(ratio, MIN_PITCH, MAX_PITCH) : ratio;
        if (newGoalPitch != goalPitch) {
            startPitch = soundPitch;
            goalPitch = newGoalPitch;
            pitchFadeStart = now;
        }
        soundPitch = Mth.lerp(Math.min(1f, (now - pitchFadeStart) / fadeTime), startPitch, goalPitch);

        float effectivePitch = config.changeSound ? soundPitch : 1f;
        if (effectivePitch != appliedPitch) {
            appliedPitch = effectivePitch;
            updatePlayingSounds(client);
        }
    }

    /** Applied on top of vanilla's pitch for every sound except UI sounds. */
    public static float adjustPitch(SoundInstance sound, float vanillaPitch) {
        SlowmoConfig config = SlowmoConfig.get();
        if (!config.changeSound || soundPitch == 1f) {
            return vanillaPitch;
        }
        if (sound.getSource() == SoundSource.UI || sound.getIdentifier().getPath().startsWith("ui.")) {
            return vanillaPitch;
        }
        float modifier = (soundPitch - 1f) * config.getPitchPercentage() + 1f;
        return Mth.clamp(vanillaPitch * modifier, 0.05f, 10f);
    }

    // Static sounds only get their pitch when they start, so push the new pitch to everything playing
    private static void updatePlayingSounds(Minecraft client) {
        SoundEngineAccessor engine = (SoundEngineAccessor) ((SoundManagerAccessor) client.getSoundManager()).slowmo$getSoundEngine();
        if (!engine.slowmo$isLoaded()) {
            return;
        }
        engine.slowmo$getInstanceToChannel().forEach((sound, handle) -> {
            float pitch = engine.slowmo$calculatePitch(sound);
            handle.execute(channel -> channel.setPitch(pitch));
        });
    }

    /** The desaturation post effect to draw this frame, or null for none. */
    public static @Nullable Identifier saturationEffect() {
        if (!SlowmoConfig.get().colorSaturation) {
            return null;
        }
        int step = Math.round((1f - saturation) / 0.025f);
        if (step <= 0) {
            return null;
        }
        return SATURATION_EFFECTS[Math.min(step, SATURATION_STEPS)];
    }
}
