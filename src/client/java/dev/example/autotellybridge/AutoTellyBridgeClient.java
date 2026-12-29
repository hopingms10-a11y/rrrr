package dev.example.autotellybridge;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

/**
 * Experimental Telly Bridge automation prototype.
 *
 * Cycle:
 *  1. Face the travel direction, move forward and jump.
 *  2. Flick the camera around to look behind/down.
 *  3. Hold backward (which continues movement in the original world direction)
 *     and attempt a block placement against the crosshair target.
 *  4. Rotate back to the travel direction and repeat.
 *
 * This is not a guaranteed bridge bot. Successful placement depends on the
 * server's physics, reach, block face, inventory, latency and anti-cheat rules.
 */
public final class AutoTellyBridgeClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static boolean enabled;
    private static float travelYaw;
    private static int phase;
    private static int phaseTick;
    private static boolean jumpHeld;

    // Tune these values in a private test world.
    private static final int RUN_TICKS = 3;
    private static final int TURN_BACK_TICKS = 2;
    private static final int PLACE_TICKS = 2;
    private static final int TURN_FORWARD_TICKS = 2;
    private static final float LOOK_DOWN_PITCH = 76.0F;
    private static final float TURN_STEP_DEGREES = 90.0F;
    private static final int PLACE_EVERY_TICKS = 1;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autotellybridge.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                KeyBinding.Category.MOVEMENT
        ));
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void onClientTick(MinecraftClient client) {
        while (toggleKey.wasPressed()) {
            enabled = !enabled;
            phase = 0;
            phaseTick = 0;
            if (enabled && client.player != null) {
                travelYaw = client.player.getYaw();
            } else {
                releaseMovement(client);
            }
        }

        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) {
            return;
        }

        phaseTick++;
        switch (phase) {
            case 0 -> runForwardAndJump(client);
            case 1 -> turnToLookBack(client);
            case 2 -> moveBackwardAndPlace(client);
            case 3 -> turnToFaceForward(client);
            default -> {
                phase = 0;
                phaseTick = 0;
            }
        }
    }

    /** Build momentum in the travel direction and perform a short jump. */
    private void runForwardAndJump(MinecraftClient client) {
        setMovement(client, true, false, true);
        rotateToward(client, travelYaw, 0.0F);
        if (phaseTick >= RUN_TICKS) nextPhase();
    }

    /** Rotate to face backward and angle the view down toward the bridge edge. */
    private void turnToLookBack(MinecraftClient client) {
        setMovement(client, false, true, false);
        float backYaw = travelYaw + 180.0F;
        rotateToward(client, backYaw, LOOK_DOWN_PITCH);
        if (phaseTick >= TURN_BACK_TICKS) nextPhase();
    }

    /**
     * Looking backward while holding the backward key preserves travel in the
     * original world direction. Try placing against the block under the crosshair.
     */
    private void moveBackwardAndPlace(MinecraftClient client) {
        setMovement(client, false, true, false);
        client.player.setPitch(LOOK_DOWN_PITCH);

        if (phaseTick % PLACE_EVERY_TICKS == 0
                && client.crosshairTarget instanceof BlockHitResult hit
                && client.crosshairTarget.getType() == HitResult.Type.BLOCK
                && !client.player.getMainHandStack().isEmpty()) {
            client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
            client.player.swingHand(Hand.MAIN_HAND);
        }

        if (phaseTick >= PLACE_TICKS) nextPhase();
    }

    /** Snap/step the view back toward the original travel direction, then repeat. */
    private void turnToFaceForward(MinecraftClient client) {
        setMovement(client, true, false, false);
        rotateToward(client, travelYaw, 0.0F);
        if (phaseTick >= TURN_FORWARD_TICKS) {
            phase = 0;
            phaseTick = 0;
        }
    }

    private void rotateToward(MinecraftClient client, float targetYaw, float targetPitch) {
        float yaw = approachAngle(client.player.getYaw(), targetYaw, TURN_STEP_DEGREES);
        client.player.setYaw(yaw);
        float pitch = client.player.getPitch();
        float pitchDelta = targetPitch - pitch;
        client.player.setPitch(Math.abs(pitchDelta) <= 18.0F
                ? targetPitch : pitch + Math.copySign(18.0F, pitchDelta));
    }

    private void setMovement(MinecraftClient client, boolean forward, boolean backward, boolean jump) {
        client.options.forwardKey.setPressed(forward);
        client.options.backKey.setPressed(backward);
        client.options.leftKey.setPressed(false);
        client.options.rightKey.setPressed(false);
        client.options.jumpKey.setPressed(jump);
        jumpHeld = jump;
    }

    private void releaseMovement(MinecraftClient client) {
        if (client.options == null) return;
        client.options.forwardKey.setPressed(false);
        client.options.backKey.setPressed(false);
        client.options.leftKey.setPressed(false);
        client.options.rightKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
        jumpHeld = false;
    }

    private void nextPhase() {
        phase = (phase + 1) % 4;
        phaseTick = 0;
    }

    private static float approachAngle(float current, float target, float maxStep) {
        float difference = wrapDegrees(target - current);
        if (Math.abs(difference) <= maxStep) return target;
        return current + Math.copySign(maxStep, difference);
    }

    private static float wrapDegrees(float value) {
        value %= 360.0F;
        if (value >= 180.0F) value -= 360.0F;
        if (value < -180.0F) value += 360.0F;
        return value;
    }
}
