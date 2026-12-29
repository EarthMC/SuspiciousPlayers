package com.karlofduty.SuspiciousPlayers;

import com.karlofduty.SuspiciousPlayers.models.ActiveEntry;
import com.karlofduty.SuspiciousPlayers.models.PlayerEntry;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public class TPHandler {
    private final Map<UUID, Integer> indicies = new ConcurrentHashMap<>();
    private final SuspiciousPlayers plugin;

    public TPHandler(SuspiciousPlayers plugin) {
        this.plugin = plugin;
    }

    /**
     * Gets the current player list index of the player which the command caller has last teleported
     * to, or set it to the default if it does not exist
     *
     * @param player Player to be teleported
     * @return Index of the player that they last teleported to
     */
    private int getIndexOrInitialize(Player player) {
        return indicies.computeIfAbsent(player.getUniqueId(), k -> 0);
    }

    public void resetIndex(final UUID playerUUID) {
        indicies.remove(playerUUID);
    }

    /**
     * Gets the next player to teleport to, susp only.
     *
     * @param player Player who is to be teleported
     * @param activeOnly If ignoring AFK players
     * @return Player to teleport to
     */
    public @Nullable Player next(Player player, boolean activeOnly) {
        return cycle(player, activeOnly, true);
    }

    /**
     * Gets the previous player to teleport to, susp only.
     *
     * @param player Player who is to be teleported
     * @param activeOnly If ignoring AFK players
     * @return Player to teleport to
     */
    public @Nullable Player prev(Player player, boolean activeOnly) {
        return cycle(player, activeOnly, false);
    }

    private @Nullable Player cycle(Player player, boolean activeOnly, boolean forward) {
        List<Player> all = new ArrayList<>(Bukkit.getOnlinePlayers());
        int size = all.size();
        if (size <= 1) {
            return null;
        }

        Integer currentPos = indicies.get(player.getUniqueId());
        if (currentPos == null || currentPos >= size) {
            currentPos = forward ? -1 : size;
        }

        int step = forward ? 1 : -1;
        for (int i = 1; i <= size; i++) {
            int pos = Math.floorMod(currentPos + i * step, size);
            Player target = all.get(pos);

            if (target.equals(player)) continue;
            if (activeOnly && plugin.isAFK(target)) continue;

            indicies.put(player.getUniqueId(), pos);
            return target;
        }
        return null;
    }

    /**
     * Gets the next player to teleport to, susp only.
     *
     * @param player Player who is to be teleported
     * @param activeOnly If ignoring AFK players
     * @return Player who will be teleported to
     */
    public Player nextSusp(Player player, boolean activeOnly) {
        int currentPos = getIndexOrInitialize(player) + 1;

        try (Connection c = plugin.getConnection()) {
            final Map<String, LinkedList<ActiveEntry>> entries = ActiveEntry.selectOnline(c);

            // Check if there are no suspicious players online
            if (entries.isEmpty()) {
                return null;
            }

            // Check if the only suspicious player online is the command caller themselves
            if (entries.size() == 1 && entries.containsKey(player.getUniqueId().toString())) {
                return null;
            }

            if (currentPos >= entries.size()) {
                currentPos = 0;
            }

            indicies.put(player.getUniqueId(), currentPos);

            Player tpTarget = Bukkit.getPlayer(UUID.fromString((String) entries.keySet().toArray()[currentPos]));

            // If the target is themselves, skip it
            return tpTarget == player || (activeOnly && plugin.isAFK(player)) ? nextSusp(player, activeOnly) : tpTarget;
        } catch (SQLException e) {
            plugin.logger().warn("SQLException while loading entries for nextSusp:", e);
            return null;
        }
    }

    /**
     * Gets the previous player to teleport to, susp only.
     *
     * @param player Player who is to be teleported
     * @param activeOnly If ignoring AFK players
     * @return Player who will be teleported to
     */
    public Player prevSusp(Player player, boolean activeOnly) {
        int currentPos = getIndexOrInitialize(player) - 1;

        try (Connection c = plugin.getConnection()) {
            final Map<String, LinkedList<ActiveEntry>> entries = ActiveEntry.selectOnline(c);

            // Check if there are no suspicious players online
            if (entries.isEmpty()) {
                return null;
            }

            // Check if the only suspicious player online is the command caller themselves
            if (entries.size() == 1 && entries.containsKey(player.getUniqueId().toString())) {
                return null;
            }

            if (currentPos < 0) {
                currentPos = entries.size() - 1;
            }

            indicies.put(player.getUniqueId(), currentPos);

            Player tpTarget = Bukkit.getPlayer(UUID.fromString((String) entries.keySet().toArray()[currentPos]));

            // If the target is themselves, skip it
            return tpTarget == player || (activeOnly && plugin.isAFK(player)) ? prevSusp(player, activeOnly) : tpTarget;
        } catch (SQLException e) {
            plugin.logger().warn("SQLException while loading entries for prevSusp:", e);
            return null;
        }
    }

    /**
     * Creates the left arrow button for the status messages
     *
     * @param suspOnly If only teleporting between suspicious players or all players
     * @param activeOnly If ignoring AFK players
     * @return The message button
     */
    private static Component getLeftArrow(boolean suspOnly, boolean activeOnly) {
        return Component.text()
            .append(Component.text("[", NamedTextColor.DARK_GRAY))
            .append(Component.text("<", NamedTextColor.GOLD).clickEvent(ClickEvent.runCommand((suspOnly ? "/suspprev" : "/tpprev") + (activeOnly ? " --active" : ""))).hoverEvent(HoverEvent.showText(Component.text("Previous", NamedTextColor.YELLOW))))
            .append(Component.text("] ", NamedTextColor.DARK_GRAY)).build();
    }

    /**
     * Creates the right arrow button for the status messages
     *
     * @param suspOnly If only teleporting between suspicious players or all players
     * @param activeOnly If ignoring AFK players
     * @return The message button
     */
    private static Component getRightArrow(boolean suspOnly, boolean activeOnly) {
        return Component.text()
            .append(Component.text(" [", NamedTextColor.DARK_GRAY))
            .append(Component.text(">", NamedTextColor.GOLD).clickEvent(ClickEvent.runCommand((suspOnly ? "/suspnext" : "/tpnext") + (activeOnly ? " --active" : ""))).hoverEvent(HoverEvent.showText(Component.text("Next", NamedTextColor.YELLOW))))
            .append(Component.text("]", NamedTextColor.DARK_GRAY)).build();
    }

    /**
     * Creates a status message for the teleport commands
     *
     * @param player   The player currently teleported to
     * @param suspOnly If only teleporting between suspicious players or all players
     * @param activeOnly If ignoring AFK players
     * @return The message
     */
    public static Component getTPStatus(Player player, boolean suspOnly, boolean activeOnly) {
        return getLeftArrow(suspOnly, activeOnly).append(PlayerEntry.getNameComponent(player.getUniqueId(), NamedTextColor.YELLOW)).append(getRightArrow(suspOnly, activeOnly));
    }
}
