pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

rootProject.name = "dom1no"

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

include(":shared", ":server")
if (file("client").isDirectory) {
    include(":client")
}
