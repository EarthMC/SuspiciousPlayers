package com.karlofduty.SuspiciousPlayers.util;

import com.google.common.base.Predicates;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.entity.Player;

import java.util.function.Predicate;

/**
 * Utilities for working with brigadier commands.
 */
public class Brig {
    /**
     * {@return whether the source of the command is a player without causing the command node to be restricted}
     * @param source the source to test for
     */
    public static boolean isPlayer(final CommandSourceStack source) {
        return isPlayer(source, Predicates.alwaysTrue());
    }

    /**
     * {@return whether the source of the command is a player without causing the command node to be restricted}
     * @param source the source to test for
     * @param ifPlayer The additional predicate to run if the source is actually a player
     */
    public static boolean isPlayer(final CommandSourceStack source, final Predicate<Player> ifPlayer) {
        return source.getSender() instanceof Player player && ifPlayer.test(player) || source.getSender().getName().isEmpty();
    }

    /**
     * {@return whether the executor of the command is a player without causing the command node to be restricted}
     * @param source the source to test for
     */
    public static boolean isExecutorPlayer(final CommandSourceStack source) {
        return source.getExecutor() instanceof Player || source.getSender().getName().isEmpty();
    }
}
