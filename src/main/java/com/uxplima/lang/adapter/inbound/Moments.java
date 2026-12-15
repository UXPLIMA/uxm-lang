package com.uxplima.lang.adapter.inbound;

import java.util.List;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public interface Moments {

    void fire(Audience viewer, List<String> lines, TagResolver... values);

    static Moments silent() {
        return (viewer, lines, values) -> {};
    }
}
