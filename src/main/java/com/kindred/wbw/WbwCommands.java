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
import net.minecraft.server.permissions.Permissions;
import java.util.function.Supplier;

public final class WbwCommands {

    private WbwCommands() {}

    // chat messages
    public static void register(Supplier<WbwConfig> configSupplier, Runnable saveConfig) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("wbw")
                    .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR)) // OP only? i think this works
                    .then(Commands.literal("menu")
                            .executes(ctx -> {
                                sendMenu(ctx.getSource());
                                return 1;
                            }))
                    .then(Commands.literal("small")
                            .executes(ctx -> {
                                WbwConfig cfg = configSupplier.get();
                                cfg.setSquare(2500);
                                saveConfig.run();
                                broadcast(ctx.getSource(), "Boundary expanded to 5000x5000.", ChatFormatting.YELLOW);
                                return 1;
                            }))
                    .then(Commands.literal("large")
                            .executes(ctx -> {
                                WbwConfig cfg = configSupplier.get();
                                cfg.setSquare(5000);
                                saveConfig.run();
                                broadcast(ctx.getSource(), "Boundary expanded to 10.000x10.000.", ChatFormatting.YELLOW);
                                return 1;
                            }))
                    .then(Commands.literal("reset")
                            .executes(ctx -> {
                                WbwConfig cfg = configSupplier.get();
                                cfg.resetToDefault();
                                saveConfig.run();
                                broadcast(ctx.getSource(), "Boundary has been reset to default (100x100)", ChatFormatting.GREEN);
                                return 1;
                            }))
                    .then(Commands.literal("set")
                            .then(Commands.argument("size", IntegerArgumentType.integer(1))
                                    .executes(ctx -> {
                                        int size = IntegerArgumentType.getInteger(ctx, "size");
                                        WbwConfig cfg = configSupplier.get();
                                        cfg.setSquare(size);
                                        saveConfig.run();
                                        broadcast(ctx.getSource(), "Boundary set to a custom size.", ChatFormatting.YELLOW);
                                        return 1;
                                    })))
            );
        });
    }
// ingameconfig menu
    private static void sendMenu(CommandSourceStack source) {
        MutableComponent message = Component.literal("=== Boundary Config ===\n").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(button("[Expand to 5000x5000] ", "/wbw small", ChatFormatting.AQUA))
                .append(button("[Expand to 10000x10000] ", "/wbw large", ChatFormatting.AQUA))
                .append(suggestButton("[Custom Size] ", "/wbw set 250", ChatFormatting.LIGHT_PURPLE))
                .append(button("[Reset to Default]", "/wbw reset", ChatFormatting.RED));
        source.sendSuccess(() -> message, false);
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
