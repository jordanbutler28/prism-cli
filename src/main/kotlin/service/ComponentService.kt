package service

import model.Component
import persistence.Serializer

class ComponentService(
    serializerType: Serializer,
    ) {
    private var serializer: Serializer = serializerType
    private var components = ArrayList<Component>()
    private var lastId = 0

    private fun getId(): Int = ++lastId

    fun addComponent(component: Component) {
        component.id = getId()
        components.add(component)
    }

    fun getComponents(): List<Component> = components

    fun updateComponent(
        id: Int,
        updated: Component,
    ): Boolean {
        val index = components.indexOfFirst { it.id == id }
        if (index != -1) {
            val oldComponent = components[index]
            updated.id = id
            components[index] = updated
            return true
        }
        return false
    }

    fun deleteComponent(id: Int): Boolean = components.removeIf { it.id == id }

    /**
     * Searches stored components whose [Component.name] contains [nameQuery].
     *
     * @param nameQuery substring to match against component names (case-insensitive).
     * @return list of matching [Component] instances.
     */
    fun searchComponentsByName(nameQuery: String): List<Component> {
        val trimmed = nameQuery.trim()
        if (trimmed.isEmpty()) return components.toList()
        return components.filter { it.name.contains(trimmed, ignoreCase = true) }
    }

    /**
     * Filters stored components matching [categoryName] (display label or enum name).
     *
     * @param categoryName component category display label or name (case-insensitive).
     * @return list of matching [Component] instances.
     */
    fun getComponentsByCategory(categoryName: String): List<Component> {
        val enumCategory = categoryName.trim()
        return components.filter {
            it.category.display.equals(enumCategory, ignoreCase = true) ||
                it.category.name.equals(enumCategory, ignoreCase = true)
        }
    }

    /**
     * Filters stored components matching [stateName] (display label or enum name).
     *
     * @param stateName component state display label or name (case-insensitive).
     * @return list of matching [Component] instances.
     */
    fun getComponentsByState(stateName: String): List<Component> {
        val enumState = stateName.trim()
        return components.filter {
            it.state.display.equals(enumState, ignoreCase = true) ||
                it.state.name.equals(enumState, ignoreCase = true)
        }
    }

    fun load() {
        val array = serializer.read(Array<Component>::class.java)
        components = array.toCollection(ArrayList())
        lastId = components.maxOfOrNull { it.id } ?: 0
    }

    fun store() {
        serializer.write(components)
    }
}
