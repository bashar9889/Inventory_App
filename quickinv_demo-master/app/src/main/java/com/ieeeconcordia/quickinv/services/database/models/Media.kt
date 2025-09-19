package com.ieeeconcordia.quickinv.services.database.models

class Media private constructor(
    val id: String? = null, val url: String, val hash: String
) {
    companion object Factory {
        /**
         * Create a media from its fields. To be used when creating a new Media object.
         * @param url The media's url.
         * @param hash The media's unique hash (for uniqueness).
         * @return The media.
         */
        fun create(url: String, hash: String): Media = Media(
            url = url,
            hash = hash
        )

        /**
         * Creates a media from another media, along with an ID. To be used when returning inserted data into the database.
         * @param id The media's ID.
         * @param media The media to copy.
         * @return The media.
         */
        fun create(id: String, media: Media): Media {
            return Media(id = id, url = media.url, hash = media.hash)
        }

        /**
         * Creates a media from a map. To be used when returning data from the database.
         * @param id The media's ID.
         * @param map The map containing the media's fields.
         * @return The media.
         */
        fun create(id: String, map: Map<String, Any>): Media = Media(
            id = id,
            url = map[Media::url.name] as String,
            hash = map[Media::hash.name] as String
        )
    }

    /**
     * Returns a map of the media's fields.
     * @return The map of the media's fields.
     */
    fun toMap(): Map<String, Any?> = mapOf(
        Media::url.name to url,
        Media::hash.name to hash
    )

    override fun toString(): String {
        return "Media(id=$id, url='$url', hash='$hash')"
    }
}