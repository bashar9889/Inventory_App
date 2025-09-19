package com.ieeeconcordia.quickinv.services.database.models

import com.google.firebase.Timestamp
import java.util.Date

class Component private constructor(
    val id: String? = null,
    val coverImage: Media? = null,

    val fields: Map<String, Any> = mapOf(),
    val partNumber: String = "",
    val price: Float = 0.0f,
    val quantity: Int = 0,
    val location: String = "",
    val description: String = "",
    val datasheet: String = "",

    val nfcTag: String? = null,
    val lastUpdate: Date? = null
) {
    companion object Factory {
        /**
         * Creates a component from its fields. To be used when creating a new component from scratch.
         * @param coverImage The component's cover image.
         * @param fields The component's description fields.
         * @param partNumber The component's part number.
         * @param price The component's current price.
         * @param quantity The component's stocked quantity.
         * @param location The component's location.
         * @param description The component's description.
         * @param datasheet The component's datasheet url.
         * @param nfcTag The component's nfc tag.
         * @return The component.
         */
        fun create(
            coverImage: Media? = null,
            fields: Map<String, Any>,
            partNumber: String,
            price: Float,
            quantity: Int,
            location: String,
            description: String,
            datasheet: String,
            nfcTag: String
        ): Component = Component(
            coverImage = coverImage,

            fields = fields,
            partNumber = partNumber,
            price = price,
            quantity = quantity,
            location = location,
            description = description,
            datasheet = datasheet,

            nfcTag = nfcTag,
        )

        /**
         * Creates a component from its fields. To be used when creating a new component from another one (or used internally when updating a component).
         * @param coverImage The component's cover image.
         * @param fields The component's description fields.
         * @param partNumber The component's part number.
         * @param price The component's current price.
         * @param quantity The component's stocked quantity.
         * @param location The component's location.
         * @param description The component's description.
         * @param datasheet The component's datasheet url.
         * @param nfcTag The component's nfc tag.
         * @param component Component to get values from if fields are not provided. If not provided & fields are not provided, will give default values.
         * @return The component.
         */
        fun create(
            coverImage: Media? = null,
            fields: Map<String, Any>? = null,
            partNumber: String? = null,
            price: Float? = null,
            quantity: Int? = null,
            location: String? = null,
            description: String? = null,
            datasheet: String? = null,
            nfcTag: String? = null,
            component: Component
        ): Component = Component(
            coverImage = coverImage ?: component.coverImage,

            fields = fields ?: component.fields,
            partNumber = partNumber ?: component.partNumber,
            price = price ?: component.price,
            quantity = quantity ?: component.quantity,
            location = location ?: component.location,
            description = description ?: component.description,
            datasheet = datasheet ?: component.datasheet,

            nfcTag = nfcTag ?: component.nfcTag,
        )

        /**
         * Creates a component from another component, along with an ID, a new category & cover image. To be used when returning inserted data into the database.
         * @param id The component's ID.
         * @param component The component.
         * @return The component.
         */
        fun create(id: String, coverImage: Media?, component: Component): Component = Component(
            id = id,
            coverImage = coverImage,

            fields = component.fields.toMap(),
            partNumber = component.partNumber,
            price = component.price,
            quantity = component.quantity,
            location = component.location,
            description = component.description,
            datasheet = component.datasheet,
            nfcTag = component.nfcTag,
            lastUpdate = component.lastUpdate,
        )

        /**
         * Creates a component from a map. To be used when retrieving data from the database.
         * @param id The component's ID.
         * @param coverImage The component's cover image.
         * @param map The map containing the component's data.
         * @return The component.
         */
        @Suppress("UNCHECKED_CAST")
        fun create(
            id: String,
            coverImage: Media? = null,
            map: Map<String, Any>
        ): Component = Component(
            id = id,
            coverImage = coverImage,

            fields = map[Component::fields.name] as Map<String, Any>,
            partNumber = map[Component::partNumber.name] as String,
            price = (map[Component::price.name] as Number).toFloat(),
            quantity = (map[Component::quantity.name] as Number).toInt(),
            location = map[Component::location.name] as String,
            description = map[Component::description.name] as String,
            datasheet = map[Component::datasheet.name] as String,
            nfcTag = map[Component::nfcTag.name] as String?,
            lastUpdate = (map[Component::lastUpdate.name] as Timestamp).toDate(),
        )
    }

    /**
     * Returns a map of the component's fields and their values. To be used when inserting data into the database.
     * @param coverImageId The component's cover image ID.
     * @return The map of the component's fields and their values.
     */
    fun toMapWith(coverImageId: String?): Map<String, Any?> = mapOf(
        Component::coverImage.name to coverImageId,

        Component::fields.name to fields,
        Component::partNumber.name to partNumber,
        Component::price.name to price,
        Component::quantity.name to quantity,
        Component::location.name to location,
        Component::description.name to description,
        Component::datasheet.name to datasheet,
        Component::lastUpdate.name to (lastUpdate ?: Date()),
        Component::nfcTag.name to nfcTag,
    )

    override fun toString(): String {
        return "Component(id=$id, coverImage=$coverImage, fields=$fields, partNumber='$partNumber', price=$price, quantity=$quantity, location='$location', description='$description', datasheet='$datasheet', lastUpdate=$lastUpdate)"
    }
}