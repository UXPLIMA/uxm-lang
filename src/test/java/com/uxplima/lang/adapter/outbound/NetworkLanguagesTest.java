package com.uxplima.lang.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.lang.application.port.LanguageBroadcast;
import com.uxplima.lang.application.port.LanguageStore;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class NetworkLanguagesTest {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final Locale GERMAN = Locale.forLanguageTag("de");

    private final UUID alex = UUID.randomUUID();
    private final Map<UUID, LanguageStore.Known> rows = new HashMap<>();
    private final List<String> writes = new ArrayList<>();
    private final List<String> published = new ArrayList<>();
    private final Set<UUID> here = new HashSet<>();
    private LanguageBroadcast.@Nullable Listener remote;

    private final LanguageStore store = new LanguageStore() {
        @Override
        public Known find(UUID player) {
            return rows.getOrDefault(player, Known.nothing());
        }

        @Override
        public void save(UUID player, @Nullable Locale chosen, @Nullable Locale client) {
            rows.put(player, new Known(Optional.ofNullable(chosen), Optional.ofNullable(client)));
            writes.add(chosen + "/" + client);
        }

        @Override
        public void close() {}
    };
    private final LanguageBroadcast broadcast = new LanguageBroadcast() {
        @Override
        public void changed(UUID player, @Nullable Locale locale) {
            published.add(String.valueOf(locale));
        }

        @Override
        public void onChange(Listener listener) {
            remote = listener;
        }

        @Override
        public void close() {}
    };

    private NetworkLanguages languages() {
        return new NetworkLanguages(store, broadcast, here::contains);
    }

    @Test
    void aChoiceIsKeptWrittenAndToldToTheOtherServers() {
        NetworkLanguages languages = languages();

        languages.choose(alex, TURKISH);

        assertThat(languages.languageOf(alex)).contains(TURKISH);
        assertThat(store.find(alex).chosen()).contains(TURKISH);
        assertThat(published).containsExactly("tr");
    }

    @Test
    void aJoiningPlayerIsReadFromTheStoreAndALeavingOneIsDroppedFromMemoryOnly() {
        rows.put(alex, new LanguageStore.Known(Optional.of(GERMAN), Optional.of(TURKISH)));
        NetworkLanguages languages = languages();

        languages.warm(alex);
        assertThat(languages.languageOf(alex)).contains(GERMAN);
        assertThat(languages.lastClientLanguageOf(alex)).contains(TURKISH);

        languages.cool(alex);
        assertThat(languages.languageOf(alex)).isEmpty();
        assertThat(rows).containsKey(alex);
    }

    @Test
    void forgettingClearsTheChoiceButKeepsTheClientLanguage() {
        NetworkLanguages languages = languages();
        languages.rememberClientLanguage(alex, GERMAN);
        languages.choose(alex, TURKISH);

        languages.forget(alex);

        assertThat(languages.languageOf(alex)).isEmpty();
        assertThat(store.find(alex)).isEqualTo(new LanguageStore.Known(Optional.empty(), Optional.of(GERMAN)));
        assertThat(published).containsExactly("tr", "null");
    }

    @Test
    void theSameClientLanguageTwiceIsWrittenOnce() {
        NetworkLanguages languages = languages();

        languages.rememberClientLanguage(alex, GERMAN);
        languages.rememberClientLanguage(alex, GERMAN);
        languages.rememberClientLanguage(alex, TURKISH);

        assertThat(writes).containsExactly("null/de", "null/tr");
    }

    @Test
    void aChangeFromAnotherServerReachesAPlayerWhoIsHereAndNeverTheStore() {
        NetworkLanguages languages = languages();
        List<String> arrived = new ArrayList<>();
        languages.onArrival((player, locale) -> arrived.add(String.valueOf(locale)));
        here.add(alex);

        hear(alex, TURKISH);

        assertThat(languages.languageOf(alex)).contains(TURKISH);
        assertThat(arrived).containsExactly("tr");
        assertThat(writes).isEmpty();
    }

    @Test
    void aChangeForAPlayerWhoIsElsewhereIsSkipped() {
        NetworkLanguages languages = languages();

        hear(alex, TURKISH);

        assertThat(languages.languageOf(alex)).isEmpty();
    }

    @Test
    void aClearedChoiceFromAnotherServerClearsItHere() {
        NetworkLanguages languages = languages();
        here.add(alex);
        languages.choose(alex, TURKISH);

        hear(alex, null);

        assertThat(languages.languageOf(alex)).isEmpty();
    }

    private void hear(UUID player, @Nullable Locale locale) {
        LanguageBroadcast.Listener listener = remote;
        assertThat(listener).isNotNull();
        if (listener != null) {
            listener.changed(player, locale);
        }
    }
}
