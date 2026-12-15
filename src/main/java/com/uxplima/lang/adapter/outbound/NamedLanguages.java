package com.uxplima.lang.adapter.outbound;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.language.LanguageNames;

public final class NamedLanguages {

    private static final String DEFAULT_ICON = "default";
    private static final String PAPER = "PAPER";

    private final Path file;

    private volatile Map<String, String> names;
    private volatile Map<String, String> icons;

    public NamedLanguages(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        HoconConfig config = HoconConfig.load(file);
        this.names = read(config, "names");
        this.icons = read(config, "icons");
    }

    public void reload() {
        HoconConfig config = HoconConfig.load(file);
        this.names = read(config, "names");
        this.icons = read(config, "icons");
    }

    public String of(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        String named = names.get(locale.toLanguageTag().toLowerCase(Locale.ROOT));
        if (named != null && !named.isBlank()) {
            return named;
        }
        return LanguageNames.of(locale);
    }

    public String iconOf(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        String own = icons.get(locale.toLanguageTag().toLowerCase(Locale.ROOT));
        if (own != null && !own.isBlank()) {
            return own;
        }
        String fallback = icons.get(DEFAULT_ICON);
        return fallback == null || fallback.isBlank() ? PAPER : fallback;
    }

    private static Map<String, String> read(HoconConfig config, String block) {
        return config.keys(block).stream()
                .collect(Collectors.toUnmodifiableMap(
                        key -> key.toLowerCase(Locale.ROOT), key -> config.getString(block + "." + key, "")));
    }
}
