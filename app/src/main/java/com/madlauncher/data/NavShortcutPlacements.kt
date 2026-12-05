package com.madlauncher.data

enum class NavShortcutPlacement {
    NAV_LEFT,
    NAV_RIGHT,
    SHADE,
    OFF,
    ;

    val isNavBar: Boolean get() = this == NAV_LEFT || this == NAV_RIGHT

    val isActive: Boolean get() = this != OFF
}

/**
 * Up to two shortcuts on the nav bar. A third seat can sit in the status shade.
 * Moving into an occupied seat swaps occupants. Each seat keeps its shortcut action.
 */
object NavShortcutPlacements {
    private val chairOrder = listOf(
        NavShortcutPlacement.NAV_LEFT,
        NavShortcutPlacement.NAV_RIGHT,
        NavShortcutPlacement.SHADE,
    )

    fun toMap(slots: List<NavShortcutSlot>): Map<NavShortcutKind, NavShortcutSlot> {
        val map = NavShortcutKind.entries.associateWith { kind ->
            NavShortcutSlot(kind, NavShortcutPlacement.OFF)
        }.toMutableMap()
        slots.forEach { map[it.kind] = it }
        return map
    }

    fun fromMap(map: Map<NavShortcutKind, NavShortcutSlot>): List<NavShortcutSlot> =
        map.values.filter { it.placement.isActive }

    fun placementOf(slots: List<NavShortcutSlot>, kind: NavShortcutKind): NavShortcutPlacement =
        slots.firstOrNull { it.kind == kind }?.placement ?: NavShortcutPlacement.OFF

    fun navSlots(slots: List<NavShortcutSlot>): List<NavShortcutSlot> =
        slots.filter { it.placement.isNavBar }

    fun shadeSlots(slots: List<NavShortcutSlot>): List<NavShortcutSlot> =
        slots.filter { it.placement == NavShortcutPlacement.SHADE }

    fun setEnabled(slots: List<NavShortcutSlot>, kind: NavShortcutKind, enabled: Boolean): List<NavShortcutSlot> {
        if (!enabled) {
            val map = toMap(slots).toMutableMap()
            map[kind] = map.getValue(kind).copy(placement = NavShortcutPlacement.OFF)
            return normalize(fromMap(map))
        }
        if (placementOf(slots, kind).isActive) return normalize(slots)
        val map = toMap(slots).toMutableMap()
        val seat = chairOrder.firstOrNull { chair ->
            map.none { (k, slot) -> k != kind && slot.placement == chair }
        } ?: NavShortcutPlacement.SHADE
        return normalize(occupyChair(map, kind, seat))
    }

    /** Cycle: Nav left → Nav right → Status shade → Off. Swaps when the next seat is taken. */
    fun cycleChair(slots: List<NavShortcutSlot>, kind: NavShortcutKind): List<NavShortcutSlot> {
        val map = toMap(slots).toMutableMap()
        val current = map[kind]?.placement ?: NavShortcutPlacement.OFF
        if (!current.isActive) return normalize(setEnabled(slots, kind, true))
        val idx = chairOrder.indexOf(current)
        if (idx < 0 || idx >= chairOrder.lastIndex) {
            map[kind] = map.getValue(kind).copy(placement = NavShortcutPlacement.OFF)
            return normalize(fromMap(map))
        }
        return normalize(occupyChair(map, kind, chairOrder[idx + 1]))
    }

    fun normalize(slots: List<NavShortcutSlot>): List<NavShortcutSlot> {
        val map = toMap(slots).toMutableMap()
        chairOrder.forEach { chair ->
            val occupants = map.filter { it.value.placement == chair }.keys.toList()
            if (occupants.size <= 1) return@forEach
            occupants.drop(1).forEach { bumped ->
                val fallback = chairOrder.firstOrNull { seat ->
                    seat != chair && map.none { (k, slot) -> k != bumped && slot.placement == seat }
                } ?: NavShortcutPlacement.OFF
                map[bumped] = map.getValue(bumped).copy(placement = fallback)
            }
        }
        val navCount = map.count { it.value.placement.isNavBar }
        if (navCount > 2) {
            map.filter { it.value.placement.isNavBar }
                .keys
                .drop(2)
                .forEach { kind ->
                    val fallback = chairOrder.firstOrNull { seat ->
                        map.none { (k, slot) -> k != kind && slot.placement == seat }
                    } ?: NavShortcutPlacement.OFF
                    map[kind] = map.getValue(kind).copy(placement = fallback)
                }
        }
        return fromMap(map)
    }

    private fun occupyChair(
        map: MutableMap<NavShortcutKind, NavShortcutSlot>,
        kind: NavShortcutKind,
        seat: NavShortcutPlacement,
    ): List<NavShortcutSlot> {
        if (!seat.isActive) {
            map[kind] = map.getValue(kind).copy(placement = NavShortcutPlacement.OFF)
            return fromMap(map)
        }
        val previous = map[kind]?.placement ?: NavShortcutPlacement.OFF
        val occupant = map.entries.firstOrNull { it.key != kind && it.value.placement == seat }?.key
        map[kind] = map.getValue(kind).copy(placement = seat)
        if (occupant != null) {
            val next = when {
                previous.isActive -> previous
                else -> {
                    chairOrder.firstOrNull { chair ->
                        map.none { (k, slot) -> k != occupant && slot.placement == chair }
                    } ?: NavShortcutPlacement.OFF
                }
            }
            map[occupant] = map.getValue(occupant).copy(placement = next)
        }
        return fromMap(map)
    }
}
