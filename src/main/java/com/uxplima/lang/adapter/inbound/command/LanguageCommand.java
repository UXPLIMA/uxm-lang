package com.uxplima.lang.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.lang.adapter.inbound.LanguageReports;
import com.uxplima.lang.adapter.inbound.gui.LanguageMenu;
import com.uxplima.lang.adapter.outbound.PluginSettings;
import com.uxplima.lang.application.message.Keys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(
        value = LanguageCommand.KEY,
        fallbackName = "lang",
        description = "Choose the language you read this server in")
@Permission("uxmlang.use")
public final class LanguageCommand {

    public static final String KEY = "language";

    private final LanguageChoices choices;
    private final LanguageReports reports;
    private final PluginSettings settings;
    private final Messages messages;
    private final LanguageMenu menu;

    public LanguageCommand(
            LanguageChoices choices,
            LanguageReports reports,
            PluginSettings settings,
            Messages messages,
            LanguageMenu menu) {
        this.choices = Objects.requireNonNull(choices, "choices");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    @Subcommand("")
    @PlayerOnly
    public void open(Sender sender) {
        Player player = player(sender);
        if (menu.exists()) {
            menu.open(player);
            return;
        }
        say(player);
    }

    @FromConfig(
            value = "list",
            fallbackName = "list",
            description = "Say what this player reads now, and what else there is")
    @PlayerOnly
    public void list(Sender sender) {
        say(player(sender));
    }

    private void say(Player player) {
        messages.send(
                player, Keys.LANGUAGE_CURRENT, Text.placeholder("language", reports.nameOf(messages.localeOf(player))));
        messages.send(
                player, Keys.LANGUAGE_CHOICES, Text.component("languages", reports.list(player, choices.available())));
    }

    @FromConfig(
            value = "set",
            fallbackName = "set",
            description = "Read the server in one language, whatever the client is set to")
    @PlayerOnly
    public void set(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = choices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", reports.list(player, choices.available())));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            reports.reportAlready(player, locale);
            return;
        }
        choices.choose(player.getUniqueId(), locale);
        reports.reportChanged(player, locale);
    }

    @FromConfig(
            value = "reset",
            fallbackName = "reset",
            description = "Follow the client again, as a player who never chose anything does")
    @PlayerOnly
    public void reset(Sender sender) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        choices.reset(player.getUniqueId());
        reports.reportReset(player);
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = settings.current().language().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", reports.nameOf(forced.get())));
        return true;
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
