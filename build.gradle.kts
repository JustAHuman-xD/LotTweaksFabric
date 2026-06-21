import org.gradle.kotlin.dsl.implementation

plugins {
	id("net.fabricmc.fabric-loom")
}

val modId = providers.gradleProperty("mod_id").get()
val modName = providers.gradleProperty("mod_name").get()
version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

val loaderVersion = providers.gradleProperty("loader_version").get()
val minecraftVersion = providers.gradleProperty("minecraft_version").get()

repositories {}

dependencies {
	minecraft("com.mojang:minecraft:${minecraftVersion}")
	
	implementation("net.fabricmc:fabric-loader:${loaderVersion}")
	implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
}

tasks.processResources {
	val version = version
	val modId = modId
	val modName = modName
	val loaderVersion = loaderVersion
	val minecraftVersion = minecraftVersion
	inputs.property("mod_id", modId)
	inputs.property("mod_name", modName)
	inputs.property("version", version)
	inputs.property("loader_version", loaderVersion)
	inputs.property("minecraft_version", minecraftVersion)

	filesMatching("fabric.mod.json") {
		expand("version" to version,
			"minecraft_version" to minecraftVersion,
			"loader_version" to loaderVersion,
			"mod_id" to modId,
			"mod_name" to modName)
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.release = 25
}

java {
	withSourcesJar()

	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
	val projectName = project.name
	inputs.property("projectName", projectName)

	from("LICENSE") {
		rename { "${it}_$projectName" }
	}
}