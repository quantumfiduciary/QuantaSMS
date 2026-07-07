package org.quanta.messages.ui.theme

enum class ToolbarStyle(val id: String) {
    MATCH_THEME("theme"),
    SOLID_PRIMARY("solid"),
    TRANSPARENT("transparent"),
    SURFACE("surface");

    companion object {
        fun fromId(id: String): ToolbarStyle = entries.find { it.id == id } ?: MATCH_THEME
    }
}
