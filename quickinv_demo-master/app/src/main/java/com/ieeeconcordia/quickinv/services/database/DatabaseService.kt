package com.ieeeconcordia.quickinv.services.database

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.AggregateField
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.ieeeconcordia.quickinv.services.FirebaseEmulatorConnectionSettings
import com.ieeeconcordia.quickinv.services.database.models.Category
import com.ieeeconcordia.quickinv.services.database.models.Component
import com.ieeeconcordia.quickinv.services.database.models.ComponentUpdate
import com.ieeeconcordia.quickinv.services.database.models.Media
import kotlinx.coroutines.tasks.await
import java.util.Date

class DatabaseService private constructor() {
    private lateinit var firestore: FirebaseFirestore

    var hasInit: Boolean = false
        private set
    var usesEmulator: Boolean = false
        private set

    companion object {
        var instance: DatabaseService
            //constructs the DatabaseService object and assigns the backing variable _instance to the newly created instance
            get() = _instance ?: synchronized(this) {
                return DatabaseService().also { _instance = it }
            }
            set(value) {
                _instance = value
            }

        @Volatile
        private var _instance: DatabaseService? = null

        private const val TAG: String = "DatabaseService"

        private const val CATEGORIES_COLLECTION: String = "categories"
        private const val CATEGORY_DRAWER: String = "drawer"
        private const val COMPONENTS_COLLECTION: String = "components"
        private const val MEDIA_COLLECTION: String = "media"
        private const val COMPONENT_UPDATES_COLLECTION: String = "component-updates"
    }

    /**
     * Initializes the DatabaseService object. Must be called before any other methods.
     * @param emulatorConnection The emulator connection settings to use. If null, will use the default Firebase settings (cloud)
     * @return True if successful, false if already initialized
     */
    fun init(emulatorConnection: FirebaseEmulatorConnectionSettings? = null): Boolean {
        if (hasInit) return false

        firestore = Firebase.firestore

        if (emulatorConnection != null) {
            firestore.useEmulator(emulatorConnection.host, emulatorConnection.port)
            firestore.firestoreSettings = firestoreSettings {
                setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            }

            usesEmulator = true
        } else {
            firestore.firestoreSettings = firestoreSettings {
                FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED
            }
        }

        hasInit = true

        return true
    }

