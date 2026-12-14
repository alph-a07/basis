package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DensityFeel
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.RadiusFeel
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.TypographyIdentity
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.TypeRolePatch
import io.github.alph_a07.basis.theme.resolution.constants.DefaultFontBias
import io.github.alph_a07.basis.theme.resolution.fonts.FontCatalogReader
import io.github.alph_a07.basis.theme.resolution.fonts.GoogleFontCatalog
import io.github.alph_a07.basis.theme.resolution.fonts.GoogleFontsCategory
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.tokens.typography.CustomFontKey
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.GoogleFontId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FontAssignmentTest {

    @Test
    fun catalogLoadsAllVendoredFamilies() {
        val all = GoogleFontCatalog.all
        assertEquals(EXPECTED_CATALOG_COUNT, all.size)

        for (entry in all) {
            assertTrue(entry.familyName.isNotBlank())
            assertTrue(entry.googleFontsKey.isNotBlank())
            assertTrue(entry.displayAffinity in 0f..1f)
            assertTrue(entry.textAffinity in 0f..1f)
            assertTrue(entry.metaAffinity in 0f..1f)
            assertTrue(entry.expressiveness in 0f..1f)
            assertTrue(entry.roundness in 0f..1f)
            assertTrue(entry.opticalDensity in 0f..1f)
            assertTrue(entry.minOpticalSizeDp >= 0f)
            assertTrue(entry.lightModeWeightBias >= 0)
        }
    }

    @Test
    fun catalogLookupIsCaseAndWhitespaceInsensitive() {
        val interLower = GoogleFontCatalog.find(GoogleFontId("inter"))
        val interUpper = GoogleFontCatalog.find(GoogleFontId("Inter"))
        assertNotNull(interLower)
        assertEquals(interLower, interUpper)
        assertEquals("Inter", interLower.familyName)

        val openSansKebab = GoogleFontCatalog.find(GoogleFontId("open-sans"))
        val openSansSpaced = GoogleFontCatalog.find(GoogleFontId("Open Sans"))
        val openSansSnake = GoogleFontCatalog.find(GoogleFontId("open_sans"))
        assertNotNull(openSansKebab)
        assertEquals(openSansKebab, openSansSpaced)
        assertEquals(openSansKebab, openSansSnake)
        assertEquals("Open Sans", openSansKebab.familyName)
    }

    @Test
    fun categoryIndexAndAffinityPoolsArePopulated() {
        val sans = GoogleFontCatalog.byCategory(GoogleFontsCategory.SansSerif)
        val serifs = GoogleFontCatalog.byCategory(GoogleFontsCategory.Serif)
        val displays = GoogleFontCatalog.byCategory(GoogleFontsCategory.Display)

        assertTrue(sans.isNotEmpty())
        assertTrue(serifs.isNotEmpty())
        assertTrue(displays.isNotEmpty())

        assertTrue(GoogleFontCatalog.topStructureCandidates.isNotEmpty())
        assertTrue(GoogleFontCatalog.topContentCandidates.isNotEmpty())
        assertTrue(GoogleFontCatalog.topMetadataCandidates.isNotEmpty())
    }

    @Test
    fun pinsWinOverCandidates() {
        val playfair = FontFamilyRef.Catalog(GoogleFontId("playfair-display"))
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val roboto = FontFamilyRef.Catalog(GoogleFontId("roboto"))
        val lato = FontFamilyRef.Catalog(GoogleFontId("lato"))

        val identity =
            IdentityIntent(
                typography =
                    TypographyIdentity(
                        structure = playfair,
                        candidates = listOf(inter, roboto, lato),
                    ),
            )
        val pair = resolve(BasisIntent(identity = identity))

        assertEquals(playfair, pair.report.fontAssignments.structure)
        assertEquals(inter, pair.report.fontAssignments.content)
        assertEquals(roboto, pair.report.fontAssignments.metadata)
        assertEquals(listOf(lato), pair.report.fontAssignments.unusedCandidates)

        val structureEntry = pair.report.entries.first { it.path == "typography.structure" }
        assertEquals(ReportStatus.Honored, structureEntry.status)
    }

    @Test
    fun singleCandidateReuseFillsUnpinnedLadders() {
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val identity = IdentityIntent(typography = TypographyIdentity(candidates = listOf(inter)))
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(inter, assignments.structure)
        assertEquals(inter, assignments.content)
        assertEquals(inter, assignments.metadata)
        assertTrue(assignments.unusedCandidates.isEmpty())

        val structureEntry = pair.report.entries.first { it.path == "typography.structure" }
        val contentEntry = pair.report.entries.first { it.path == "typography.content" }
        val metadataEntry = pair.report.entries.first { it.path == "typography.metadata" }

        assertEquals(ReportStatus.Modulated, structureEntry.status)
        assertEquals(ReportStatus.Modulated, contentEntry.status)
        assertEquals(ReportStatus.Modulated, metadataEntry.status)
        assertTrue(contentEntry.message.contains("Single candidate reused"))
        assertTrue(metadataEntry.message.contains("Single candidate reused"))
    }

    @Test
    fun singleCandidateWithPinReusesForRemainingLadders() {
        val playfair = FontFamilyRef.Catalog(GoogleFontId("playfair-display"))
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val identity =
            IdentityIntent(
                typography =
                    TypographyIdentity(
                        structure = playfair,
                        candidates = listOf(inter),
                    ),
            )
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(playfair, assignments.structure)
        assertEquals(inter, assignments.content)
        assertEquals(inter, assignments.metadata)
        assertTrue(assignments.unusedCandidates.isEmpty())

        val contentEntry = pair.report.entries.first { it.path == "typography.content" }
        val metadataEntry = pair.report.entries.first { it.path == "typography.metadata" }

        assertEquals(ReportStatus.Modulated, contentEntry.status)
        assertEquals(ReportStatus.Modulated, metadataEntry.status)
        assertTrue(metadataEntry.message.contains("Single candidate reused"))
    }

    @Test
    fun candidateScoringAssignsByAffinities() {
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val playfair = FontFamilyRef.Catalog(GoogleFontId("playfair-display"))
        val identity = IdentityIntent(typography = TypographyIdentity(candidates = listOf(inter, playfair)))
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(playfair, assignments.structure)
        assertEquals(inter, assignments.content)
        assertTrue(assignments.metadata is FontFamilyRef.Catalog)
        assertTrue(assignments.unusedCandidates.isEmpty())
    }

    @Test
    fun unusedCandidatesAreRecordedInReport() {
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val roboto = FontFamilyRef.Catalog(GoogleFontId("roboto"))
        val openSans = FontFamilyRef.Catalog(GoogleFontId("open-sans"))
        val lato = FontFamilyRef.Catalog(GoogleFontId("lato"))
        val identity =
            IdentityIntent(
                typography = TypographyIdentity(candidates = listOf(inter, roboto, openSans, lato)),
            )
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(inter, assignments.structure)
        assertEquals(roboto, assignments.content)
        assertEquals(openSans, assignments.metadata)
        assertEquals(listOf(lato), assignments.unusedCandidates)
    }

    @Test
    fun emptyIntentDerivesDefaultSansFallbacks() {
        val neutralPair = resolve(BasisIntent())
        val neutralAssignments = neutralPair.report.fontAssignments

        assertEquals(DefaultFontBias.TEXT, neutralAssignments.structure)
        assertEquals(DefaultFontBias.TEXT, neutralAssignments.content)
        assertEquals(DefaultFontBias.METADATA, neutralAssignments.metadata)
    }

    @Test
    fun dynamicCatalogDerivationRespondsToExpressiveness() {
        val expressivePair =
            resolve(
                BasisIntent(
                    design =
                        DesignIntent(
                            typography = TypographyFeel.Editorial,
                            radius = RadiusFeel.Rounded,
                        ),
                ),
            )
        val assignments = expressivePair.report.fontAssignments
        val structureRef = assignments.structure as FontFamilyRef.Catalog
        val structureEntry = GoogleFontCatalog.find(structureRef.id)
        assertNotNull(structureEntry)
        assertTrue(structureEntry.displayAffinity >= 0.70f)
        assertTrue(structureEntry.expressiveness >= 0.50f)

        val contentRef = assignments.content as FontFamilyRef.Catalog
        val contentEntry = GoogleFontCatalog.find(contentRef.id)
        assertNotNull(contentEntry)
        assertTrue(contentEntry.textAffinity >= 0.70f)
        assertTrue(!contentEntry.mono)

        val metaRef = assignments.metadata as FontFamilyRef.Catalog
        val metaEntry = GoogleFontCatalog.find(metaRef.id)
        assertNotNull(metaEntry)
        assertTrue(metaEntry.metaAffinity >= 0.65f)
    }

    @Test
    fun dynamicCatalogDerivationRespondsToRoundness() {
        val roundPair =
            resolve(
                BasisIntent(
                    design = DesignIntent(radius = RadiusFeel.Rounded),
                ),
            )
        val roundAssignments = roundPair.report.fontAssignments
        val roundStructure = GoogleFontCatalog.find((roundAssignments.structure as FontFamilyRef.Catalog).id)
        assertNotNull(roundStructure)
        assertTrue(
            roundStructure.roundness >= 0.80f,
            "Structure font must have high roundness, was ${roundStructure.roundness}",
        )

        val sharpPair =
            resolve(
                BasisIntent(
                    design = DesignIntent(radius = RadiusFeel.Sharp),
                ),
            )
        val sharpAssignments = sharpPair.report.fontAssignments
        val sharpStructure = GoogleFontCatalog.find((sharpAssignments.structure as FontFamilyRef.Catalog).id)
        assertNotNull(sharpStructure)
        assertTrue(
            sharpStructure.roundness <= 0.20f,
            "Structure font must have low roundness/sharpness, was ${sharpStructure.roundness}",
        )
    }

    @Test
    fun dynamicDerivationIsIdempotentAndReliable() {
        val intent =
            BasisIntent(
                design =
                    DesignIntent(
                        radius = RadiusFeel.Rounded,
                        typography = TypographyFeel.Editorial,
                    ),
            )
        val run1 = resolve(intent).report.fontAssignments
        val run2 = resolve(intent).report.fontAssignments
        val run3 = resolve(intent).report.fontAssignments

        assertEquals(run1.structure, run2.structure)
        assertEquals(run1.content, run2.content)
        assertEquals(run1.metadata, run2.metadata)

        assertEquals(run2.structure, run3.structure)
        assertEquals(run2.content, run3.content)
        assertEquals(run2.metadata, run3.metadata)
    }

    @Test
    fun anyCatalogFamilyCanBePinnedViaIdentity() {
        val pacifico = FontFamilyRef.Catalog(GoogleFontId("pacifico"))
        val mono = FontFamilyRef.Catalog(GoogleFontId("jetbrains-mono"))
        val merriweather = FontFamilyRef.Catalog(GoogleFontId("merriweather"))

        val identity =
            IdentityIntent(
                typography =
                    TypographyIdentity(
                        structure = pacifico,
                        content = merriweather,
                        metadata = mono,
                    ),
            )
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(pacifico, assignments.structure)
        assertEquals(merriweather, assignments.content)
        assertEquals(mono, assignments.metadata)

        val light = pair.light
        assertNotNull(light)
        assertEquals(pacifico, light.typography.structure.level1.family)
        assertEquals(merriweather, light.typography.content.level1.family)
        assertEquals(mono, light.typography.metadata.level1.family)
    }

    @Test
    fun anyCatalogFamilyCanBePinnedViaTypographyPatch() {
        val pacifico = FontFamilyRef.Catalog(GoogleFontId("pacifico"))
        val tokens =
            TokenOverrides.fromPaths(
                "typography.structure.level1" to OverrideValue.TypographyPatch(TypeRolePatch(family = pacifico)),
            )
        val pair = resolve(BasisIntent(control = ControlIntent(tokens = tokens)))

        val light = pair.light
        assertNotNull(light)
        assertEquals(pacifico, light.typography.structure.level1.family)
        assertEquals(DefaultFontBias.TEXT, light.typography.structure.level2.family)
    }

    @Test
    fun customFontKeysPreservedWithoutNetwork() {
        val customKey = CustomFontKey("corp-display-sans")
        val customRef = FontFamilyRef.Custom(customKey)
        val identity = IdentityIntent(typography = TypographyIdentity(structure = customRef))
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(customRef, assignments.structure)

        val light = pair.light
        assertNotNull(light)
        assertEquals(customRef, light.typography.structure.level1.family)
    }

    @Test
    fun dynamicDerivationRespondsToRestrainedTypography() {
        val restrainedPair =
            resolve(
                BasisIntent(
                    design = DesignIntent(typography = TypographyFeel.Restrained),
                ),
            )
        val restrainedAssignments = restrainedPair.report.fontAssignments
        val structureRef = restrainedAssignments.structure as FontFamilyRef.Catalog
        val structureEntry = GoogleFontCatalog.find(structureRef.id)
        assertNotNull(structureEntry)
        assertTrue(structureEntry.expressiveness <= 0.60f)

        val contentRef = restrainedAssignments.content as FontFamilyRef.Catalog
        val contentEntry = GoogleFontCatalog.find(contentRef.id)
        assertNotNull(contentEntry)
        assertTrue(contentEntry.textAffinity >= 0.70f)
        assertTrue(!contentEntry.mono)

        val compactPair =
            resolve(
                BasisIntent(
                    design = DesignIntent(density = DensityFeel.Compact),
                ),
            )
        val compactAssignments = compactPair.report.fontAssignments
        val metaRef = compactAssignments.metadata as FontFamilyRef.Catalog
        val metaEntry = GoogleFontCatalog.find(metaRef.id)
        assertNotNull(metaEntry)
        assertTrue(metaEntry.metaAffinity >= 0.65f)
    }

    @Test
    fun dynamicDerivationRespondsToArchetypePresets() {
        val minimalPair = resolve(BasisIntent(design = DesignIntent(typography = TypographyFeel.Restrained)))
        val minimalAssignments = minimalPair.report.fontAssignments
        val minimalStructure = GoogleFontCatalog.find((minimalAssignments.structure as FontFamilyRef.Catalog).id)
        assertNotNull(minimalStructure)
        assertTrue(minimalStructure.expressiveness <= 0.50f)

        val expressivePair = resolve(BasisIntent(design = DesignIntent(typography = TypographyFeel.Editorial)))
        val expressiveAssignments = expressivePair.report.fontAssignments
        val expressiveStructure = GoogleFontCatalog.find((expressiveAssignments.structure as FontFamilyRef.Catalog).id)
        assertNotNull(expressiveStructure)
        assertTrue(expressiveStructure.displayAffinity >= 0.70f)
        assertTrue(expressiveStructure.expressiveness >= 0.40f)

        val playfulPair = resolve(BasisIntent(design = DesignIntent(radius = RadiusFeel.Rounded)))
        val playfulAssignments = playfulPair.report.fontAssignments
        val playfulStructure = GoogleFontCatalog.find((playfulAssignments.structure as FontFamilyRef.Catalog).id)
        assertNotNull(playfulStructure)
        assertTrue(playfulStructure.roundness >= 0.70f)
    }

    @Test
    fun dynamicDerivationFillsGapsWhenSomeLaddersArePinned() {
        val playfair = FontFamilyRef.Catalog(GoogleFontId("playfair-display"))
        val intent =
            BasisIntent(
                identity = IdentityIntent(typography = TypographyIdentity(structure = playfair)),
                design = DesignIntent(radius = RadiusFeel.Rounded),
            )
        val pair = resolve(intent)
        val assignments = pair.report.fontAssignments

        assertEquals(playfair, assignments.structure)

        val contentRef = assignments.content as FontFamilyRef.Catalog
        val contentEntry = GoogleFontCatalog.find(contentRef.id)
        assertNotNull(contentEntry)
        assertTrue(contentEntry.roundness >= 0.80f)

        val structureEntry = pair.report.entries.first { it.path == "typography.structure" }
        assertEquals(ReportStatus.Honored, structureEntry.status)

        val contentEntryReport = pair.report.entries.first { it.path == "typography.content" }
        assertEquals(ReportStatus.Absent, contentEntryReport.status)
        assertTrue(contentEntryReport.message.contains("derived dynamically from catalog based on intent"))
    }

    @Test
    fun dynamicDerivationFillsGapsWhenTwoCandidatesProvidedForThreeLadders() {
        val playfair = FontFamilyRef.Catalog(GoogleFontId("playfair-display"))
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val intent =
            BasisIntent(
                identity = IdentityIntent(typography = TypographyIdentity(candidates = listOf(inter, playfair))),
                design = DesignIntent(typography = TypographyFeel.Editorial, radius = RadiusFeel.Rounded),
            )
        val pair = resolve(intent)
        val assignments = pair.report.fontAssignments

        assertEquals(playfair, assignments.structure)
        assertEquals(inter, assignments.content)

        val metaRef = assignments.metadata as FontFamilyRef.Catalog
        val metaEntry = GoogleFontCatalog.find(metaRef.id)
        assertNotNull(metaEntry)
        assertTrue(metaEntry.metaAffinity >= 0.65f)

        val metadataEntryReport = pair.report.entries.first { it.path == "typography.metadata" }
        assertEquals(ReportStatus.Absent, metadataEntryReport.status)
        assertTrue(metadataEntryReport.message.contains("derived dynamically from catalog based on intent"))
    }

    @Test
    fun dynamicDerivationWithPolarExtremeKnobs() {
        val maxRoundedPair =
            resolve(
                BasisIntent(
                    design =
                        DesignIntent(
                            radius = RadiusFeel.Rounded,
                            typography = TypographyFeel.Editorial,
                        ),
                ),
            )
        val maxRoundedStructure =
            GoogleFontCatalog.find(
                (maxRoundedPair.report.fontAssignments.structure as FontFamilyRef.Catalog).id,
            )
        assertNotNull(maxRoundedStructure)
        assertTrue(maxRoundedStructure.roundness >= 0.80f)

        val maxSharpPair =
            resolve(
                BasisIntent(
                    design =
                        DesignIntent(
                            radius = RadiusFeel.Sharp,
                            typography = TypographyFeel.Restrained,
                        ),
                ),
            )
        val maxSharpStructure =
            GoogleFontCatalog.find(
                (maxSharpPair.report.fontAssignments.structure as FontFamilyRef.Catalog).id,
            )
        assertNotNull(maxSharpStructure)
        assertTrue(maxSharpStructure.roundness <= 0.20f)
        assertTrue(maxSharpStructure.expressiveness <= 0.40f)
    }

    @Test
    fun dynamicDerivationWithBrandAndRestrainedDesign() {
        val blendedIntent =
            BasisIntent(
                identity =
                    IdentityIntent(
                        brandColor = io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex("#003366"),
                    ),
                design = DesignIntent(typography = TypographyFeel.Restrained),
            )
        val pair = resolve(blendedIntent)
        val assignments = pair.report.fontAssignments

        val structureRef = assignments.structure as FontFamilyRef.Catalog
        val structureEntry = GoogleFontCatalog.find(structureRef.id)
        assertNotNull(structureEntry)
        assertTrue(structureEntry.expressiveness <= 0.50f)

        val contentRef = assignments.content as FontFamilyRef.Catalog
        val contentEntry = GoogleFontCatalog.find(contentRef.id)
        assertNotNull(contentEntry)
        assertTrue(contentEntry.textAffinity >= 0.70f)
    }

    @Test
    fun categoryFromCodeDecodesAllSupportedCodes() {
        assertEquals(
            GoogleFontsCategory.SansSerif,
            FontCatalogReader.categoryFromCode(FontCatalogReader.CATEGORY_CODE_SANS_SERIF),
        )
        assertEquals(
            GoogleFontsCategory.Serif,
            FontCatalogReader.categoryFromCode(FontCatalogReader.CATEGORY_CODE_SERIF),
        )
        assertEquals(
            GoogleFontsCategory.Display,
            FontCatalogReader.categoryFromCode(FontCatalogReader.CATEGORY_CODE_DISPLAY),
        )
        assertEquals(
            GoogleFontsCategory.Handwriting,
            FontCatalogReader.categoryFromCode(FontCatalogReader.CATEGORY_CODE_HANDWRITING),
        )
        assertEquals(
            GoogleFontsCategory.Monospace,
            FontCatalogReader.categoryFromCode(FontCatalogReader.CATEGORY_CODE_MONOSPACE),
        )

        assertFailsWith<IllegalStateException> {
            FontCatalogReader.categoryFromCode(99)
        }
    }

    @Test
    fun weightsCountIsValidOnAllEntries() {
        for (entry in GoogleFontCatalog.all) {
            assertTrue(entry.weightsCount >= 1, "Entry ${entry.id.value} must have at least 1 weight")
        }
    }

    @Test
    fun goldenDynamicDerivationStabilityAcrossArchetypes() {
        // Default / neutral archetype
        val defaultPair = resolve(BasisIntent())
        val defaultAssignments = defaultPair.report.fontAssignments
        assertEquals("inter", (defaultAssignments.structure as FontFamilyRef.Catalog).id.value)
        assertEquals("inter", (defaultAssignments.content as FontFamilyRef.Catalog).id.value)
        assertEquals("inter", (defaultAssignments.metadata as FontFamilyRef.Catalog).id.value)

        // Expressive / playful design feels
        val expressivePair =
            resolve(
                BasisIntent(
                    design =
                        DesignIntent(
                            radius = RadiusFeel.Rounded,
                            typography = TypographyFeel.Editorial,
                        ),
                ),
            )
        val exprAssignments = expressivePair.report.fontAssignments
        assertEquals("doto", (exprAssignments.structure as FontFamilyRef.Catalog).id.value)

        // Compact density derives a metadata family from the catalog
        val compactPair =
            resolve(
                BasisIntent(
                    design = DesignIntent(density = DensityFeel.Compact),
                ),
            )
        val compactAssignments = compactPair.report.fontAssignments
        val metaEntry = GoogleFontCatalog.find((compactAssignments.metadata as FontFamilyRef.Catalog).id)
        assertNotNull(metaEntry)
        assertTrue(metaEntry.metaAffinity >= 0.65f, "Compact density should derive a strong metadata family")
    }

    @Test
    fun opticalCompensationAndScaleFloorsAreEnforced() {
        val intent =
            BasisIntent(
                design =
                    DesignIntent(
                        radius = RadiusFeel.Rounded,
                        typography = TypographyFeel.Editorial,
                    ),
            )
        val pair = resolve(intent)

        val dotoEntry = GoogleFontCatalog.find(GoogleFontId("doto"))
        assertNotNull(dotoEntry)
        assertEquals(200, dotoEntry.lightModeWeightBias)
        assertEquals(18.0f, dotoEntry.minOpticalSizeDp)

        val lightTheme = pair.light
        val darkTheme = pair.dark
        assertNotNull(lightTheme)
        assertNotNull(darkTheme)

        val lightStructure = lightTheme.typography.structure
        val darkStructure = darkTheme.typography.structure

        // Light mode should compensate weight for low optical density
        val lightWeight = lightStructure.level3.weight.weight
        val darkWeight = darkStructure.level3.weight.weight
        assertTrue(
            lightWeight > darkWeight,
            "Light mode weight ($lightWeight) should be heavier than dark mode ($darkWeight) for dot matrix font",
        )
        assertEquals(dotoEntry.lightModeWeightBias, lightWeight - darkWeight)

        // Level 6 size should be raised to the optical size floor (18dp for Doto)
        val lightLevel6Size = lightStructure.level6.size.value
        val darkLevel6Size = darkStructure.level6.size.value
        assertEquals(18.0f, lightLevel6Size)
        assertEquals(18.0f, darkLevel6Size)
    }

    @Test
    fun brandColorOnlyIntentTriggersDynamicDerivation() {
        val intent =
            BasisIntent(
                identity =
                    IdentityIntent(
                        brandColor = io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex("#3366cc"),
                    ),
            )
        val pair = resolve(intent)
        val structureEntry = pair.report.entries.first { it.path == "typography.structure" }
        assertTrue(structureEntry.message.contains("derived dynamically from catalog"))
    }

    @Test
    fun typographyCandidateOnlyIntentTriggersDynamicDerivation() {
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val intent =
            BasisIntent(
                identity =
                    IdentityIntent(
                        typography = TypographyIdentity(candidates = listOf(inter)),
                    ),
            )
        val pair = resolve(intent)
        // Single candidate assigns to all 3 ladders, verify candidate assignment occurs
        val assignments = pair.report.fontAssignments
        assertEquals(inter, assignments.structure)
    }

    @Test
    fun contentLadderDerivationExcludesSubFloorOpticalDensityFonts() {
        val intent =
            BasisIntent(
                design =
                    DesignIntent(
                        radius = RadiusFeel.Rounded,
                        typography = TypographyFeel.Editorial,
                    ),
            )
        val pair = resolve(intent)
        val contentCatalogId = (pair.report.fontAssignments.content as FontFamilyRef.Catalog).id
        val contentEntry = GoogleFontCatalog.find(contentCatalogId)
        assertNotNull(contentEntry)
        assertTrue(
            contentEntry.opticalDensity >= 0.35f,
            "Derived content font optical density must be >= 0.35f, was ${contentEntry.opticalDensity}",
        )
    }

    @Test
    fun displayFontCandidatesNeverAssignedToContentLadder() {
        val displayEntry = GoogleFontCatalog.byCategory(GoogleFontsCategory.Display).first()
        val displayRef = FontFamilyRef.Catalog(displayEntry.id)
        val identity = IdentityIntent(typography = TypographyIdentity(candidates = listOf(displayRef)))
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(displayRef, assignments.structure)
        assertTrue(assignments.content != displayRef, "Display font must never be assigned to content ladder")
    }

    @Test
    fun tabularMetadataPrefersMonospaceMetadataFamily() {
        val intent =
            BasisIntent(
                identity = IdentityIntent(typography = TypographyIdentity(tabularMetadata = true)),
                design = DesignIntent(),
            )

        val pair = resolve(intent)
        val metadataRef = pair.report.fontAssignments.metadata as FontFamilyRef.Catalog
        val entry = GoogleFontCatalog.find(metadataRef.id)

        assertNotNull(entry)
        assertTrue(entry.mono, "tabular metadata must derive a monospace family, was ${entry.familyName}")
    }

    private companion object {
        private const val EXPECTED_CATALOG_COUNT: Int = 749
    }
}
