package com.ieeeconcordia.quickinv.services.database.tests

import android.util.Log
import com.ieeeconcordia.quickinv.services.FirebaseEmulatorConnectionSettings
import com.ieeeconcordia.quickinv.services.database.DatabaseService
import com.ieeeconcordia.quickinv.services.database.models.Category
import com.ieeeconcordia.quickinv.services.database.models.CategoryType
import com.ieeeconcordia.quickinv.services.database.models.Component
import com.ieeeconcordia.quickinv.services.database.models.Media

private const val TAG = "DatabaseService::Test"

private lateinit var uploadedTestCategory: Category
private lateinit var uploadedTestCategoryForUpdate: Category
private lateinit var uploadedTestComponentForUpdate: Component

/**
 * First test for the DatabaseService.
 */
suspend fun testDbSvc() {
    Log.v(TAG, "Starting DatabaseService test...")

    Log.v(TAG, "Initializing DatabaseService...")
    DatabaseService.instance.init(FirebaseEmulatorConnectionSettings("10.0.2.2", 8080))
    Log.v(TAG, "Current database service settings: " + DatabaseService.instance.toString())

    Log.v(TAG, "Adding test data...")
    val testMedia = Media.create(
        "https://www.google.com/images/branding/googlelogo/1x/googlelogo_color_272x92dp.png",
        "as"
    )
    val testCategory = Category.create(
        coverImage = testMedia,
        name = "Test Category",
        type = CategoryType.Passive,
        lowQuantityThreshold = 50,
        fields = mapOf("testField" to "string")
    )
    val uploadedCategory = DatabaseService.instance.addCategory(testCategory)
    Log.v(TAG, "Added: $uploadedCategory")
    uploadedTestCategory = uploadedCategory.getOrNull()!!

    Log.v(TAG, "Added (failure expected): " + DatabaseService.instance.addCategory(testCategory))

    val testComponent = Component.create(
        coverImage = testMedia,
        fields = mapOf("testField" to "string"),
        partNumber = "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890".map { (it - 12 .. it + 12).random() }.filter { it.isLetterOrDigit() }.take(16).joinToString("").uppercase(),
        price = 4.5f,
        quantity = 105,
        location = "testLocation",
        description = "This is a test component that does this and that. It is very cool. It is also very long. It is so long that it is longer than the maximum length of a description.",
        datasheet = "testDatasheet",
        nfcTag = "tag636132"
    )
    val testComponent2 = Component.create(
        fields = mapOf("testField" to "testValue"),
        partNumber = "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890".map { (it - 12 .. it + 12).random() }.filter { it.isLetterOrDigit() }.take(16).joinToString("").uppercase(),
        price = 5.0f,
        quantity = 64,
        location = "testLocation",
        description = "And this is another test component that does this and that. It is very cool. It is also very long. It is so long that it is longer than the maximum length of a description.",
        datasheet = "testDatasheet",
        nfcTag = "tag166764"
    )
    val uploadedComponent = DatabaseService.instance.addComponent(testComponent, uploadedTestCategory.id!!)
    var uploadedComponent2 = DatabaseService.instance.addComponent(testComponent2, uploadedTestCategory.id!!)
    uploadedComponent2 = DatabaseService.instance.addComponent(testComponent2, uploadedTestCategory.id!!)
    val uploadedComponent3 = DatabaseService.instance.addComponent(testComponent, uploadedTestCategory.id!!)

    Log.v(TAG, "Added: $uploadedComponent")
    Log.v(TAG, "Added (failure expected): $uploadedComponent2")
    Log.v(TAG, "Added (failure expected): $uploadedComponent3")

    Log.v(TAG, "Testing getters...")

    val categoriesResult = DatabaseService.instance.getCategories()
    categoriesResult.getOrNull()?.forEach { category ->
        Log.v(TAG, category.toString())
    }

    val componentsResult = DatabaseService.instance.getComponents()
    componentsResult.getOrNull()?.forEach { component ->
        Log.v(TAG, component.toString())
    }
    
    val mediasResult = DatabaseService.instance.getMedias()
    mediasResult.getOrNull()?.forEach { media ->
        Log.v(TAG, media.toString())
    }
    
    val componentUpdatesResult = DatabaseService.instance.getComponentUpdates()
    componentUpdatesResult.getOrNull()?.forEach { componentUpdate ->
        Log.v(TAG, componentUpdate.toString())
    }

    var categoryGetterResult = DatabaseService.instance.getCategoryByName(uploadedTestCategory.name)
    Log.v(TAG, "getCategoryByName: $categoryGetterResult")

    categoryGetterResult = DatabaseService.instance.getCategoryByName(uploadedTestCategory.name + " none")
    Log.v(TAG, "getCategoryByName (failure expected): $categoryGetterResult")

    var componentGetterResult = DatabaseService.instance.getComponentByPartNumber(testComponent.partNumber)
    Log.v(TAG, "getComponentByPartNumber: $componentGetterResult")

    componentGetterResult = DatabaseService.instance.getComponentByPartNumber(testComponent.partNumber + " none")
    Log.v(TAG, "getComponentByPartNumber (failure expected): $componentGetterResult")

    val textSearchResult = DatabaseService.instance.getComponentsFromTextSearch("This")
    Log.v(TAG, "getComponentsFromTextSearch: $textSearchResult")

    Log.v(TAG, "DatabaseService test complete: have a nice day :)")
}

/**
 * Second test for the DatabaseService.
 */
