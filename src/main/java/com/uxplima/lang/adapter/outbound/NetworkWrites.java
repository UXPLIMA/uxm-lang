package com.uxplima.lang.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmlib.text.language.LanguageService;

public final class NetworkWrites implements LanguageService {

    private final NetworkLanguages network;

    public NetworkWrites(NetworkLanguages network) {
        this.network = Objects.requireNonNull(network, "network");
    }

    @Override
    public Optional<Locale> languageOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return Optional.empty();
    }

    @Override
    public void choose(UUID player, Locale locale) {
        network.choose(player, locale);
    }

    @Override
    public void forget(UUID player) {
        network.forget(player);
    }

    @Override
    public Optional<Locale> lastClientLanguageOf(UUID player) {
        return network.lastClientLanguageOf(player);
    }

    @Override
    public void rememberClientLanguage(UUID player, Locale locale) {
        network.rememberClientLanguage(player, locale);
    }
}
