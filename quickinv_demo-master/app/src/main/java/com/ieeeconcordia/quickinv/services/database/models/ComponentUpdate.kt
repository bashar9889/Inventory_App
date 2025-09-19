package com.ieeeconcordia.quickinv.services.database.models

import com.google.firebase.Timestamp
import java.util.Date

class ComponentUpdate private constructor(
    var id: String? = null,

    val component: Component? = null,

    val time: Date? = null,
    val oldFields: Map<String, Any?>
)  {
    companion object Factory {
        /**
         * Creates a component update from two components. To be used when a component is updated and when a component update is created.
         * The old component's category, lastUpdate or ID fields should not be null. The new component's lastUpdate field should be null (i.e. it has not been uploaded to the database).
         * @param oldComponent The old component.
         * @param newComponent The new component.
         * @return The component update, or null if any of the components are invalid.
         */
        @Suppress("UNCHECKED_CAST")
        fun create(oldComponent: Component, newComponent: Component): ComponentUpdate? {
            val updatedFields = mutableMapOf<String, Any?>()

            if (oldComponent.id == null || newComponent.id != null)
                return null

            // check all of the properties (except the references) of the component and compare them to the old component
            // if they are different, add them to the oldFields map

            if (oldComponent.coverImage?.hash != newComponent.coverImage?.hash) { //if it's the same hash, the ID is guaranteed to be the same when uploaded
                updatedFields[Component::coverImage.name] = oldComponent.coverImage?.id
            }
            if (oldComponent.partNumber != newComponent.partNumber) {
                updatedFields[Component::partNumber.name] = oldComponent.partNumber
            }
            if (oldComponent.price != newComponent.price) {
                updatedFields[Component::price.name] = oldComponent.price
            }
            if (oldComponent.quantity != newComponent.quantity) {
                updatedFields[Component::quantity.name] = oldComponent.quantity
            }
            if (oldComponent.location != newComponent.location) {
                updatedFields[Component::location.name] = oldComponent.location
            }
            if (oldComponent.description != newComponent.description) {
                updatedFields[Component::description.name] = oldComponent.description
            }
            if (oldComponent.datasheet != newComponent.datasheet) {
                updatedFields[Component::datasheet.name] = oldComponent.datasheet
            }

            if (oldComponent.fields != newComponent.fields) {
                // if the old component has the field but the value is different (or if null, if it didn't exist before), add it to the oldFields map
                for (newField in newComponent.fields) {
                    if (oldComponent.fields[newField.key] != newField.value) {
                        // if the "fields" field doesn't exist in the oldFields map, add it
                        if (updatedFields[Component::fields.name] == null) {
                            updatedFields[Component::fields.name] = mutableMapOf<String, Any?>()
                        }

                        // add the subfield to the oldFields map
                        (updatedFields[Component::fields.name] as MutableMap<String, Any?>)[newField.key] =
                            oldComponent.fields[newField.key]
                    }
                }

                // if the old component has more fields than the new component, add them to the oldFields map
                if (oldComponent.fields.size > newComponent.fields.size) {
                    for (oldField in oldComponent.fields) {
                        if (newComponent.fields[oldField.key] == null) {
                            // if the "fields" field doesn't exist in the oldFields map, add it
                            if (updatedFields[Component::fields.name] == null) {
                                updatedFields[Component::fields.name] = mutableMapOf<String, Any?>()
                            }

                            // add the subfield to the oldFields map
                            (updatedFields[Component::fields.name] as MutableMap<String, Any?>)[oldField.key] =
                                oldField.value
                        }
                    }
                }
            }

            return ComponentUpdate(component = newComponent, oldFields = updatedFields)
        }

        /**
         * Creates a component update from another component update, along with an ID. To be used when returning inserted data into the database.
         * @param id The component update's ID.
         * @param component The component update's component.
         * @param componentUpdate The component update to copy.
         * @return The component update.
         */
        fun create(id: String, component: Component?, componentUpdate: ComponentUpdate) = ComponentUpdate(
            id = id,
            component = component ?: componentUpdate.component,

            time = componentUpdate.time,
            oldFields = componentUpdate.oldFields
        )

        /**
         * Creates a component update from a map. To be used when returning data from the database.
         * @param id The component update's ID.
         * @param map The map containing the component update's fields.
         * @return The component update.
         */
        @Suppress("UNCHECKED_CAST")
        fun create(id: String, component: Component, map: Map<String, Any>): ComponentUpdate = ComponentUpdate(
            id = id,
            component = component,

            time = (map[ComponentUpdate::time.name] as Timestamp).toDate(),
            oldFields = map[ComponentUpdate::oldFields.name] as Map<String, Any?>
        )
    }

    /**
     * Returns a map of the component update's fields.
     * @param componentId The component update's component's ID.
     * @return The map of the component update's fields.
     */
    fun toMapWith(componentId: String? = null): Map<String, Any?> = mapOf(
        ComponentUpdate::component.name to (componentId ?: component?.id),
        ComponentUpdate::time.name to (time ?: Date()),
        ComponentUpdate::oldFields.name to oldFields,
    )

    override fun toString(): String {
        return "ComponentUpdate(id=$id, component=$component, time=$time, oldFields=$oldFields)"
    }
}