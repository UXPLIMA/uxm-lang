package com.uxplima.lang.adapter.inbound.gui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.lang.adapter.inbound.LanguageReports;
import com.uxplima.lang.application.message.Keys;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.message.Messages;

public final class LanguageMenu {

    public static final String MENU = "language";

    private static final String FILE = "menus/language.conf";

    private static final String LIST = "lang:languages";

    public record Choice(Locale locale) {

        public Choice {
            Objects.requireNonNull(locale, "locale");
        }
    }

    private final Messages messages;
    private final LanguageChoices choices;
    private final LanguageReports reports;
    private final Menus menus;
    private final Path dataFolder;
    private final Log log;

    public LanguageMenu(
            MenuBindings bindings,
            Menus menus,
            Path dataFolder,
            Log log,
            Messages messages,
            LanguageChoices choices,
            LanguageReports reports) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.log = Objects.requireNonNull(log, "log");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.reports = Objects.requireNonNull(reports, "reports");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("lang:choose", this::choose);
        bindings.action("lang:reset", ctx -> reset(ctx.player()));
        bindings.list(LIST, this::rows);
        bindings.placeholder("tag", ctx -> ctx.entry(Choice.class).locale().toLanguageTag());
        bindings.placeholder(
                "language", ctx -> reports.nameOf(ctx.entry(Choice.class).locale()));
        bindings.placeholder("state", this::state);
        bindings.placeholder(
                "language_icon", ctx -> reports.iconOf(ctx.entry(Choice.class).locale()));

        reload();
    }

    public boolean registered() {
        return menus.registeredSpec(MENU).isPresent();
    }

    public void reload() {
        Path onDisk = dataFolder.resolve(FILE);
        if (!Files.isRegularFile(onDisk)) {
            menus.unregisterSpec(MENU);
            return;
        }
        MenuSpec spec = MenuSpecs.loadOrBundled(FILE, dataFolder, 3, log);
        menus.registerSpec(MENU, spec);
    }

    public List<String> problems(MenuBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        return menus.registeredSpec(MENU)
                .map(spec -> bindings.validate(List.of(spec)))
                .orElseGet(List::of);
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        if (!exists()) {
            messages.send(viewer, Keys.MENU_MISSING, Text.placeholder("menu", MENU));
            return;
        }
        menus.open(viewer, MENU, null);
    }

    public boolean exists() {
        return menus.registeredSpec(MENU).isPresent();
    }

    private List<Choice> rows(MenuContext ctx) {
        List<Choice> rows = new ArrayList<>();
        for (Locale locale : choices.available()) {
            rows.add(new Choice(locale));
        }
        return rows;
    }

    private String state(MenuContext ctx) {
        Locale reading = messages.localeOf(ctx.viewer());
        Keys state =
                ctx.entry(Choice.class).locale().equals(reading) ? Keys.MENU_STATE_CURRENT : Keys.MENU_STATE_AVAILABLE;
        return PlainTextComponentSerializer.plainText().serialize(messages.render(ctx.viewer(), state));
    }

    private void choose(MenuActionContext ctx) {
        Optional<Object> clicked = ctx.context().entry();
        if (clicked.isEmpty() || !(clicked.get() instanceof Choice row)) {
            return;
        }
        Player viewer = ctx.player();
        Locale locale = row.locale();
        choices.choose(viewer.getUniqueId(), locale);
        viewer.closeInventory();
        reports.reportChanged(viewer, locale);
    }

    private void reset(Player viewer) {
        choices.reset(viewer.getUniqueId());
        viewer.closeInventory();
        reports.reportReset(viewer);
    }
}
