package com.uxplima.lang.application.port;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public interface LanguageStore extends AutoCloseable {

    record Known(Optional<Locale> chosen, Optional<Locale> client) {

        public Known {
            Objects.requireNonNull(chosen, "chosen");
            Objects.requireNonNull(client, "client");
        }

        public static Known nothing() {
            return new Known(Optional.empty(), Optional.empty());
        }
    }

    Known find(UUID player);

    void save(UUID player, @Nullable Locale chosen, @Nullable Locale client);

    @Override
    void close();
}
