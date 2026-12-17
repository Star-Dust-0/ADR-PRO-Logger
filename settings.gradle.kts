pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()

    val gprUser = providers.gradleProperty("gpr.user").orNull
      ?: System.getenv("GPR_USER")
      ?: System.getenv("GITHUB_ACTOR")
      ?: ""
    val gprToken = providers.gradleProperty("gpr.token").orNull
      ?: System.getenv("GPR_TOKEN")
      ?: System.getenv("GITHUB_TOKEN")
      ?: ""

    listOf(
      "https://maven.pkg.github.com/tribalfs/oneui-design",
      "https://maven.pkg.github.com/tribalfs/sesl-androidx",
      "https://maven.pkg.github.com/tribalfs/sesl-material-components-android",
    ).forEach { repoUrl ->
      maven {
        url = uri(repoUrl)
        credentials {
          username = gprUser
          password = gprToken
        }
      }
    }
  }
}

rootProject.name = "ADR-PRO"

include(":app")
