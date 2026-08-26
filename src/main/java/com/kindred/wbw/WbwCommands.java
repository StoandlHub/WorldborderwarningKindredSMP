package com.kindred.wbw;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;

public final class WbwCommands {

    private WbwCommands() {}

    // chat messages
    public static void register(WbwMod mod) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("wbw")
                    // no gate on the root: /wbw toggle is for everyone, the rest is moderator only
                    .then(Commands.literal("menu")
                            .requires(WbwCommands::isModerator)
                            .executes(ctx -> {
                                sendMenu(ctx.getSource(), mod.getConfig());
                                return 1;
                            }))
                    .then(Commands.literal("small")
                            .requires(WbwCommands::isModerator)
                            .executes(ctx -> setSize(ctx.getSource(), mod, 2500,
                                    "boundary expanded to 5000x5000.", ChatFormatting.YELLOW)))
                    .then(Commands.literal("large")
                            .requires(WbwCommands::isModerator)
                            .executes(ctx -> setSize(ctx.getSource(), mod, 5000,
                                    "boundary expanded to 10.000x10.000.", ChatFormatting.YELLOW)))
                    .then(Commands.literal("reset")
                            .requires(WbwCommands::isModerator)
                            .executes(ctx -> setSize(ctx.getSource(), mod, WbwConfig.DEFAULT_HALF_SIZE,
                                    "boundary has been reset to default (100x100)", ChatFormatting.GREEN)))
                    .then(Commands.literal("set")
                            .requires(WbwCommands::isModerator)
                            .then(Commands.argument("size", IntegerArgumentType.integer(1))
                                    .executes(ctx -> setSize(ctx.getSource(), mod,
                                            IntegerArgumentType.getInteger(ctx, "size"),
                                            "boundary set to a custom size.", ChatFormatting.YELLOW))))
                    .then(Commands.literal("toggle")
                            .executes(ctx -> toggleWarnings(ctx.getSource(), mod)))
            );
        });
    }

    private static boolean isModerator(CommandSourceStack source) {
        return source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR); // OP only? i think this works
    }

    // size commands apply to whichever dimension the sender is standing in
    private static int setSize(CommandSourceStack source, WbwMod mod, int halfSize,
                               String message, ChatFormatting color) {
        ResourceKey<Level> dimension = source.getLevel().dimension();
        mod.getConfig().getOrCreate(dimension).setSquare(halfSize);
        mod.saveConfig();
        broadcast(source, displayName(dimension) + " " + message, color);
        return 1;
    }

    private static int toggleWarnings(CommandSourceStack source, WbwMod mod) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only players can toggle boundary warnings."));
            return 0;
        }
        boolean enabled = mod.getPrefs().toggle(player.getUUID());
        mod.savePrefs();
        // drop the remembered crossing so re-enabling later does not fire a stale message
        if (!enabled) {
            PlayerBoundaryState.clear(player.getUUID());
        }
        Component reply = enabled
                ? Component.literal("Boundary warnings enabled.").withStyle(ChatFormatting.GREEN)
                : Component.literal("Boundary warnings disabled.").withStyle(ChatFormatting.GRAY);
        source.sendSuccess(() -> reply, false);
        return 1;
    }

// ingameconfig menu
    private static void sendMenu(CommandSourceStack source, WbwConfig config) {
        ResourceKey<Level> dimension = source.getLevel().dimension();
        WbwConfig.Bounds bounds = config.boundsFor(dimension);
        String current = bounds == null
                ? "no boundary configured"
                : "[" + bounds.minX + ", " + bounds.minZ + "] to [" + bounds.maxX + ", " + bounds.maxZ + "]";

        MutableComponent message = Component.literal("=== Boundary Config ===\n").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(displayName(dimension) + ": " + current + "\n").withStyle(ChatFormatting.GRAY))
                .append(button("[Expand to 5000x5000] ", "/wbw small", ChatFormatting.AQUA))
                .append(button("[Expand to 10000x10000] ", "/wbw large", ChatFormatting.AQUA))
                .append(suggestButton("[Custom Size] ", "/wbw set 250", ChatFormatting.LIGHT_PURPLE))
                .append(button("[Reset to Default]", "/wbw reset", ChatFormatting.RED));
        source.sendSuccess(() -> message, false);
    }

    private static String displayName(ResourceKey<Level> dimension) {
        if (dimension.equals(Level.OVERWORLD)) return "Overworld";
        if (dimension.equals(Level.NETHER)) return "Nether";
        if (dimension.equals(Level.END)) return "End";
        return dimension.identifier().toString();
    }

    private static MutableComponent button(String label, String command, ChatFormatting color) {
        return Component.literal(label).withStyle(color)
                .withStyle(style -> style
                        .withClickEvent(new ClickEvent.RunCommand(command))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
    }

    private static MutableComponent suggestButton(String label, String command, ChatFormatting color) {
        return Component.literal(label).withStyle(color)
                .withStyle(style -> style
                        .withClickEvent(new ClickEvent.SuggestCommand(command))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
    }

    private static void broadcast(CommandSourceStack source, String message, ChatFormatting color) {
        Component text = Component.literal(message).withStyle(color, ChatFormatting.BOLD);
        source.getServer().getPlayerList().broadcastSystemMessage(text, false);
    }
}
