package com.uxplima.lang.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    USAGE("admin.usage", "<tag:'TEMPLATE'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'TEMPLATE'> <body>uxmLang <value><version>"),
    RELOADED("admin.reloaded", "<tag:'TEMPLATE'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),

    LANGUAGE_CURRENT("language.current", "<tag:'LANGUAGE'> <body>You read this server in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'LANGUAGE'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'LANGUAGE'> <body>You now read this server in <value><language><body>."),
    LANGUAGE_ALREADY(
            "language.already", "<tag:'LANGUAGE'> <body>You already read this server in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'LANGUAGE'> <body>Your language follows your client again."),
    LANGUAGE_RESET_OTHER(
            "language.reset-other", "<tag:'LANGUAGE'> <body><value><player><body> follows their client again."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_OTHER(
            "language.set-other", "<tag:'LANGUAGE'> <body><value><player><body> now reads <value><language><body>."),
    LANGUAGE_OF_OTHER(
            "language.of-other", "<tag:'LANGUAGE'> <body><value><player><body> reads <value><language><body>."),

    MENU_MISSING(
            "error.menu-missing",
            "<etag:'ERROR'> <body>The <value><menu><body> window could not be read. The console holds the reason."),
    MENU_STATE_CURRENT("menu.language.state.current", "Reading now"),
    MENU_STATE_AVAILABLE("menu.language.state.available", "Available"),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'LANG'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_CONTENT("admin.doctor.check.content", "content"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so chosen languages are not saved"),
    DOCTOR_CONTENT_NONE(
            "admin.doctor.content.none", "no language file was read, so every line is the built-in English"),
    DOCTOR_CONTENT_READ("admin.doctor.content.read", "<count> read"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read");
    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
