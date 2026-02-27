rootProject.name = "reelsup-backend"

// Convention Plugins
includeBuild("build-logic")

// App Modules
include("api", "batch", "common")

// Version Catalog + 저장소 중앙 관리
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}
