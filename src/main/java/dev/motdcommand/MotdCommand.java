package dev.motdcommand;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permission;

public final class MotdCommand implements ModInitializer {
    @Override
    public void onInitialize() {
        MotdConfig config = MotdConfig.load(FabricLoader.getInstance().getConfigDir().resolve("simple_motd_command.json"));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("motd")
                .requires(source -> source.permissions().hasPermission(new Permission.HasCommandLevel(config.permissionLevel())))
                .then(Commands.argument("string", StringArgumentType.greedyString())
                    .executes(context -> {
                        if (environment == Commands.CommandSelection.INTEGRATED) {
                            return failBecauseSingleplayer(context.getSource());
                        }

                        String motd = formatMotd(StringArgumentType.getString(context, "string"));
                        context.getSource().getServer().setMotd(motd);
                        context.getSource().sendSuccess(() -> Component.literal(config.successPrefix() + motd), true);
                        return Command.SINGLE_SUCCESS;
                    })
                )
            ));
    }

    static int failBecauseSingleplayer(CommandSourceStack source) {
        source.sendFailure(Component.literal("This command can only be run on a dedicated server."));
        return Command.SINGLE_SUCCESS;
    }

    // it refuses to do a normal \n if I don't do this??
    // also the regular text formatting system isn't a thing in motds so we have to use the formatting symbol
    static String formatMotd(String input) {
        return input.replace("\\n", "\n").replace('&', '\u00a7');
    }
}
