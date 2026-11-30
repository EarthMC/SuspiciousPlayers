package com.karlofduty.SuspiciousPlayers.commands;

import com.karlofduty.SuspiciousPlayers.TPHandler;
import com.karlofduty.SuspiciousPlayers.util.Brig;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.function.BiFunction;

public class TPCommand {
    private TPCommand() {}

    public static LiteralCommandNode<CommandSourceStack> create(final String command, final BiFunction<Player, Boolean, Player> nextFunction, final boolean suspOnly) {
        return Commands.literal("tpnext")
            .requires(source -> Brig.isExecutorPlayer(source) && source.getSender().hasPermission("susp.tp"))
            .executes(ctx -> tpNext(ctx, nextFunction, suspOnly, false))
            .then(Commands.literal("--active")
                .executes(ctx -> tpNext(ctx, nextFunction, suspOnly, true)))
            .build();
    }

    private static int tpNext(final CommandContext<CommandSourceStack> ctx, final BiFunction<Player, Boolean, Player> nextFunction, final boolean suspOnly, final boolean activeOnly) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            return 0;
        }

        final Player tpTarget = nextFunction.apply(player, activeOnly);
        if (tpTarget == null) {
            player.sendMessage(Component.text("No one online to teleport to.", NamedTextColor.RED));
            return 0;
        }

        player.teleportAsync(tpTarget.getLocation());
        player.sendMessage(TPHandler.getTPStatus(tpTarget, suspOnly, activeOnly));
        return Command.SINGLE_SUCCESS;
    }
}
