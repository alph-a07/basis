package io.github.alph_a07.basis.components.screenshot

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Visual annotation style for a component anatomy part.
 */
public enum class AnatomyPartType {
    /** Containerized rounded bounding box. */
    Box,

    /** Directional leader pointer arrow pointing to a perimeter or feature anchor. */
    Arrow,
}

/**
 * Cardinal direction for directional pointer arrows.
 */
public enum class ArrowDirection {
    /** Arrow points upwards to the target. */
    Top,

    /** Arrow points downwards to the target. */
    Bottom,

    /** Arrow points leftwards to the target. */
    Left,

    /** Arrow points rightwards to the target. */
    Right,
}

/**
 * Declarative specification for an anatomical component part to be captured and annotated.
 *
 * @property id Unique identifier matching bounds key in anatomy.json.
 * @property name Human-readable display name of the part.
 * @property description KDoc description explaining role and semantics.
 * @property optional Whether this part is optional in the composable API.
 * @property param Case-sensitive Kotlin composable parameter name mapped to this part.
 * @property type Visual presentation style (Box or Arrow).
 * @property tag Semantics testTag of the target or anchor composable.
 * @property cornerRadiusDp Corner radius for Box annotations in dp.
 * @property arrowDirection Direction of the arrow relative to the anchor node.
 * @property arrowTargetOffsetDp Offset of the arrow target point relative to the anchor node boundary in dp.
 * @property arrowBadgeOffsetDp Distance between the arrow target point and badge pin in dp.
 */
public data class AnatomyPartSpec(
    val id: String,
    val name: String,
    val description: String,
    val optional: Boolean = false,
    val param: String? = null,
    val type: AnatomyPartType = AnatomyPartType.Box,
    val tag: String,
    val cornerRadiusDp: Dp = 0.dp,
    val arrowDirection: ArrowDirection = ArrowDirection.Right,
    val arrowTargetOffsetDp: Dp = 0.dp,
    val arrowBadgeOffsetDp: Dp = 18.dp,
)
