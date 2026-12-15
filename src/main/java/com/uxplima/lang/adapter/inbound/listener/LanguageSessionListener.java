package com.uxplima.lang.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLocaleChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.lang.adapter.outbound.NetworkLanguages;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.SharedLanguage;
import org.jspecify.annotations.Nullable;

public final class LanguageSessionListener implements Listener {

    private final NetworkLanguages languages;

    private final LanguageResolver resolver;

    private final SharedLanguage shared;

    public LanguageSessionListener(NetworkLanguages languages, LanguageResolver resolver, SharedLanguage shared) {
        this.languages = Objects.requireNonNull(languages, "languages");
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.shared = Objects.requireNonNull(shared, "shared");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        languages.warm(event.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        shared.write(player, languages.languageOf(player.getUniqueId()).orElse(null));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        shared.read(player).ifPresent(mark -> {
            Optional<Locale> here = Optional.ofNullable(mark.locale());
            if (here.equals(languages.languageOf(id))) {
                return;
            }
            here.ifPresentOrElse(locale -> languages.choose(id, locale), () -> languages.forget(id));
        });
    }

    public void arrived(UUID player, @Nullable Locale locale) {
        Player online = Bukkit.getPlayer(player);
        if (online != null) {
            shared.write(online, locale);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLocaleChange(PlayerLocaleChangeEvent event) {
        resolver.rememberClient(event.getPlayer().getUniqueId(), event.locale());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        languages.cool(event.getPlayerUniqueId());
    }
}
