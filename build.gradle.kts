plugins {
    id("net.voxelyn.mod") version "0.1.0"
}

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
version = providers.gradleProperty("mod_version").get() + "+mc" + minecraftVersion
group = "dev.doolemc"

repositories {
    // The API and the loader, from the dev kit and nowhere else.
    exclusiveContent {
        forRepository { maven { url = uri(providers.gradleProperty("voxelynKit").getOrElse("..") + "/repo") } }
        filter { includeGroupAndSubgroups("net.voxelyn") }
    }
    exclusiveContent {
        forRepository { maven { url = uri("https://api.modrinth.com/maven") } }
        filter { includeGroup("maven.modrinth") }
    }
}

dependencies {
    // Optional for players: a backpack that a book can be in. It is a Fabric mod, which Voxelyn runs too.
    compileOnly("maven.modrinth:travelersbackpack:" + providers.gradleProperty("travelers_backpack_version").get())
}

tasks.jar {
    from("LICENSE") { rename { "LICENSE_craftbook.txt" } }
}
