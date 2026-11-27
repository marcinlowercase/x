package marcinlowercase.x.model

import kotlinx.serialization.Serializable

enum class LauncherThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Follow Device"),
    BLACK("black", "Black"),
    WHITE("white", "White"),
    MATERIAL("material", "Material")
}

@Serializable
data class PlanetNode(
    val componentKey: String,
    val worldX: Float,
    val worldY: Float,
    val scale: Float = 1.0f
)

@Serializable
data class GalaxyArea(
    val id: String,
    val name: String,
    val worldX: Float,
    val worldY: Float,
    val zoom: Float = 1.0f
)

@Serializable
data class GalaxyStateConfig(
    val planets: List<PlanetNode> = emptyList(),
    val areas: List<GalaxyArea> = emptyList(),
    val homeComponentKey: String? = null
)

data class BrowserDesign(
    val sharpMode: Int,
    val currentCornerRadius: Float,
    val hardwareCornerRadius: Float,
    val padding: Float,
    val isMaterialYou: Boolean,
    val highlightColor: Int
)