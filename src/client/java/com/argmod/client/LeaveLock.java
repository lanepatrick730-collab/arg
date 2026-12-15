package com.argmod.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The "Save and Quit" lock. Client-side; toggle with /leavelock on|off and /leavelock message <text>. */
public final class LeaveLock {
    private static boolean locked = true;
    private static int attempts = 0;
    private static String custom = null;

    private static final String[] MESSAGES = {
            "The button doesn't respond.",
            "<???> where are you going",
            "<???> you can't leave",
            "<???> i can see you from here",
            "<???> you shouldn't have come back",
            "<???> turn around",
            "<???> there is nowhere else to go"
    };

    public static boolean isLocked() { return locked; }

    public static void onLeaveAttempt() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        attempts++;
        String msg = custom != null ? custom : MESSAGES[Math.min(attempts - 1, MESSAGES.length - 1)];
        mc.setScreen(null); // close the pause menu so the chat line is visible
        mc.player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.DARK_RED), false);
        mc.player.playSound(SoundEvents.WARDEN_HEARTBEAT, 1.0f, 0.7f);
    }

    public static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("leavelock")
                .then(ClientCommandManager.literal("on").executes(c -> {
                    locked = true; attempts = 0;
                    c.getSource().sendFeedback(Component.literal("Leave button locked."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("off").executes(c -> {
                    locked = false;
                    c.getSource().sendFeedback(Component.literal("Leave button unlocked."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("message")
                    .then(ClientCommandManager.argument("text", StringArgumentType.greedyString())
                        .executes(c -> {
                            custom = StringArgumentType.getString(c, "text");
                            c.getSource().sendFeedback(Component.literal("Message set."));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("resetmessage").executes(c -> {
                    custom = null;
                    c.getSource().sendFeedback(Component.literal("Using the default escalating messages."));
                    return 1;
                }))));
    }
}
