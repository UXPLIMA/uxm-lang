plugins {
    id("uxm.paper-plugin")
}

group = "com.uxplima"
version = project.findProperty("projectVersion")?.toString() ?: "0.0.1-SNAPSHOT"

uxplima {
    slug = "lang"
}

repositories {
    maven("https://repo.extendedclip.com/releases/")
}

dependencies {
    implementation(uxm.uxmlib.common)
    implementation(uxm.uxmlib.command)
    implementation(uxm.uxmlib.item)
    implementation(uxm.uxmlib.gui)
    implementation(uxm.uxmlib.menu)
    implementation(uxm.uxmlib.storage)
    implementation(uxm.uxmlib.bedrock)
    implementation(uxm.uxmlib.condition)
    implementation(uxm.uxmlib.integration)
    implementation(uxm.configurate.hocon)
    implementation(uxm.bstats.bukkit)
    implementation(uxm.uxmlib.redis)
    implementation(libs.lettuce.core)
    compileOnly(uxm.placeholderapi)
}

tasks.shadowJar {
    relocate("io.lettuce", "com.uxplima.lang.libs.lettuce")
    relocate("io.netty.resolver.dns", "com.uxplima.lang.libs.netty.resolver.dns")
    relocate("io.netty.handler.codec.dns", "com.uxplima.lang.libs.netty.handler.codec.dns")
    relocate("redis.clients.authentication", "com.uxplima.lang.libs.redisauth")
    relocate("rebindAddress", "com.uxplima.lang.libs.rebindAddress")
    dependencies {
        exclude(dependency("io.netty:netty-(?!resolver-dns|codec-dns).*:.*"))
        exclude(dependency("io.projectreactor:.*:.*"))
        exclude(dependency("org.reactivestreams:.*:.*"))
    }
}