    /**
     * Adds a category to the database. If the category already exists (by name), it will return the existing category; however, if the category has an ID, it will fail (because it means it already exists).
     * @param category The category to add
     * @return A Result object containing the category if successful, or an exception if unsuccessful
     */
    suspend fun addCategory(category: Category): Result<Category> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))
        if (category.id != null)
            return Result.failure(RedundantIdException("Category must not have an ID if it's being added to the database (because it means it already exists)"))

        val verificationResult = verifyCategoryBeforeUpload(category)
        if (verificationResult.isFailure) return Result.failure(verificationResult.exceptionOrNull()!!)

        // Checks if the category already exists in the database
        val nameExistenceResult = existsInDatabase(CATEGORIES_COLLECTION, Category::name.name, category.name)
        if (nameExistenceResult.isFailure) return Result.failure(nameExistenceResult.exceptionOrNull()!!)
        if (nameExistenceResult.getOrNull()!!) return Result.failure(AlreadyExistsException("Category with same name already exists"))

        // If the category has a cover image object, add it to the database first and then replace the cover image with the reference
        val mediaResult = addMedia(category.coverImage!!) // null check is done in verifyCategoryBeforeUpload
        if (mediaResult.isFailure) return Result.failure(mediaResult.exceptionOrNull()!!)
        val uploadedMedia = mediaResult.getOrNull()!!

        val docRef = firestore.collection(CATEGORIES_COLLECTION).add(category.toMapWith(uploadedMedia.id)).await()
        return Result.success(Category.create(docRef.id, uploadedMedia, category))
    }

    /**
     * Adds a component to the database. If the component's part number already exists, it will return the existing component; if the component has an ID, it will fail (because it means it already exists).
     * @param component The component to add
     * @param categoryId The ID of the category to add the component to
     * @return A Result object containing the component if successful, or an exception if unsuccessful
     */
    suspend fun addComponent(
        component: Component,
        categoryId: String
    ): Result<Component> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val categoryResult = getCategoryById(categoryId)
        if (categoryResult.isFailure) return Result.failure(categoryResult.exceptionOrNull()!!)
        val category = categoryResult.getOrNull()!!

        val verificationResult = verifyComponentBeforeUpload(null, component)
        if (verificationResult.isFailure) return Result.failure(verificationResult.exceptionOrNull()!!)

        var uploadedMedia: Media? = null
        if (component.coverImage != null) {
            // If the category has a cover image object, add it to the database first and then replace the cover image with the reference
            val mediaSnapshotResult = addMedia(component.coverImage)
            if (mediaSnapshotResult.isFailure) return Result.failure(mediaSnapshotResult.exceptionOrNull()!!)

            uploadedMedia = mediaSnapshotResult.getOrNull()!!
        }

        val docRef = firestore.collection(COMPONENTS_COLLECTION).add(component.toMapWith(uploadedMedia?.id)).await()

        // Adds the component to the category's drawer
        val drawerResult = addComponentToDrawer(docRef.id, category)
        if (drawerResult.isFailure){
            firestore.collection(COMPONENTS_COLLECTION).document(docRef.id).delete().await() // delete the component if it fails to add to the drawer
            return Result.failure(drawerResult.exceptionOrNull()!!)
        }

        return Result.success(Component.create(docRef.id, uploadedMedia, component))
    }

    /**
     * Adds a media object to the database. If the media already exists (by hash), it will return the existing media.
     * @param media The media to add
     * @param failOnDuplicate If true, will fail if the media already exists (by hash)
     * @return A Result object containing the media if successful, or an exception if unsuccessful
     */
    private suspend fun addMedia(media: Media, failOnDuplicate: Boolean = false): Result<Media> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))
        if (media.id != null)
            return Result.failure(RedundantIdException("Media must not have an ID if it's being added to the database (because it means it already exists)"))

        // Checks if the media already exists in the database
        val existenceResult = getSnapshotByField(MEDIA_COLLECTION, Media::hash.name, media.hash)
        if (existenceResult.isSuccess) return if (failOnDuplicate) Result.failure(AlreadyExistsException("Media already exists")) else Result.success(
            Media.create(existenceResult.getOrNull()!!.id, media)
        )

        val docRef = firestore.collection(MEDIA_COLLECTION).add(media.toMap()).await()
        return Result.success(Media.create(docRef.id, media))
    }

    /**
     * Adds a component update to the database. If the component update already exists (by time), it will return the existing component update; however, if the component update has an ID, it will fail (because it means it already exists).
     * Checks if the component exists before adding the component update, if it does not exist, it will fail.
     * @param componentId The ID of the component to add the component update to
     * @param componentUpdate The component update to add
     * @return A Result object containing the component update if successful, or an exception if unsuccessful
     */
    private suspend fun addComponentUpdate(
        componentId: String,
        componentUpdate: ComponentUpdate
    ): Result<ComponentUpdate> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))
        if (componentUpdate.id != null)
            return Result.failure(RedundantIdException("Component update must not have an ID if it's being added to the database (because it means it already exists)"))
        if (componentUpdate.time != null)
            return Result.failure(IllegalArgumentException("Component update must not have a time if it's being added to the database (because the time is added automatically)"))
        if (componentUpdate.component == null)
            return Result.failure(IllegalArgumentException("Component update must have a component to be added to the database"))

        val componentResult = existsInDatabaseById(COMPONENTS_COLLECTION, componentId)
        if (componentResult.isFailure) return Result.failure(componentResult.exceptionOrNull()!!)
        if (!componentResult.getOrNull()!!) return Result.failure(DoesNotExistException("Component does not exist with ID ($componentId)"))

        val docRef =
            firestore.collection(COMPONENT_UPDATES_COLLECTION).add(componentUpdate.toMapWith(componentId)).await()
        return Result.success(ComponentUpdate.create(id = docRef.id, component = null, componentUpdate = componentUpdate))
    }

    /**
     * Fetches all categories from the database.
     * @return A Result object containing a list of categories if successful, or an exception if globally unsuccessful. If only a single category fails, it will be null in the list.
     */
    suspend fun getCategories(): Result<List<Category?>> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val categoriesSnapshot = firestore
            .collection(CATEGORIES_COLLECTION)
            .get()
            .await()

        return Result.success(categoriesSnapshot.map {
            populateCategory(it.id, it.data).getOrNull()
        })
    }

    /**
     * Fetches all components from the database.
     * @param mostRecentFirst If true, will fetch the most recently updated components first
     * @return A Result object containing a list of components if successful, or an exception if globally unsuccessful. If only a single component fails, it will be null in the list.
     */
    suspend fun getComponents(mostRecentFirst: Boolean = true): Result<List<Component?>> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val componentsSnapshot = firestore
            .collection(COMPONENTS_COLLECTION)
            .orderBy(
                Component::lastUpdate.name,
                if (mostRecentFirst) Query.Direction.DESCENDING else Query.Direction.ASCENDING
            )
            .get()
            .await()

        return Result.success(componentsSnapshot.map {
            populateComponent(it.id, it.data).getOrNull()
        })
    }

    /**
     * Fetches all media objects from the database.
     * @return A Result object containing a list of media objects if successful, or an exception if globally unsuccessful.
     */
    suspend fun getMedias(): Result<List<Media?>> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val mediasSnapshot = firestore
            .collection(MEDIA_COLLECTION)
            .get()
            .await()

        return Result.success(mediasSnapshot.map {
            Media.create(id = it.id, map = it.data)
        })
    }

    /**
     * Fetches all component updates from the database.
     * @param limit The maximum number of component updates to fetch
     * @param mostRecentFirst If true, will fetch the most recent updates first
     * @return A Result object containing a list of component updates if successful, or an exception if globally unsuccessful. If only a single component update fails, it will be null in the list.
     */
    suspend fun getComponentUpdates(
        limit: Long = 10,
        mostRecentFirst: Boolean = true
    ): Result<List<ComponentUpdate?>> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val componentUpdatesSnapshot = firestore
            .collection(COMPONENT_UPDATES_COLLECTION)
            .orderBy(
                ComponentUpdate::time.name,
                if (mostRecentFirst) Query.Direction.DESCENDING else Query.Direction.ASCENDING
            )
            .limit(limit)
            .get()
            .await()

        return Result.success(componentUpdatesSnapshot.map {
            populateComponentUpdate(it.id, it.data).getOrNull()
        })
    }

    /**
     * Fetches a category from the database by its name.
     * @param name The name of the category
     * @return A Result object containing the category if successful, or an exception if unsuccessful
     */
    suspend fun getCategoryByName(name: String): Result<Category> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val categoryResult = getSnapshotByField(CATEGORIES_COLLECTION, Category::name.name, name)
        if (categoryResult.isFailure) return Result.failure(DoesNotExistException("Category does not exist ($name)"))

        val categorySnapshot = categoryResult.getOrNull()!!

        return populateCategory(categorySnapshot.id, categorySnapshot.data!!)
    }

    /**
     * Fetches a component from the database by its part number.
     * @param partNumber The part number of the component
     * @return A Result object containing the component if successful, or an exception if unsuccessful
     */
    suspend fun getComponentByPartNumber(partNumber: String): Result<Component> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val componentResult = getSnapshotByField(COMPONENTS_COLLECTION, Component::partNumber.name, partNumber)
        if (componentResult.isFailure) return Result.failure(DoesNotExistException("Component does not exist with part number ($partNumber)"))

        val componentDocument = componentResult.getOrNull()!!

        return populateComponent(componentDocument.id, componentDocument.data!!)
    }

    /**
     * Fetches a component from the database by its NFC tag.
     * @param nfcTag The NFC tag of the component
     * @return A Result object containing the component if successful, or an exception if unsuccessful
     */
    suspend fun getComponentByNfcTag(nfcTag: String): Result<Component> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val componentResult = getSnapshotByField(COMPONENTS_COLLECTION, Component::nfcTag.name, nfcTag)
        if (componentResult.isFailure) return Result.failure(DoesNotExistException("Component does not exist with NFC tag ($nfcTag)"))

        val componentDocument = componentResult.getOrNull()!!

        return populateComponent(componentDocument.id, componentDocument.data!!)
    }

    /**
     * Fetches a media object from the database by its hash.
     * @param hash The hash of the media object
     * @return A Result object containing the media object if successful, or an exception if unsuccessful
     */
    suspend fun getMediaByHash(hash: String): Result<Media> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val mediaSnapshot = firestore.collection(MEDIA_COLLECTION).whereEqualTo(Media::hash.name, hash).get().await()
        if (mediaSnapshot.isEmpty) return Result.failure(DoesNotExistException("Media does not exist ($hash)"))

        return Result.success(Media.create(mediaSnapshot.documents[0].id, mediaSnapshot.documents[0].data!!))
    }

    /**
     * Fetches a component update from the database by its time.
     * @param time The time of the component update
     * @return A Result object containing the component update if successful, or an exception if unsuccessful
     */
    suspend fun getComponentUpdateByTime(time: Date): Result<ComponentUpdate> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val componentUpdateResult =
            getSnapshotByField(COMPONENT_UPDATES_COLLECTION, ComponentUpdate::time.name, Timestamp(time))
        if (componentUpdateResult.isFailure) return Result.failure(DoesNotExistException("Component Update does not exist ($time)"))

        val componentUpdateDocument = componentUpdateResult.getOrNull()!!

        return populateComponentUpdate(componentUpdateDocument.id, componentUpdateDocument.data!!)
    }

    /**
     * Fetches all component updates from the database linked to a component.
     * @param component The component to fetch the updates for
     * @param limit The maximum number of component updates to fetch
     * @param mostRecentFirst If true, will fetch the most recent updates first
     * @return A Result object containing a list of component updates if successful, or an exception if unsuccessful. If only a single component update fails, it will be null in the list.
     */
    suspend fun getComponentUpdatesByComponent(
        component: Component,
        limit: Long = 10,
        mostRecentFirst: Boolean = true
    ): Result<List<ComponentUpdate?>> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        if (component.id == null) return Result.failure(MissingIdException("Component must have an ID (i.e. it must be from the database)"))

        val componentResult = existsInDatabaseById(COMPONENTS_COLLECTION, component.id)
        if (componentResult.isFailure) return Result.failure(componentResult.exceptionOrNull()!!)
        if (!componentResult.getOrNull()!!) return Result.failure(DoesNotExistException("Component does not exist with ID (${component.id})"))

        val componentUpdatesSnapshot = firestore
            .collection(COMPONENT_UPDATES_COLLECTION)
            .whereEqualTo(ComponentUpdate::component.name, component.id)
            .orderBy(
                ComponentUpdate::time.name,
                if (mostRecentFirst) Query.Direction.DESCENDING else Query.Direction.ASCENDING
            )
            .limit(limit)
            .get()
            .await()

        return Result.success(componentUpdatesSnapshot.map {
            ComponentUpdate.create(it.id, component, it.data)
        })
    }

    /**
     * Adds a component to a category's drawer.
     * @param componentId The ID of the component to add
     * @param category The category to add the component to
     * @return A Result object containing nothing if successful, or an exception if unsuccessful
     */
    private suspend fun addComponentToDrawer(componentId: String, category: Category): Result<Unit> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))
        if (category.id == null) return Result.failure(MissingIdException("Category must have an ID (i.e. it must be from the database)"))

        firestore
            .collection(CATEGORIES_COLLECTION)
            .document(category.id)
            .collection(CATEGORY_DRAWER)
            .document(componentId)
            .set(mapOf(Component::id.name to componentId))
            .await()

        return Result.success(Unit)
    }

    /**
     * Updates a category in the database. If the category does not exist or does not fulfill any of the pre-upload rules, it will fail.
     * @param categoryId The ID of the category to update
     * @param newCategory The new category to replace the old one with
     * @return A Result object containing the category if successful, or an exception if unsuccessful
     */
    suspend fun updateCategory(categoryId: String, newCategory: Category): Result<Category> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        // Checks if the category exists in the database
        val categoryResult = existsInDatabaseById(CATEGORIES_COLLECTION, categoryId)
        if (categoryResult.isFailure) return Result.failure(categoryResult.exceptionOrNull()!!)
        if (!categoryResult.getOrNull()!!) return Result.failure(DoesNotExistException("Category does not exist with ID ($categoryId)"))

        val verificationResult = verifyCategoryBeforeUpload(newCategory, isUpdate = true)
        if (verificationResult.isFailure) return Result.failure(verificationResult.exceptionOrNull()!!)

        // we don't check if the name exists because it may have changed in the update,
        // so we rely on the category having an ID to check if it exists

        // If the category has a cover image object, add it to the database first and then replace the cover image with the reference
        val mediaRefResult = addMedia(newCategory.coverImage!!) // null check is done in verifyCategoryBeforeUpload
        if (mediaRefResult.isFailure) return Result.failure(mediaRefResult.exceptionOrNull()!!)
        val media = mediaRefResult.getOrNull()!!

        firestore
            .collection(CATEGORIES_COLLECTION)
            .document(categoryId)
            .set(newCategory.toMapWith(media.id))
            .await()

        return Result.success(Category.create(categoryId, media, newCategory))
    }

    /**
     * Updates a component in the database. If the component does not exist or does not fulfill any of the pre-upload rules, it will fail.
     * Also creates a component update automatically.
     * @param componentId The ID of the component to update
     * @param newComponent The new component to replace the old one with
     * @return A Result object containing the component if successful, or an exception if unsuccessful
     */
    suspend fun updateComponent(componentId: String, newComponent: Component): Result<Pair<Component, ComponentUpdate>> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        // Checks if the category exists in the database
        val categoryResult = getCategoryFromComponentId(componentId)
        if (categoryResult.isFailure) return Result.failure(categoryResult.exceptionOrNull()!!)

        val verificationResult = verifyComponentBeforeUpload(componentId, newComponent, isUpdate = true)
        if (verificationResult.isFailure) return Result.failure(verificationResult.exceptionOrNull()!!)

        // we don't check if the part number exists because it may have changed in the update,
        // so we rely on the component having an ID to check if it exists

        val oldComponent = getComponentById(componentId)
        if (oldComponent.isFailure) return Result.failure(DoesNotExistException("Component that is being updated does not exist with ID $componentId"))

        val componentUpdate =
            ComponentUpdate.create(oldComponent.getOrNull()!!, newComponent)
                ?: return Result.failure(IllegalArgumentException("Could not create component update from old and new components"))

        val componentUpdateResult = addComponentUpdate(componentId, componentUpdate)
        if (componentUpdateResult.isFailure) return Result.failure(componentUpdateResult.exceptionOrNull()!!)
        val uploadedComponentUpdate = componentUpdateResult.getOrNull()!!

        // Checks if the component already exists in the database and replace it with the reference, if it exists
        var media: Media? = null
        if (newComponent.coverImage != null) {
            // If the category has a cover image object, add it to the database first and then replace the cover image with the reference
            val mediaRefResult = addMedia(newComponent.coverImage)
            if (mediaRefResult.isFailure) return Result.failure(mediaRefResult.exceptionOrNull()!!)
            media = mediaRefResult.getOrNull()!!
        }

        firestore
            .collection(COMPONENTS_COLLECTION)
            .document(componentId)
            .set(newComponent.toMapWith(media?.id))
            .await()

        val updatedComponent = Component.create(componentId, media, newComponent)

        return Result.success(updatedComponent to ComponentUpdate.create(uploadedComponentUpdate.id!!, updatedComponent, componentUpdate))
    }

    /**
     * Fetches a category from the database by its ID.
     * @param id The ID of the category
     * @return A Result object containing the category if successful, or an exception if unsuccessful
     */
    private suspend fun getCategoryById(id: String): Result<Category> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val categoryResult = getSnapshotById(CATEGORIES_COLLECTION, id)
        if (categoryResult.isFailure) return Result.failure(DoesNotExistException("Category does not exist ($id)"))

        val categoryDocument = categoryResult.getOrNull()!!

        return populateCategory(id, categoryDocument.data!!)
    }

    /**
     * Fetches a component from the database by its ID.
     * @param id The ID of the component
     * @return A Result object containing the component if successful, or an exception if unsuccessful
     */
    private suspend fun getComponentById(id: String): Result<Component> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val componentResult = getSnapshotById(COMPONENTS_COLLECTION, id)
        if (componentResult.isFailure) return Result.failure(DoesNotExistException("Component does not exist ($id)"))

        val componentDocument = componentResult.getOrNull()!!

        return populateComponent(id, componentDocument.data!!)
    }

    /**
     * Fetches a media object from the database by its ID.
     * @param id The ID of the media object
     * @return A Result object containing the media object if successful, or an exception if unsuccessful
     */
    private suspend fun getMediaById(id: String): Result<Media> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val mediaResult = getSnapshotById(MEDIA_COLLECTION, id)
        if (mediaResult.isFailure) return Result.failure(DoesNotExistException("Media does not exist ($id)"))

        val mediaDocument = mediaResult.getOrNull()!!

        return Result.success(Media.create(id = id, map = mediaDocument.data!!))
    }

    /**
     * Fetches a category from its associated component (by name).
     * @param componentId The ID of the component to fetch the category from
     * @return A Result object containing the category if successful, or an exception if unsuccessful
     */
    suspend fun getCategoryFromComponentId(componentId: String): Result<Category> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val querySnapshot =
            firestore
                .collectionGroup(CATEGORY_DRAWER)
                .whereEqualTo(Component::id.name, componentId)
                .limit(1)
                .get()
                .await()
        if (querySnapshot.isEmpty) return Result.failure(DoesNotExistException("Component does not exist in any category"))

        return querySnapshot.documents[0].reference.parent.parent.let {
            if (it == null) return Result.failure(DoesNotExistException("Component does not exist in any valid category"))

            val categorySnapshot = it.get().await()
            return@let populateCategory(categorySnapshot.id, categorySnapshot.data!!)
        }
    }

    /**
     * Fetches components based on a text search across the description field. In theory, should not be used, but it's here if needed.
     * Don't forget its many caveats (i.e. text is only searched from the beginning of the description, and it's case sensitive).
     * @param text The text to search for
     * @return A Result object containing a list of components if successful, or an exception if unsuccessful. If only a single component fails, it will be null in the list.
     */
    suspend fun getComponentsFromTextSearch(text: String): Result<List<Component?>> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val componentsSnapshot = firestore
            .collection(COMPONENTS_COLLECTION)
            .orderBy(Component::description.name)
            .startAt(text)
            .endAt("$text~")
            .get()
            .await()

        return Result.success(componentsSnapshot.map {
            populateComponent(it.id, it.data).getOrNull()
        })
    }

    /**
     * Fetches the number of categories in the database.
     * @return A Result object containing the number of categories if successful, or an exception if unsuccessful
     */
    suspend fun countCategories(): Result<Long> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val countSnapshot = firestore.collection(CATEGORIES_COLLECTION).count().get(AggregateSource.SERVER).await()
        return Result.success(countSnapshot.count)
    }

    /**
     * Fetches the number of components in the database.
     * @return A Result object containing the number of components if successful, or an exception if unsuccessful
     */
    suspend fun countComponents(): Result<Long> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val countSnapshot = firestore.collection(COMPONENTS_COLLECTION).count().get(AggregateSource.SERVER).await()
        return Result.success(countSnapshot.count)
    }

    /**
     * Fetches the quantity of components in the database.
     * @return A Result object containing the quantity of components if successful, or an exception if unsuccessful
     */
    suspend fun countComponentsQuantities(): Result<Long> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val aggregateField = AggregateField.sum(Component::quantity.name)
        val countSnapshot = firestore
            .collection(COMPONENTS_COLLECTION)
            .aggregate(aggregateField)
            .get(AggregateSource.SERVER)
            .await()

        return Result.success(countSnapshot.get(aggregateField) as Long)
    }

    /**
     * Fetches the number of components in a category.
     * @param categoryId The ID of the category to fetch the number of components from
     * @param noCheck If true, will not check if the category exists in the database (true by default)
     * @return A Result object containing the number of components if successful, or an exception if unsuccessful
     */
    suspend fun countComponentsInCategory(categoryId: String, noCheck: Boolean = true): Result<Long> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        if (!noCheck) {
            val categoryResult = existsInDatabaseById(CATEGORIES_COLLECTION, categoryId)
            if (categoryResult.isFailure) return Result.failure(categoryResult.exceptionOrNull()!!)
            if (!categoryResult.getOrNull()!!) return Result.failure(DoesNotExistException("Category does not exist with ID($categoryId)"))
        }

        val countSnapshot =
            firestore
                .collection(CATEGORIES_COLLECTION)
                .document(categoryId)
                .collection(CATEGORY_DRAWER)
                .count()
                .get(AggregateSource.SERVER)
                .await()

        return Result.success(countSnapshot.count)
    }

    /**
     * Fetches the quantity of components in a category.
     * WARNING: very slow, use with caution.
     * @param categoryId The ID of the category to fetch the quantity of components from
     * @param noCheck If true, will not check if the category exists in the database (true by default)
     * @return A Result object containing the quantity of components if successful, or an exception if unsuccessful
     */
    suspend fun countComponentsQuantitiesInCategory(categoryId: String, noCheck: Boolean = true): Result<Long> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        if (!noCheck) {
            val categoryResult = existsInDatabaseById(CATEGORIES_COLLECTION, categoryId)
            if (categoryResult.isFailure) return Result.failure(categoryResult.exceptionOrNull()!!)
            if (!categoryResult.getOrNull()!!) return Result.failure(DoesNotExistException("Category does not exist with ID($categoryId)"))
        }

        val componentsSnapshot = firestore
            .collection(CATEGORIES_COLLECTION)
            .document(categoryId)
            .collection(CATEGORY_DRAWER)
            .get()
            .await()

        var totalQuantity = 0L

        componentsSnapshot.documents.forEach {
            firestore.collection(COMPONENTS_COLLECTION).document(it.id).get().await().let { componentSnapshot ->
                totalQuantity += componentSnapshot[Component::quantity.name] as Long
            }
        }

        return Result.success(totalQuantity)
    }

    /**
     * Fully deletes a category from the database. This includes all of its components and media.
     * @param categoryId The ID of the category to delete
     * @param noCheck If true, will not check if the category exists in the database (true by default)
     * @return A Result object containing nothing if successful, or an exception if unsuccessful
     */
    suspend fun deleteCategoryById(categoryId: String, noCheck: Boolean = true): Result<Long> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        if (!noCheck) {
            val categoryResult = existsInDatabaseById(CATEGORIES_COLLECTION, categoryId)
            if (categoryResult.isFailure) return Result.failure(categoryResult.exceptionOrNull()!!)
            if (!categoryResult.getOrNull()!!) return Result.failure(DoesNotExistException("Category does not exist with ID($categoryId)"))
        }

        var deletedCount = 0L

        // Deletes all of the category's components
        firestore
            .collection(CATEGORIES_COLLECTION)
            .document(categoryId)
            .collection(CATEGORY_DRAWER)
            .get()
            .await()
            .documents
            .forEach {
                val componentDeleteResult = deleteComponentById(categoryId, it.id)
                if (componentDeleteResult.isFailure) return Result.failure(componentDeleteResult.exceptionOrNull()!!)

                deletedCount++
            }

        firestore
            .collection(CATEGORIES_COLLECTION)
            .document(categoryId)
            .delete()
            .await()
        deletedCount++

        return Result.success(deletedCount)
    }

    /**
     * Fully deletes a component from the database. This includes all of its component updates and media.
     * @param categoryId The ID of the category to delete
     * @param componentId The ID of the component to delete
     * @param noCheck If true, will not check if the component or category exist in the database (true by default)
     * @return A Result object containing nothing if successful, or an exception if unsuccessful
     */
    suspend fun deleteComponentById(categoryId: String, componentId: String, noCheck: Boolean = true): Result<Unit> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        if (!noCheck) {
            val componentResult = existsInDatabaseById(COMPONENTS_COLLECTION, componentId)
            if (componentResult.isFailure) return Result.failure(componentResult.exceptionOrNull()!!)
            if (!componentResult.getOrNull()!!) return Result.failure(DoesNotExistException("Component does not exist with ID ($componentId)"))

            val categoryResult = existsInDatabaseById(CATEGORIES_COLLECTION, categoryId)
            if (categoryResult.isFailure) return Result.failure(categoryResult.exceptionOrNull()!!)
            if (!categoryResult.getOrNull()!!) return Result.failure(DoesNotExistException("Category does not exist with ID ($categoryId)"))
        }

        // Deletes all of the component's component updates
        firestore.collection(COMPONENT_UPDATES_COLLECTION).whereEqualTo(ComponentUpdate::component.name, componentId)
            .get().await().documents.forEach {
                firestore.collection(COMPONENT_UPDATES_COLLECTION).document(it.id).delete().await()
            }

        firestore.collection(COMPONENTS_COLLECTION).document(componentId).delete().await()
        firestore.collection(CATEGORIES_COLLECTION).document(categoryId).collection(CATEGORY_DRAWER)
            .document(componentId).delete().await()
        return Result.success(Unit)
    }

    /**
     * Fetches an object from the database by equality with the provided field.
     * @param collectionName The name of the collection to search in
     * @param field The field to search by
     * @param value The value to search for
     * @return A Result object containing the object's document snapshot if successful, or an exception if unsuccessful
     */
    private suspend fun getSnapshotByField(
        collectionName: String,
        field: String,
        value: Any
    ): Result<DocumentSnapshot> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val snapshot = firestore.collection(collectionName).whereEqualTo(field, value).limit(1).get().await()
        if (snapshot.isEmpty) return Result.failure(DoesNotExistException("Object with ($field: $value) does not exist in $collectionName"))

        return Result.success(snapshot.documents[0])
    }

    /**
     * Fetches an object from the database by its ID.
     * @param collectionName The name of the collection to search in
     * @param id The ID of the object
     * @return A Result object containing the object's document snapshot if successful, or an exception if unsuccessful
     */
    private suspend fun getSnapshotById(
        collectionName: String,
        id: String
    ): Result<DocumentSnapshot> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val snapshot = firestore.collection(collectionName).document(id).get().await()
        if (!snapshot.exists()) return Result.failure(DoesNotExistException("Object with ID $id does not exist in $collectionName"))

        return Result.success(snapshot)
    }

    /**
     * Checks if an object exists in the database by equality with the provided field.
     * @param collectionName The name of the collection to search in
     * @param field The field to search by
     * @param value The value to search for
     * @return True if the object exists, false if not
     */
    private suspend fun existsInDatabase(collectionName: String, field: String, value: Any): Result<Boolean> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val aggregateSnapshot =
            firestore.collection(collectionName).whereEqualTo(field, value).count().get(AggregateSource.SERVER).await()
        return Result.success(aggregateSnapshot.count > 0)
    }

    /**
     * Checks if an object exists in the database by its ID.
     * @param collectionName The name of the collection to search in
     * @param id The ID of the object
     * @return True if the object exists, false if not
     */
    private suspend fun existsInDatabaseById(collectionName: String, id: String): Result<Boolean> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        val existenceSnapshot =
            firestore.collection(collectionName).document(id).get().await()
        return Result.success(existenceSnapshot.exists())
    }

    /**
     * Verifies a category object before uploading it to the database, according to the rules.
     * @param category The category to verify
     * @param isUpdate If true, it will consider that the verification request is coming from an update action
     * @return A Result object containing the untouched verified category if successful, or an exception if unsuccessful
     */
    private fun verifyCategoryBeforeUpload(category: Category, isUpdate: Boolean = false): Result<Boolean> {
        if (category.coverImage == null)
            return Result.failure(IllegalArgumentException("Category must have a cover image to be added to the database"))
        if (isUpdate && category.id != null)
            return Result.failure(RedundantIdException("Category must not have an ID if it's being updated (because it means it already exists as it is)"))

        return Result.success(true)
    }

    /**
     * Verifies a component object before uploading it to the database, according to the rules.
     * @param component The component to verify
     * @param isUpdate If true, it will consider that the verification request is coming from an update action
     * @return A Result object containing the untouched verified component if successful, or an exception if unsuccessful
     */
    private suspend fun verifyComponentBeforeUpload(
        componentId: String? = null,
        component: Component,
        isUpdate: Boolean = false
    ): Result<Boolean> {
        if (isUpdate && componentId == null)
            return Result.failure(MissingIdException("An ID must be provided if the component is being updated"))
        if (component.id != null)
            return Result.failure(RedundantIdException("Component must not have an ID if it's being added/updates (because it means it already exists as it is)"))
        if (component.nfcTag == null)
            return Result.failure(IllegalArgumentException("Component must have an NFC tag to be uploaded to the database"))

        // Checks if a component already exists in the database by another part number
        val partNumberCheckResult =
            getSnapshotByField(COMPONENTS_COLLECTION, Component::partNumber.name, component.partNumber)

        // If the component already exists in the database, it will fail if it's not an update
        if (partNumberCheckResult.isSuccess) {
            if (isUpdate) {
                // if the a component exists in the database and it's an update, it will fail if it's not the same component
                val partNumberCheckComponentId = partNumberCheckResult.getOrNull()!!.id
                if (partNumberCheckComponentId != componentId) return Result.failure(AlreadyExistsException("A different component with same part number already exists"))
            } else {
                // if the a component exists in the database and it's not an update, it will fail in all cases
                return Result.failure(AlreadyExistsException("Component with same part number already exists"))
            }
        }

        // Checks if the component already exists in the database by NFC tag
        val nfcTagCheckResult =
            getSnapshotByField(COMPONENTS_COLLECTION, Component::nfcTag.name, component.nfcTag)

        // If the component already exists in the database, it will fail if it's not an update
        if (nfcTagCheckResult.isSuccess) {
            if (isUpdate) {
                // if the a component exists in the database and it's an update, it will fail if it's not the same component
                val nfcTagCheckComponentId = nfcTagCheckResult.getOrNull()!!.id
                if (nfcTagCheckComponentId != componentId) return Result.failure(AlreadyExistsException("A different component with same NFC tag already exists"))
            } else {
                // if the a component exists in the database and it's not an update, it will fail in all cases
                return Result.failure(AlreadyExistsException("Component with same part number already exists"))
            }
        }

        return Result.success(true)
    }

    /**
     * Populates a category object from a map, including the cover image object.
     * @param id The ID of the category
     * @param data The map containing the category's data
     * @return A Result object containing the category if successful, or an exception if unsuccessful
     */
    private suspend fun populateCategory(id: String, data: Map<String, Any>): Result<Category> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        // Fetches the cover image object associated with the category
        val coverImageResult = getMediaById(data[Category::coverImage.name] as String)
        if (coverImageResult.isFailure) return Result.failure(coverImageResult.exceptionOrNull()!!)

        return Result.success(
            Category.create(
                id,
                coverImageResult.getOrNull()!!,
                data
            )
        )
    }

    /**
     * Populates a component object from a map, including the category and cover image objects.
     * @param id The ID of the component
     * @param data The map containing the component's data
     * @return A Result object containing the component if successful, or an exception if unsuccessful
     */
    private suspend fun populateComponent(id: String, data: Map<String, Any>): Result<Component> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        // Fetches the cover image object associated with the component, which is optional for components
        val coverImageId = data[Component::coverImage.name] as String?
        var media: Media? = null

        if (coverImageId != null) {
            val mediaResult = getMediaById(coverImageId)
            if (mediaResult.isFailure) return Result.failure(mediaResult.exceptionOrNull()!!)

            media = mediaResult.getOrNull()!!
        }

        return Result.success(
            Component.create(
                id,
                media,
                data
            )
        )
    }

    /**
     * Populates a component update object from a map, including the component object.
     * @param id The ID of the component update
     * @param data The map containing the component update's data
     * @return A Result object containing the component update if successful, or an exception if unsuccessful
     */
    private suspend fun populateComponentUpdate(id: String, data: Map<String, Any>): Result<ComponentUpdate> {
        if (!hasInit) return Result.failure(IllegalStateException("$TAG has not been initialized"))

        // Fetches the component object associated with the component update
        val componentResult = getComponentById(data[ComponentUpdate::component.name] as String)
        if (componentResult.isFailure) return Result.failure(componentResult.exceptionOrNull()!!)

        return Result.success(
            ComponentUpdate.create(
                id,
                componentResult.getOrNull()!!,
                data
            )
        )
    }

    override fun toString(): String {
        return "DatabaseService(hasInit=$hasInit, usesEmulator=$usesEmulator)"
    }
}