pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "OpenTorrentDownloader"
include(
    ":app", ":core-model", ":core-storage", ":core-engine-http",
    ":core-engine-bt", ":core-sound", ":core-theme", ":core-i18n",
    ":core-service", ":feature-tasks", ":feature-seeding", ":feature-settings"
)