import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    id("org.jlleitschuh.gradle.ktlint")
}

extensions.configure<KtlintExtension> {
    version.set(
        extensions.getByType<VersionCatalogsExtension>().named("libs")
            .findVersion("ktlint")
            .get()
            .requiredVersion,
    )
    // Build output (generated docs samples) is not authored source.
    filter {
        exclude("**/generated/**")
    }
}
