package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.resolution.fonts.FontCatalogEntry
import io.github.alph_a07.basis.theme.resolution.fonts.GoogleFontCatalog
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.typography.ContentType
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.MetadataType
import io.github.alph_a07.basis.theme.tokens.typography.StructureType
import io.github.alph_a07.basis.theme.tokens.typography.TypeColorRef
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import io.github.alph_a07.basis.theme.tokens.typography.TypographyTokens

/**
 * Enforces hardware and optical readability floors onto rendered typography.
 *
 * Text sizes are guaranteed not to drop below the readable floor [floor] or the font's
 * hardware optical frequency threshold [FontCatalogEntry.minOpticalSizeDp]. Low-fill display
 * families in Light mode are protected against dilution onto muted content colors.
 *
 * @param typography Derived typography tree.
 * @param floor Smallest allowed rendered text size.
 * @param isDark Whether the active mode is Dark mode.
 * @param entries Accumulator of report entries for actual overrides.
 * @param lockedPaths Token paths Control locked, whose roles keep their specified values.
 * @return The typography tree with every size and color constraint enforced.
 */
internal fun enforceTypographyConstraints(
    typography: TypographyTokens,
    floor: SpValue,
    isDark: Boolean,
    entries: MutableList<ReportEntry>,
    lockedPaths: Set<String>,
): TypographyTokens {
    fun role(current: TypeRole, path: String): TypeRole {
        if (path in lockedPaths) {
            return current
        }

        val entry = (current.family as? FontFamilyRef.Catalog)?.let { GoogleFontCatalog.find(it.id) }
        val opticalFloor = entry?.minOpticalSizeDp ?: floor.value
        val effectiveFloor = maxOf(floor.value, opticalFloor)

        var role = current
        if (role.size.value < effectiveFloor) {
            val message =
                if (opticalFloor > floor.value) {
                    "Display font size raised to optical legibility floor."
                } else {
                    "Text size raised to the minimum readable size."
                }

            entries +=
                ReportEntry(
                    path = path,
                    stage = ResolutionStage.Enforce,
                    status = ReportStatus.OverriddenByConstraint,
                    message = message,
                    requested = formatDeterministic(role.size.value),
                    enforced = formatDeterministic(effectiveFloor),
                )

            role = role.copy(size = SpValue(effectiveFloor))
        }

        if (!isDark && entry != null && entry.opticalDensity < LOW_OPTICAL_DENSITY_THRESHOLD) {
            if (role.color == TypeColorRef.ContentMuted) {
                entries +=
                    ReportEntry(
                        path = "$path.color",
                        stage = ResolutionStage.Enforce,
                        status = ReportStatus.OverriddenByConstraint,
                        message =
                            "Low-fill font in light mode promoted to default content color for optical legibility.",
                        requested = "content.muted",
                        enforced = "content.default",
                    )

                role = role.copy(color = TypeColorRef.ContentDefault)
            }
        }

        return role
    }

    val structure =
        listOf(
            role(typography.structure.level1, "typography.structure.level1"),
            role(typography.structure.level2, "typography.structure.level2"),
            role(typography.structure.level3, "typography.structure.level3"),
            role(typography.structure.level4, "typography.structure.level4"),
            role(typography.structure.level5, "typography.structure.level5"),
            role(typography.structure.level6, "typography.structure.level6"),
        )
    val content =
        listOf(
            role(typography.content.level1, "typography.content.level1"),
            role(typography.content.level2, "typography.content.level2"),
            role(typography.content.level3, "typography.content.level3"),
            role(typography.content.level4, "typography.content.level4"),
            role(typography.content.level5, "typography.content.level5"),
        )
    val metadata =
        listOf(
            role(typography.metadata.level1, "typography.metadata.level1"),
            role(typography.metadata.level2, "typography.metadata.level2"),
            role(typography.metadata.level3, "typography.metadata.level3"),
        )
    val sweptStructure = sweepSeparation(structure, STRUCTURE_PATHS, entries, lockedPaths)
    val sweptContent = sweepSeparation(content, CONTENT_PATHS, entries, lockedPaths)
    val sweptMetadata = sweepSeparation(metadata, METADATA_PATHS, entries, lockedPaths)

    return typography.copy(
        structure =
            StructureType(
                level1 = sweptStructure[0],
                level2 = sweptStructure[1],
                level3 = sweptStructure[2],
                level4 = sweptStructure[3],
                level5 = sweptStructure[4],
                level6 = sweptStructure[5],
            ),
        content =
            ContentType(
                level1 = sweptContent[0],
                level2 = sweptContent[1],
                level3 = sweptContent[2],
                level4 = sweptContent[3],
                level5 = sweptContent[4],
            ),
        metadata =
            MetadataType(
                level1 = sweptMetadata[0],
                level2 = sweptMetadata[1],
                level3 = sweptMetadata[2],
            ),
    )
}

/**
 * Bottom-up monotonic sweep: every level must sit at least [MIN_SEPARATION_SP] above the level
 * below it, so floor-raised tail sizes cannot collapse adjacent levels onto each other.
 *
 * Locked roles keep their size and anchor the sweep for the levels above them.
 */
private fun sweepSeparation(
    roles: List<TypeRole>,
    paths: List<String>,
    entries: MutableList<ReportEntry>,
    lockedPaths: Set<String>,
): List<TypeRole> {
    val swept = roles.toMutableList()
    var belowSize: Float? = null

    for (index in swept.indices.reversed()) {
        val path = paths[index]
        val role = swept[index]
        val minimum = belowSize?.plus(MIN_SEPARATION_SP)

        if (path !in lockedPaths && minimum != null && role.size.value < minimum) {
            entries +=
                ReportEntry(
                    path = path,
                    stage = ResolutionStage.Enforce,
                    status = ReportStatus.OverriddenByConstraint,
                    message = "Monotonic separation sweep raised size to keep levels at least 1.0sp apart.",
                    requested = formatDeterministic(role.size.value),
                    enforced = formatDeterministic(minimum),
                )
            swept[index] = role.copy(size = SpValue(minimum))
        }

        belowSize = swept[index].size.value
    }

    return swept
}

/** Token paths of the structure ladder in descending level order. */
private val STRUCTURE_PATHS: List<String> = (1..6).map { "typography.structure.level$it" }

/** Token paths of the content ladder in descending level order. */
private val CONTENT_PATHS: List<String> = (1..5).map { "typography.content.level$it" }

/** Token paths of the metadata ladder in descending level order. */
private val METADATA_PATHS: List<String> = (1..3).map { "typography.metadata.level$it" }

/** Minimum size separation in sp between adjacent ladder levels. */
private const val MIN_SEPARATION_SP: Float = 1f

private const val LOW_OPTICAL_DENSITY_THRESHOLD: Float = 0.35f
