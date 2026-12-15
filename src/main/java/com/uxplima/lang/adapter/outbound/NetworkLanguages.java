package com.uxplima.lang.adapter.outbound;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.lang.application.port.LanguageBroadcast;
import com.uxplima.lang.application.port.LanguageStore;
import com.uxplima.uxmlib.text.language.LanguageService;
import org.jspecify.annotations.Nullable;

public final class NetworkLanguages implements LanguageService {

    @FunctionalInterface
    public interface Presence {
        boolean isHere(UUID player);
    }

    private final LanguageStore store;

    private final LanguageBroadcast broadcast;

    private final Presence presence;

    private final Map<UUID, Locale> chosen = new ConcurrentHashMap<>();

    private final Map<UUID, Locale> clients = new ConcurrentHashMap<>();

    private volatile Arrival arrival = (player, locale) -> {};

    @FunctionalInterface
    public interface Arrival {
        void arrived(UUID player, @Nullable Locale locale);
    }

    public NetworkLanguages(LanguageStore store, LanguageBroadcast broadcast, Presence presence) {
        this.store = Objects.requireNonNull(store, "store");
        this.broadcast = Objects.requireNonNull(broadcast, "broadcast");
        this.presence = Objects.requireNonNull(presence, "presence");
        broadcast.onChange(this::accept);
    }

    public void warm(UUID player) {
        Objects.requireNonNull(player, "player");
        LanguageStore.Known known = store.find(player);
        known.chosen().ifPresent(locale -> chosen.put(player, locale));
        known.client().ifPresent(locale -> clients.put(player, locale));
    }

    public void onArrival(Arrival arrival) {
        this.arrival = Objects.requireNonNull(arrival, "arrival");
    }

    public void cool(UUID player) {
        Objects.requireNonNull(player, "player");
        chosen.remove(player);
        clients.remove(player);
    }

    @Override
    public Optional<Locale> languageOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return Optional.ofNullable(chosen.get(player));
    }

    @Override
    public void choose(UUID player, Locale locale) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(locale, "locale");
        chosen.put(player, locale);
        store.save(player, locale, clients.get(player));
        broadcast.changed(player, locale);
    }

    @Override
    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        chosen.remove(player);
        store.save(player, null, clients.get(player));
        broadcast.changed(player, null);
    }

    @Override
    public Optional<Locale> lastClientLanguageOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return Optional.ofNullable(clients.get(player));
    }

    @Override
    public void rememberClientLanguage(UUID player, Locale locale) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(locale, "locale");
        if (locale.equals(clients.put(player, locale))) {
            return;
        }
        store.save(player, chosen.get(player), locale);
    }

    private void accept(UUID player, @Nullable Locale locale) {
        if (!presence.isHere(player)) {
            return;
        }
        if (locale == null) {
            chosen.remove(player);
        } else {
            chosen.put(player, locale);
        }
        arrival.arrived(player, locale);
    }
}
