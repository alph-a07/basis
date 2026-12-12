package io.github.alph_a07.basis.components.annotation

import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId

/**
 * Metadata annotation for Basis component documentation generation.
 *
 * @property id Kebab-case identifier for documentation routing.
 * @property family Component taxonomy family name.
 * @property role Compose accessibility semantics role name.
 * @property minTouchTargetDp Minimum physical touch target width and height in dp (0 if not applicable).
 * @property respectsReducedMotion Whether the component respects reduced motion user settings.
 * @property quickStartSample Idiomatic Compose call-site usage snippet.
 * @property states Interaction states the component resolves styles for.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
public annotation class BasisComponentDoc(
    val id: String = "",
    val family: String = "Foundation",
    val role: String = "None",
    val minTouchTargetDp: Int = 0,
    val respectsReducedMotion: Boolean = true,
    val quickStartSample: String = "",
    val states: Array<StateId> = [],
)
