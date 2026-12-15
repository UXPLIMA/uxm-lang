package com.uxplima.lang.adapter.inbound;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.lang.adapter.outbound.NamedLanguages;
import com.uxplima.lang.adapter.outbound.PluginSettings;
import com.uxplima.lang.application.message.Keys;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class LanguageReports {

    private final Messages messages;

    private final NamedLanguages names;

    private final Supplier<PluginSettings.Effects> effects;

    private final Moments moments;

    public LanguageReports(
            Messages messages, NamedLanguages names, Supplier<PluginSettings.Effects> effects, Moments moments) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.names = Objects.requireNonNull(names, "names");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.moments = Objects.requireNonNull(moments, "moments");
    }

    public void reportChanged(Audience viewer, Locale locale) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(locale, "locale");
        moments.fire(viewer, effects.get().changed(), Text.placeholder("language", names.of(locale)));
    }

    public void reportAlready(Audience viewer, Locale locale) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(locale, "locale");
        moments.fire(viewer, effects.get().already(), Text.placeholder("language", names.of(locale)));
    }

    public void reportReset(Audience viewer) {
        Objects.requireNonNull(viewer, "viewer");
        moments.fire(viewer, effects.get().reset());
    }

    public String nameOf(Locale locale) {
        return names.of(locale);
    }

    public String iconOf(Locale locale) {
        return names.iconOf(locale);
    }

    public Component list(Audience viewer, List<Locale> languages) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(languages, "languages");
        Component separator = messages.render(viewer, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                languages.stream()
                        .map(locale -> Component.text(names.of(locale)))
                        .toList());
    }
}
