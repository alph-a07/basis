package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchGradient
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import kotlinx.serialization.Serializable

/**
 * Wrapper for values that override a token in a [ResolvedTheme] tree via the [TokenOverrides.paths] map.
 */
@Serializable
public sealed interface OverrideValue {

    /**
     * Mode-scoped color token replacement in any intake color space.
     *
     * The [ColorSpec] is converted to OKLCH and gamut-mapped during application; malformed
     * specs are rejected with a report entry and leave the token unchanged.
     *
     * @property value Replacement color, scoped to one or both generated modes.
     */
    @Serializable
    public data class Color(public val value: OverrideMode<ColorSpec>) : OverrideValue {

        /**
         * Builds a replacement applied to every generated mode.
         *
         * @param value Replacement color shared by both modes.
         */
        public constructor(value: ColorSpec) : this(OverrideMode.Both(value))

        /**
         * Builds a replacement applied to every generated mode.
         *
         * @param value Replacement color shared by both modes.
         */
        public constructor(value: Oklch) : this(OverrideMode.Both<ColorSpec>(value))
    }

    /**
     * Mode-scoped OKLCH gradient token replacement for the `color.gradient.brand` and
     * `color.gradient.surface` paths.
     *
     * @property value Replacement gradient, scoped to one or both generated modes.
     */
    @Serializable
    public data class Gradient(public val value: OverrideMode<OklchGradient>) : OverrideValue {

        /**
         * Builds a replacement applied to every generated mode.
         *
         * @param value Replacement gradient shared by both modes.
         */
        public constructor(value: OklchGradient) : this(OverrideMode.Both(value))
    }

    /**
     * dp-valued token replacement for spacing, radius, and size paths.
     *
     * @property value Replacement magnitude.
     */
    @Serializable
    public data class Dp(public val value: DpValue) : OverrideValue

    /**
     * Unit-float token replacement for alpha-style token paths.
     *
     * Prepared for float-valued token families; paths without a float consumer report the
     * override as rejected until a consuming family exists.
     *
     * @property value Replacement magnitude, scoped to one or both generated modes.
     */
    @Serializable
    public data class Float(public val value: OverrideMode<kotlin.Float>) : OverrideValue {

        /**
         * Builds a replacement applied to every generated mode.
         *
         * @param value Replacement magnitude shared by both modes.
         */
        public constructor(value: kotlin.Float) : this(OverrideMode.Both(value))
    }

    /**
     * Whole-role typography replacement (full composite).
     *
     * @property value Replacement composite.
     */
    @Serializable
    public data class Typography(public val value: TypeRole) : OverrideValue

    /**
     * Partial typography role replacement (patch).
     *
     * @property value Replacement patch.
     */
    @Serializable
    public data class TypographyPatch(public val value: TypeRolePatch) : OverrideValue

    /**
     * Motion purpose replacement (full spec).
     *
     * @property value Replacement timing spec.
     */
    @Serializable
    public data class Motion(public val value: MotionSpec) : OverrideValue

    /**
     * Partial motion purpose replacement (patch).
     *
     * @property value Replacement timing patch.
     */
    @Serializable
    public data class MotionPatch(public val value: MotionSpecPatch) : OverrideValue

    /**
     * Mode-scoped depth level replacement (full spec).
     *
     * @property value Replacement elevation spec, scoped to one or both generated modes.
     */
    @Serializable
    public data class Depth(public val value: OverrideMode<DepthSpec>) : OverrideValue {

        /**
         * Builds a replacement applied to every generated mode.
         *
         * @param value Replacement elevation spec shared by both modes.
         */
        public constructor(value: DepthSpec) : this(OverrideMode.Both(value))
    }

    /**
     * Partial depth level replacement (patch).
     *
     * @property value Replacement elevation patch.
     */
    @Serializable
    public data class DepthPatch(public val value: DepthSpecPatch) : OverrideValue
}
