package com.karlofduty.SuspiciousPlayers.integration;

import net.earthmc.lynchpin.api.afk.AFKAPI;
import org.bukkit.entity.Player;

public class AFKIntegration {
    private final AFKAPI api = AFKAPI.instance();

    public boolean isAFK(final Player player) {
        return api.isAFK(player.getUniqueId());
    }
}
