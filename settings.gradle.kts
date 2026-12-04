pluginManagement {
    repositories {
        gradlePluginPortal()

        maven {
            url = 'https://repo.papermc.io/repository/maven-public/'
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()

        maven {
            url = 'https://maven.leafmc.one/snapshots/'
        }
    }
}

rootProject.name = 'ChaosFakePlayers'
