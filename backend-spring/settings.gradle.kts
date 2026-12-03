pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "bitacora-spring"

// Dos microservicios independientes + utilidades compartidas.
include("common")
include("registro-service")
include("antecedentes-service")