suspend fun testDbSvcComponentUpdates() {
    Log.v(TAG, "Starting DatabaseService test...")

    Log.v(TAG, "Initializing DatabaseService...")
    DatabaseService.instance.init(FirebaseEmulatorConnectionSettings("10.0.2.2", 8080))
    Log.v(TAG, "Current database service settings: " + DatabaseService.instance.toString())

    Log.v(TAG, "Adding test data...")

    val testMedia = Media.create(
        "https://www.google.com/images/branding/googlelogo/1x/googlelogo_color_272x92dp.png",
        "as"
    )

    val uploadedCategory = DatabaseService.instance.addCategory(Category.create(
        coverImage = testMedia,
        name = "Test Category 2",
        type = CategoryType.Passive,
        lowQuantityThreshold = 50,
        fields = mapOf("testField" to "string", "testField2" to "string")
    ))

    uploadedTestCategoryForUpdate = uploadedCategory.getOrNull()!!
    Log.v(TAG, "Added: $uploadedCategory")

    val uploadedComponent = DatabaseService.instance.addComponent(Component.create(
        fields = mapOf("testField" to "testValue", "testField2" to ""),
        partNumber = "testPartNumber3",
        price = 20.0f,
        quantity = 201,
        location = "location",
        description = "This is a test component that does this and that. It is very cool. It is also very long.",
        datasheet = "testDatasheet",
        nfcTag = "tag2"
    ), uploadedTestCategoryForUpdate.id!!)

    uploadedTestComponentForUpdate = uploadedComponent.getOrNull()!!
    Log.v(TAG, "Added: $uploadedComponent")

    Log.v(TAG, "Testing component updates...")

    val updatedComponent = Component.create(
        coverImage = testMedia,
        fields = mapOf("testField" to "testValue2", "testField2" to "testValue2"),
        partNumber = "testPartNumber53",
        price = 21.0f,
        quantity = 199,
        datasheet = "datasheet",
        location = "location",
        nfcTag = "tag325111",
        component = uploadedComponent.getOrNull()!!
    )

    val uploadedUpdatedComponent = DatabaseService.instance.updateComponent(uploadedComponent.getOrNull()!!.id!!, updatedComponent)
    Log.v(TAG, "Updated: $uploadedUpdatedComponent")

    Log.v(TAG, "Testing component updates (2)...")

    val updatedComponent2 = Component.create(
        fields = mapOf("testField" to "something", "testField2" to "something else"),
        quantity = 198,
        component = updatedComponent
    )

    val uploadedComponent2 = DatabaseService.instance.updateComponent(uploadedComponent.getOrNull()!!.id!!, updatedComponent2)
    Log.v(TAG, "Updated: $uploadedComponent2")

    val componentUpdatesForComponent = DatabaseService.instance.getComponentUpdatesByComponent(uploadedComponent.getOrNull()!!)
    Log.v(TAG, "Component updates for component: $componentUpdatesForComponent")

    Log.v(TAG, "DatabaseService test complete: have a nice day :)")
}

/**
 * Third test for the DatabaseService.
 */
suspend fun testDbSvcCounters() {
    Log.v(TAG, "Starting DatabaseService test...")

    Log.v(TAG, "Initializing DatabaseService...")
    DatabaseService.instance.init(FirebaseEmulatorConnectionSettings("10.0.2.2", 8080))
    Log.v(TAG, "Current database service settings: " + DatabaseService.instance.toString())

    Log.v(TAG, "Testing counters...")

    val categoriesCount = DatabaseService.instance.countCategories()
    Log.v(TAG, "Categories in database: $categoriesCount")

    val componentsCount = DatabaseService.instance.countComponents()
    Log.v(TAG, "Components in database: $componentsCount")

    val componentsQuantitiesCount = DatabaseService.instance.countComponentsQuantities()
    Log.v(TAG, "Component quantities in database: $componentsQuantitiesCount")

    val componentsInTestCategoryCount = DatabaseService.instance.countComponentsInCategory(uploadedTestCategory.id!!)
    Log.v(TAG, "Components in test category: $componentsInTestCategoryCount")

    val componentsQuantitiesInCategory = DatabaseService.instance.countComponentsQuantitiesInCategory(uploadedTestCategory.id!!)
    Log.v(TAG, "Components quantities in test category: $componentsQuantitiesInCategory")
}

/**
 * Fourth test for the DatabaseService.
 */
suspend fun testDbSvcDelete() {
    Log.v(TAG, "Starting DatabaseService test...")

    Log.v(TAG, "Initializing DatabaseService...")
    DatabaseService.instance.init(FirebaseEmulatorConnectionSettings("10.0.2.2", 8080))
    Log.v(TAG, "Current database service settings: " + DatabaseService.instance.toString())

    Log.v(TAG, "Testing delete...")

    val deleteResult =
        DatabaseService.instance.deleteComponentById(uploadedTestCategory.id!!, uploadedTestComponentForUpdate.id!!)
    Log.v(TAG, "Deleted: $deleteResult")

    val deleteResult2 = DatabaseService.instance.deleteCategoryById(uploadedTestCategoryForUpdate.id!!)
    Log.v(TAG, "Deleted: $deleteResult2")

    val deleteResult3 = DatabaseService.instance.deleteCategoryById(uploadedTestCategory.id!!)
    Log.v(TAG, "Deleted: $deleteResult3")

    Log.v(TAG, "DatabaseService test complete: have a nice day :)")
}