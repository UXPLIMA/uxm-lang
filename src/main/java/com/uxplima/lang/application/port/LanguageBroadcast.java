package com.uxplima.lang.application.port;

import java.util.Locale;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public interface LanguageBroadcast extends AutoCloseable {

    void changed(UUID player, @Nullable Locale locale);

    void onChange(Listener listener);

    @Override
    void close();

    @FunctionalInterface
    interface Listener {
        void changed(UUID player, @Nullable Locale locale);
    }

    static LanguageBroadcast none() {
        return new LanguageBroadcast() {

            @Override
            public void changed(UUID player, @Nullable Locale locale) {}

            @Override
            public void onChange(Listener listener) {}

            @Override
            public void close() {}
        };
    }
}
