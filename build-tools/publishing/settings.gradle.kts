/*
 * Copyright 2022-2024 Broadcom. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
pluginManagement {
    repositories {
        val repositoryConfigFilePath = providers.gradleProperty("spring.gemfire.repositories").getOrElse(
          providers.environmentVariable("HOME").get() + "/.gradle/gradleRepositories.json"
        )

        val jsonString = File(repositoryConfigFilePath).readText(Charsets.UTF_8)
        val repositories = groovy.json.JsonSlurper().parseText(jsonString) as Map<*, *>
        (repositories["repositories"] as List<*>).filterNotNull().map { entry -> entry as Map<*, *> }
          .forEach { entry ->
            entry.apply {
              maven {
                url = uri(entry["url"]!! as String)
                if (!entry["username"]?.toString().isNullOrBlank()) {
                  credentials {
                    username = entry["username"] as String
                    password = entry["password"] as String
                  }
                }
              }
            }
          }
        if (providers.gradleProperty("useMavenCentral").getOrElse("false").toBoolean()) {
            gradlePluginPortal()
        }
    }
}

dependencyResolutionManagement{
    versionCatalogs {
        create("publishLibs"){
            from(files("../../gradle/publish.versions.toml"))
            overrideProperty("kotlinGradlePluginVersion")
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.7.0"
}

// Gradle has no built-in way to override a version catalog value from the command line
// (https://github.com/gradle/gradle/issues/20070). Overriding it in settings is the
// supported approach: pass -P<versionName>=<version> or -D<versionName>=<version>.
fun VersionCatalogBuilder.overrideProperty(property: String) {
    val value = System.getProperty(property)
        ?: (settings as? ExtensionAware)?.extensions?.extraProperties?.let {
            if (it.has(property)) it.get(property) as? String else null
        }
    if (value != null) {
        logger.debug("Overriding $property: $value")
        version(property, value)
    }
}
