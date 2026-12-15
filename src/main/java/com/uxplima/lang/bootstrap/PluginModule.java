package com.uxplima.lang.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.lang.adapter.inbound.LangMoments;
import com.uxplima.lang.adapter.inbound.LanguageReports;
import com.uxplima.lang.adapter.inbound.command.AdminCommand;
import com.uxplima.lang.adapter.inbound.command.LanguageCommand;
import com.uxplima.lang.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.lang.adapter.inbound.gui.LanguageMenu;
import com.uxplima.lang.adapter.inbound.listener.LanguageSessionListener;
import com.uxplima.lang.adapter.outbound.NamedLanguages;
import com.uxplima.lang.adapter.outbound.NetworkLanguages;
import com.uxplima.lang.adapter.outbound.NetworkWrites;
import com.uxplima.lang.adapter.outbound.PluginHealth;
import com.uxplima.lang.adapter.outbound.PluginSettings;
import com.uxplima.lang.adapter.outbound.SqlLanguageStore;
import com.uxplima.lang.adapter.outbound.network.LettuceWire;
import com.uxplima.lang.adapter.outbound.network.RedisLanguageBroadcast;
import com.uxplima.lang.application.message.Keys;
import com.uxplima.lang.application.port.LanguageBroadcast;
import com.uxplima.lang.application.port.LanguageStore;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.config.ClasspathFiles;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.migration.MigrationResources;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.language.PlayerLanguages;
import com.uxplima.uxmlib.text.language.SharedLanguage;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";
    private static final String MENUS = "menus";
    private static final String MIGRATIONS = "db/migration";

    private static final String THEME_FOLDER = "uxmTheme";

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private @Nullable NamedLanguages names;

    private volatile Languages languages;

    private @Nullable Database database;
    private com.uxplima.uxmlib.storage.sql.@org.jspecify.annotations.Nullable StorageSettings storageOpened;

    private @Nullable LanguageStore store;

    private @Nullable LanguageBroadcast broadcast;

    private @Nullable LanguageMenu menu;

    private @Nullable Menus menus;

    private @Nullable MenuListener menuClicks;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.languages = readLanguages();
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Scheduler scheduler = new PaperScheduler(plugin);
        reportLanguageProblems();

        Database database = openDatabase();
        this.database = database;
        LanguageStore opened = new SqlLanguageStore(
                database, settings.current().storage().table("player"), scheduler, plugin.getSLF4JLogger());
        this.store = opened;
        LanguageBroadcast bus = openBroadcast();
        this.broadcast = bus;

        NetworkLanguages service =
                new NetworkLanguages(opened, bus, player -> plugin.getServer().getPlayer(player) != null);
        SharedLanguage shared = SharedLanguage.onServer();
        NetworkWrites writes = new NetworkWrites(service);
        LanguageResolver resolver = new LanguageResolver(
                () -> settings.current().language(), PlayerLanguages.inMemory(), () -> Optional.of(writes), shared);

        Messages built = new Messages(styledCatalog(), resolver);
        this.messages = built;
        settings.afterReload(this::reload);

        NamedLanguages named =
                new NamedLanguages(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.names = named;
        LanguageReports reports = new LanguageReports(
                built,
                named,
                () -> settings.current().effects(),
                new LangMoments(plugin.getServer(), scheduler, built, styler()));
        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());

        LanguageServices.register(plugin, service);

        LanguageSessionListener session = new LanguageSessionListener(service, resolver, shared);
        service.onArrival(session::arrived);
        plugin.getServer().getPluginManager().registerEvents(session, plugin);

        MenuBindings bindings = new MenuBindings();
        MenuRenderer menuRenderer = new MenuRenderer(
                new ItemRenderer(new CatalogueWords(built, styler()), () -> styler().theme(), bindings.placeholders()),
                bindings.conditions());
        Menus engine = Menus.builder(menuRenderer, scheduler, bindings.lists())
                .openRegistries(bindings.actions(), bindings.conditions())
                // pair every open falls through to a chest and a Bedrock player is left with a
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .build();
        this.menus = engine;
        MenuBasics.register(bindings, engine);
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        menuRenderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;

        LanguageMenu window = new LanguageMenu(
                bindings, engine, plugin.getDataFolder().toPath(), Log.of(plugin.getLogger()), built, choices, reports);
        this.menu = window;
        for (String unanswered : window.problems(bindings)) {
            plugin.getSLF4JLogger().warn("The language window names '{}', and nothing answers it.", unanswered);
        }

        registerCommands(scheduler, choices, reports, built, window);
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        LanguageMenu drawn = this.menu;
        Database opened = this.database;
        com.uxplima.uxmlib.storage.sql.StorageSettings openedWith = this.storageOpened;
        return java.util.List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.ping(),
                        () -> opened == null || openedWith == null ? "not open" : openedWith.describe(opened)),
                PluginHealth.content(() -> foundLocales().size()),
                PluginHealth.windows(() -> drawn != null && drawn.registered() ? 1 : 0));
    }

    void shutdown() {
        Operands.forgetEverything();
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
        if (menus != null) {
            menus.shutdown();
            menus = null;
        }
        if (broadcast != null) {
            broadcast.close();
            broadcast = null;
        }
        if (store != null) {
            store.close();
            store = null;
        }
    }

    private Database openDatabase() {
        StorageSettings storage = settings.current().storage();
        Database opened = storage.open(plugin.getDataFolder().toPath(), plugin.getName());
        this.storageOpened = storage;
        Consumer<Database> migrate = into -> storage.migrate(
                into, MigrationResources.loadRequired(getClass().getClassLoader(), MIGRATIONS), "player");
        StorageCopy.atStart(storage, plugin.getDataFolder().toPath(), migrate, opened);
        return opened;
    }

    private LanguageBroadcast openBroadcast() {
        PluginSettings.Network network = settings.current().network();
        if (network.transport() == PluginSettings.Transport.NONE) {
            return LanguageBroadcast.none();
        }
        return new RedisLanguageBroadcast(
                LettuceWire.open(
                        network.redis(), warning -> plugin.getSLF4JLogger().warn(warning)),
                network.redis().channel(),
                network.serverId());
    }

    private void registerCommands(
            Scheduler scheduler,
            LanguageChoices choices,
            LanguageReports reports,
            Messages messages,
            LanguageMenu menu) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices));

        if (commands.isEnabled(LanguageCommand.KEY, "lang")) {
            AnnotatedCommands.register(
                    plugin, new LanguageCommand(choices, reports, settings, messages, menu), resolvers, scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmlang")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            choices,
                            reports,
                            messages,
                            plugin.getPluginMeta().getVersion(),
                            scheduler,
                            this::healthChecks),
                    resolvers,
                    scheduler);
        }
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        this.languages = readLanguages();
        reportLanguageProblems();
        styler().reload(loadTheme());
        if (names != null) {
            names.reload();
        }
        if (menu != null) {
            menu.reload();
        }
        messages.reload(styledCatalog());
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveIfAbsent(dataFolder, "languages.conf");
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
        for (String window : ClasspathFiles.list(getClass().getClassLoader(), MENUS)) {
            saveIfAbsent(dataFolder, MENUS + "/" + window);
        }
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
