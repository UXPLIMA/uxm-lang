package com.uxplima.lang.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.lang.adapter.inbound.LanguageReports;
import com.uxplima.lang.adapter.outbound.PluginSettings;
import com.uxplima.lang.application.message.Keys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthLines;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmlang", description = "Manage player languages")
public final class AdminCommand {

    public static final String KEY = "uxmlang";

    private final PluginSettings settings;
    private final LanguageChoices choices;
    private final LanguageReports reports;
    private final Messages messages;
    private final String version;

    private final Scheduler scheduler;
    private final Supplier<List<HealthCheck>> health;

    public AdminCommand(
            PluginSettings settings,
            LanguageChoices choices,
            LanguageReports reports,
            Messages messages,
            String version,
            Scheduler scheduler,
            Supplier<List<HealthCheck>> health) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.health = Objects.requireNonNull(health, "health");
    }

    @Subcommand("")
    @Permission("uxmlang.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Reload the config and content files")
    @Permission("uxmlang.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Show the plugin version")
    @Permission("uxmlang.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "get", fallbackName = "get", description = "Show the language a player reads")
    @Permission("uxmlang.admin.get")
    public void get(Sender sender, @Arg("player") Player target) {
        messages.send(
                sender.bukkit(),
                Keys.LANGUAGE_OF_OTHER,
                Text.placeholder("player", target.getName()),
                Text.placeholder("language", reports.nameOf(messages.localeOf(target))));
    }

    @FromConfig(value = "set", fallbackName = "set", description = "Set a player's language")
    @Permission("uxmlang.admin.set")
    public void set(
            Sender sender,
            @Arg("player") Player target,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Optional<Locale> wanted = choices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    sender.bukkit(),
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", reports.list(sender.bukkit(), choices.available())));
            return;
        }
        Locale locale = wanted.get();
        choices.choose(target.getUniqueId(), locale);
        messages.send(
                sender.bukkit(),
                Keys.LANGUAGE_SET_OTHER,
                Text.placeholder("player", target.getName()),
                Text.placeholder("language", reports.nameOf(locale)));
        reports.reportChanged(target, locale);
    }

    @FromConfig(value = "reset", fallbackName = "reset", description = "Clear a player's language choice")
    @Permission("uxmlang.admin.set")
    public void reset(Sender sender, @Arg("player") Player target) {
        choices.reset(target.getUniqueId());
        messages.send(sender.bukkit(), Keys.LANGUAGE_RESET_OTHER, Text.placeholder("player", target.getName()));
        reports.reportReset(target);
    }

    @FromConfig(value = "doctor", fallbackName = "doctor", description = "Check the plugin and list any problem")
    @Permission("uxmlang.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        HealthLines lines = new HealthLines(messages, Keys.DOCTOR_CHECKS);
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.component("check", lines.name(sender.bukkit(), entry)),
                    Text.component("said", lines.said(sender.bukkit(), entry)));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }
}
