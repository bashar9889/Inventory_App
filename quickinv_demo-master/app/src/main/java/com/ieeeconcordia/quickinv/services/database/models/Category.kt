package com.ieeeconcordia.quickinv.services.database.models

class Category private constructor(
    val id: String? = null,
    val coverImage: Media? = null,

    val name: String = "",
    val type: CategoryType = CategoryType.None,
    val lowQuantityThreshold: Int = 0,
    val fields: Map<String, String> = mapOf(),
) {
    companion object Factory {
        /**
         * Creates a category from its fields. To be used when creating a new category.
         * @param name The category's name.
         * @param coverImage The category's cover image.
         * @param type The category's type (active/passive).
         * @param lowQuantityThreshold The category's low quantity threshold (i.e. when the low quantity warning should appear for its components).
         * @param fields The category's fields (description fields that all of the category's components must have).
         * @return The category.
         */
        fun create(
            coverImage: Media? = null,
            name: String,
            type: CategoryType,
            lowQuantityThreshold: Int,
            fields: Map<String, String>
        ): Category = Category(
            coverImage = coverImage,

            name = name,
            type = type,
            lowQuantityThreshold = lowQuantityThreshold,
            fields = fields,
        )

        /**
         * Creates a category from another category, along with an ID and a new cover image. To be used when returning inserted data into the database.
         * @param id The category's ID.
         * @param coverImage The category's cover image.
         * @param category The category to copy.
         * @return The category.
         */
        fun create(id: String, coverImage: Media, category: Category): Category = Category(
            id = id,
            coverImage = coverImage,

            name = category.name,
            type = category.type,
            lowQuantityThreshold = category.lowQuantityThreshold,
            fields = category.fields.toMap(),
        )

        /**
         * Creates a category from a map. To be used when retrieving data from the database.
         * @param id The category's ID.
         * @param coverImage The category's cover image.
         * @param map The map.
         */
        @Suppress("UNCHECKED_CAST")
        fun create(
            id: String,
            coverImage: Media,
            map: Map<String, Any>
        ): Category = Category(
            id = id,
            coverImage = coverImage,

            name = map[Category::name.name] as String,
            type = CategoryType.valueOf(map[Category::type.name] as String),
            lowQuantityThreshold = (map[Category::lowQuantityThreshold.name] as Number).toInt(),
            fields = map[Category::fields.name] as Map<String, String>
        )
    }

    /**
     * Returns a map of the category's fields and their values. To be used when inserting data into the database.
     * @param coverImageId The category's cover image ID.
     * @return The map of the category's fields and their values.
     */
    fun toMapWith(coverImageId: String? = null): Map<String, Any?> = mapOf(
            Category::coverImage.name to coverImageId,

            Category::name.name to name,
            Category::type.name to type.name,
            Category::lowQuantityThreshold.name to lowQuantityThreshold,
            Category::fields.name to fields,
        )

    override fun toString(): String {
        return "Category(id=$id, name='$name', type=$type, lowQuantityThreshold=$lowQuantityThreshold, fields=$fields, coverImage=$coverImage)"
    }
}