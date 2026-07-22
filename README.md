# ZAN_keresanh

#  Cooking Notebook

A personal recipe management application for Android. 
Users can create, edit, search, and organize their own recipes, 
discover new recipes using the Spoonacular REST API, and set cooking timers with system notifications.

---

## Technical Implementation of Project Requirements

---

## 2. Screens, UI Elements, and Navigation

### 2.1 — At Least 5 Screens

| # | Screen | Composable / File |
|---|---|---|
| 1 | **Home** — paginated recipe list + random recipe fetch | `HomeScreen.kt` |
| 2 | **Search / Filter** — text search + bottom-sheet filter | `SearchScreen.kt` |
| 3 | **Favorites** — paginated favorite recipes | `FavoritesScreen.kt` |
| 4 | **Detail** — full recipe view with timer | `DetailScreen.kt` |
| 5 | **Editor** — create / edit recipe with full form | `EditorScreen.kt` |
| 6 | **Settings** — dark mode toggle | `SettingsScreen.kt` |

### 2.2 — Basic UI Elements

**`Scaffold`, `TopAppBar`, `SnackbarHost`, `FloatingActionButton`:**

```kotlin
// ui/CookingNotebookApp.kt
Scaffold(
    snackbarHost = { SnackbarHost(snackbarState) },
    topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.app_name)) },
            navigationIcon = { /*...*/ },
            actions = { /*...*/ }
        )
    },
    bottomBar = { 
        if (showBottomBar) BottomNavigationBar(navController) 
    },
    floatingActionButton = {
        if (isOnDetail && detailRecipeId != null && !sharedVm.isSelectionMode) {
            FloatingActionButton(onClick = { 
                navController.navigate(
                    Routes.editorEdit(detailRecipeId)
                ) 
            }) {
                Icon(
                    painterResource(R.drawable.edit_24dp_e3e3e3_fill0_wght400_grad0_opsz24), 
                    contentDescription = stringResource(R.string.action_edit)
                )
            }
        }
    }
) { innerPadding -> 
    AppNavGraph( /*...*/ ) 
}
```

**`ModalBottomSheet` in Search (advanced filters):**

```kotlin
// ui/screens/search/SearchScreen.kt
if (showBottomSheet) {
    ModalBottomSheet(
        onDismissRequest = { showBottomSheet = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        FilterBottomSheetContent( /*...*/ )
    }
}
```

**`Column`, `Row`, `Box` layouts:**

```kotlin
// ui/screens/detail/DetailScreen.kt
Column(
    modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
    ) { /*...*/ }
    Column(
        modifier = Modifier.padding(16.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoBadge( /*...*/ )
            InfoBadge( /*...*/ )
        }
    }
}
```

**`Text`, `Button`, `Image`, `Slider`, `FilterChip`:**

```kotlin
// ui/screens/search/SearchScreen.kt 
// SliderSection
Slider(
    value = value,
    onValueChange = onValueChange,
    valueRange = valueRange,
    modifier = Modifier.fillMaxWidth()
)
// FilterBottomSheetContent
FlowRow {
    RecipeCategory.entries.forEach { category ->
        FilterChip(
            selected = category in localCategories,
            onClick = { /*...*/ },
            label = { Text(category.displayName) },
            leadingIcon = /*...*/
        )
    }
}
```

**String resources and drawables:**

```kotlin
Text(stringResource(R.string.app_name))
Icon(painter = painterResource(R.drawable.chef_hat_24dp_e3e3e3_fill0_wght400_grad0_opsz24))
```

**Reusable components:**

- `RecipeCard` — used on Home, Search, and Favorites screens
- `SegmentedTabControl` — used on Detail and Editor screens
- `RecipeInfoChip` — used inside `RecipeCard`
- `EditorSectionCard` — reusable card wrapper in the editor
- `InfoBadge`, `TimerBadge` — used on the Detail screen

**Keyboard handling (`imePadding`, `verticalScroll`):**

```kotlin
// ui/screens/editor/EditorScreen.kt
Column(
    modifier = modifier
        .fillMaxSize()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(16.dp)
)
```

### 2.3 — Navigation Architecture

The entire navigation graph is defined in `AppNavGraph.kt` using `NavHost`:

```kotlin
// ui/navigation/AppNavGraph.kt
NavHost(navController = navController, startDestination = Routes.HOME) {

    composable(Routes.HOME) { 
        HomeScreen( /*...*/ ) 
    }
    composable(Routes.SEARCH) { 
        SearchScreen( /*...*/ ) }
    
    composable(Routes.FAVORITES) { 
        FavoritesScreen( /*...*/ ) 
    }
    composable(Routes.SETTINGS) {
        SettingsScreen() 
    }
    composable(Routes.EDITOR) { 
        EditorScreen( /*...*/ ) 
    }

    // Destination with Long argument
    composable(
        route = Routes.EDITOR_EDIT,  
        arguments = listOf(navArgument("recipeId") { 
            type = NavType.LongType 
        })
    ) { back ->
        EditorScreen(
            recipeId = back.arguments?.getLong("recipeId"),
            /*...*/
        )
    }

    composable(
        route = Routes.DETAIL,              
        arguments = listOf(navArgument("recipeId") { 
            type = NavType.LongType 
        })
    ) { backStackEntry ->
        DetailScreen(
            recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L,
            /*...*/
        )
    }
}
```

**Back navigation** is handled throughout the application.
`navController.navigateUp()` is used for standard back navigation, while `BackHandler`
is used to intercept system back presses in special UI states.

In `CookingNotebookApp`, pressing Back during multi-selection mode clears the current selection instead of leaving the screen:

```kotlin
BackHandler(enabled = sharedVm.isSelectionMode) {
    sharedVm.clearSelection()
}
```

**Bottom navigation** uses `popUpTo` with `saveState = true` and `restoreState = true` for backstack behavior:

```kotlin
navController.navigate(item.route) {
    popUpTo(navController.graph.startDestinationId) { 
        saveState = true 
    }
    launchSingleTop = true
    restoreState = true
}
```

---

## 3. State and ViewModel

### 3.1 — State Management in Jetpack Compose

**`mutableStateOf` and `remember` for local UI state:**

```kotlin
// ui/screens/search/SearchScreen.kt
var showBottomSheet by remember { mutableStateOf(false) }

// ui/screens/search/SearchScreen.kt — FilterBottomSheetContent
// Local filter copies buffered inside bottom sheet before applying
var localCategories by remember(selectedCategories) { mutableStateOf(selectedCategories) }
var localDifficulty by remember(selectedDifficulty) { mutableStateOf(selectedDifficulty) }
var localMaxTime by remember(maxTimeMinutes) { mutableStateOf(maxTimeMinutes) }
```

**Unidirectional Data Flow:** State flows downward from ViewModel → Composable; 
events travel upward through callbacks (`onQueryChange`, `applyFilters`, `startTimer`, etc.). The ViewModel is the single source of truth.

**`mutableStateListOf` for observable mutable lists in Compose:**

```kotlin
// ui/screens/editor/EditorViewModel.kt
val ingredients: SnapshotStateList<IngredientEntry> = mutableStateListOf()
val steps: SnapshotStateList<StepEntry> = mutableStateListOf()
```

**`animateColorAsState` for smooth selection color transitions:**

```kotlin
// ui/components/RecipeCard.kt
val cardColor by animateColorAsState(
    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) 
    else MaterialTheme.colorScheme.surface,
    label = "card_bg"
)
```

### 3.2 — ViewModel Integration with UI

Every screen has a dedicated ViewModel with a custom `ViewModelProvider.Factory`:

```kotlin
// ui/screens/detail/DetailViewModel.kt
companion object {
    fun factory(
        recipeId: Long,
        repository: RecipeRepository,
        alarmScheduler: AndroidAlarmScheduler
    ) = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DetailViewModel(recipeId, repository, alarmScheduler) as T
    }
}
```

**`StateFlow` collected using `collectAsStateWithLifecycle`:**

```kotlin
// ui/screens/search/SearchScreen.kt
val recipes by viewModel.recipes.collectAsStateWithLifecycle()
val query by viewModel.query.collectAsStateWithLifecycle()
val activeFilterCount by viewModel.activeFilterCount.collectAsStateWithLifecycle()
```

**`SharedRecipeViewModel`** is the application-level state holder shared across all screens, accessed using `viewModel()` in `CookingNotebookApp`:

```kotlin
// ui/shared/SharedRecipeViewModel.kt
val recipes: StateFlow<List<Recipe>> = repository.getAllRecipes()
    .stateIn(
        scope = viewModelScope, 
        started = SharingStarted.WhileSubscribed(5_000), 
        initialValue = emptyList()
    )

fun onFavoriteToggle(id: Long) {
    viewModelScope.launch { 
        repository.toggleFavorite(id) 
    }
}
```

---

## 4. Database / Room

### 4.1 — Entities

```kotlin
// data/local/entity/RecipeEntity.kt
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) 
    val id: Long = 0,
    
    val title: String,
    val description: String,
    val imagePath: String?,
    
    val category: RecipeCategory?,        
    val difficulty: Difficulty?,      
    
    val cookingTime: Int,
    val calories: Int,
    val servings: Int,
    
    val isFavorite: Boolean = false,
    val isCustom: Boolean = true,
    val sourceApiId: String? = null
)

// data/local/entity/RecipeIngredientCrossRef.kt — many-to-many join table
@Entity(
    tableName = "recipe_ingredient_cross_ref",
    primaryKeys = ["recipeId", "ingredientId"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class, 
            parentColumns = ["id"],
            childColumns = ["recipeId"], 
            onDelete = ForeignKey.CASCADE),
        ForeignKey(
            entity = IngredientEntity::class, 
            parentColumns = ["id"],
            childColumns = ["ingredientId"], 
            onDelete = ForeignKey.RESTRICT)
    ]
)
data class RecipeIngredientCrossRef(
    val recipeId: Long, 
    val ingredientId: Long, 
    val amount: String = ""
)
```

Additional entities: `IngredientEntity`, `StepRecipeEntity` (with `ForeignKey.CASCADE` on `recipeId`).

### 4.2 — DAOs

```kotlin
// data/local/dao/RecipeDao.kt
@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY id DESC")
    fun getAllRecipes(): Flow<List<RecipeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipeById(id: Long)

    /*...*/
}

// data/local/dao/IngredientDao.kt 
@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchIngredients(query: String): Flow<List<IngredientEntity>>

    /*...*/
}
```

### 4.3 — Room Database

```kotlin
// data/local/db/AppDatabase.kt
@Database(
    entities = [RecipeEntity::class, IngredientEntity::class, 
        RecipeIngredientCrossRef::class, StepRecipeEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun ingredientDao(): IngredientDao
    abstract fun stepRecipeDao(): StepRecipeDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "cooking_notebook_database")
                    .fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
```

**TypeConverters** for `RecipeCategory` and `Difficulty` enums:

```kotlin
// data/local/db/DatabaseConverters.kt
class DatabaseConverters {
    @TypeConverter fun fromRecipeCategory(value: RecipeCategory?): String? = value?.name
    @TypeConverter fun toRecipeCategory(value: String?): RecipeCategory? =
        value?.let { 
            runCatching { 
                RecipeCategory.valueOf(it) 
            }.getOrNull() 
        }
}
```

### 4.4 — Repository

```kotlin
// data/local/repository/RecipeRepository.kt
class RecipeRepository(
    private val recipeDao: RecipeDao,
    private val ingredientDao: IngredientDao,
    private val stepDao: StepRecipeDao,
    private val remoteDataSource: RecipeRemoteDataSource? = null
) {
    fun getAllRecipes(): Flow<List<Recipe>> =
        recipeDao.getAllRecipes().map { entities -> 
            entities.map { it.toDomainLight() } 
        }
    
    @OptIn(ExperimentalCoroutinesApi::class)
    fun getRecipeById(id: Long): Flow<Recipe?> {
        return recipeDao.getRecipeById(id).flatMapLatest { entity ->
            if (entity == null) flowOf(null)
            else combine(
                stepDao.getStepsForRecipe(id), 
                recipeDao.getIngredientsForRecipe(id)
            ) { steps, ingredients ->
                entity.toDomainFull(steps, ingredients)
            }
        }
    }
    
    suspend fun insertRecipe(recipe: Recipe): Long { /*...*/ }
    suspend fun toggleFavorite(id: Long) { 
        recipeDao.toggleFavorite(id) 
    }
}
```

### 4.5 — Flow and Coroutines

**`Flow`** used for all read queries (reactive updates). **`viewModelScope.launch`** used for all write operations:

```kotlin
// ui/shared/SharedRecipeViewModel.kt
fun onFavoriteToggle(id: Long) {
    viewModelScope.launch { 
        repository.toggleFavorite(id) 
    }
}

fun deleteSelectedAndGetDeleted(): List<Recipe> {
    val deletedRecipes = recipes.value.filter { it.id in selectedIds }
    clearSelection()
    viewModelScope.launch {
        deletedRecipes.forEach { recipe ->
            recipe.imageUrl?.let { path ->
                if (!path.startsWith("http")) {
                    imageManager.deleteImage(path)
                }
            }
            repository.deleteRecipe(recipe.id)
        }
    }
    return deletedRecipes
}
```

---

## 5. User Interface for Screen with List

### 5.1 — Dynamic Lists with `LazyColumn`

```kotlin
// ui/screens/home/HomeScreen.kt
LazyColumn(
    state = listState,
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
) {
    items(
        items = state.recipes,
        key = { it.id }             
    ) { recipe ->
        RecipeCard(recipe = recipe, 
            onClick = { /*...*/ }, 
            onFavoriteClick = { /*...*/ }
        )
    }
}
```

Pagination is implemented using `snapshotFlow` to monitor visible list items:

```kotlin
LaunchedEffect(listState) {
    snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
        .collect { lastIndex ->
            val content = uiState as? HomeUiState.Content ?: return@collect
            if (lastIndex != null && lastIndex >= content.recipes.size - 2 && content.canLoadMore)
                viewModel.loadMore()
        }
}
```

### 5.2 — Search and Filtering

`SearchViewModel` combines text query and four filter parameters reactively:

```kotlin
// ui/screens/search/SearchViewModel.kt
val recipes: StateFlow<List<Recipe>> = combine(
    sharedVm.recipes, 
    filtersFlow) { 
    allRecipes, filters ->
    allRecipes.filter { recipe ->
        val matchesQuery = filters.query.isBlank() || 
                recipe.title.contains(filters.query, ignoreCase = true)
        val matchesCategory = filters.categories.isEmpty() || 
                filters.categories.any { 
                    it.displayName.equals(recipe.category, ignoreCase = true) 
                }
        val matchesDiff = filters.difficulty == null || 
                filters.difficulty.displayName.equals(recipe.difficulty, ignoreCase = true)
        val matchesTime = recipe.timeMinutes <= filters.maxTime.toInt()
        val matchesCal = recipe.calories <= filters.maxCal.toInt()
        matchesQuery && matchesCategory && matchesDiff && matchesTime && matchesCal
    }
}
```

### 5.3 — Multi-Selection and Bulk Actions

Selection state lives in `SharedRecipeViewModel` and is observable across screens:

```kotlin
// ui/shared/SharedRecipeViewModel.kt
var selectedIds by mutableStateOf<Set<Long>>(emptySet()) private set

val isSelectionMode: Boolean 
    get() = selectedIds.isNotEmpty()

val selectedCount: Int 
    get() = selectedIds.size

fun toggleSelection(id: Long) {
    selectedIds = 
        if (id in selectedIds) {
            selectedIds - id
        } else selectedIds + id
}
```

Bulk delete with **undo functionality using Snackbar**:

```kotlin
// ui/CookingNotebookApp.kt
val result = snackbarState.showSnackbar(
    message = snackbarDeletedMsg,
    actionLabel = snackbarUndoLabel,
    duration = SnackbarDuration.Short
)
when (result) {
    SnackbarResult.ActionPerformed -> 
        sharedVm.restoreRecipes(deleted)
    SnackbarResult.Dismissed -> {}
}
```

---

## 6. REST Network Communication

### 6.1 — API Service (Retrofit)

```kotlin
// data/remote/api/SpoonacularApiService.kt
interface SpoonacularApiService {
    @GET("recipes/random")
    suspend fun getRandomRecipe(
        @Query("number") number: Int = 1,
        @Query("apiKey") apiKey: String = SPOONACULAR_API_KEY
    ): RandomRecipeResponseDto
}
```

Retrofit is configured with `kotlinx.serialization` converter and `OkHttp` logging interceptor:

```kotlin
// data/local/db/AppContainer.kt
private val retrofit by lazy {
    Retrofit.Builder()
        .baseUrl("https://api.spoonacular.com/")
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
}
```

### 6.2 — DTO Classes

```kotlin
// data/remote/dto/SpoonacularDtos.kt
@Serializable
data class RandomRecipeResponseDto(
    val recipes: List<RecipeDto> = emptyList()
)

@Serializable
data class RecipeDto(
    val id: Int = 0,
    val title: String = "",
    val image: String? = null,
    val summary: String = "",
    val readyInMinutes: Int = 0,
    val servings: Int = 1,
    val extendedIngredients: List<IngredientDto> = emptyList(),
    val analyzedInstructions: List<AnalyzedInstructionDto> = emptyList()
)

@Serializable
data class StepDto(
    val number: Int = 0,
    @SerialName("step") 
    val description: String = ""
)
```

### 6.3 — Response Handling and Error Propagation

```kotlin
// data/remote/datasource/RecipeRemoteDataSource.kt
suspend fun fetchRandomRecipe(): Result<RecipeDto> = 
    try {
    val response = apiService.getRandomRecipe()
    val recipe = response.recipes.firstOrNull()
    if (recipe != null) {
        Result.success(recipe)
    }
    else {
        Result.failure(Exception("Recipe not found"))
    }
} catch (e: Exception) {
    Result.failure(Exception("Network error: ${e.message}", e))
}
```

Network availability is checked before every request:

```kotlin
// ui/shared/SharedRecipeViewModel.kt
fun fetchRandomRecipe() {
    _randomError.value = null
    if (!networkManager.isInternetAvailable()) {
        _randomError.value =
            "No internet connection. Please check your network."
        return
    }

    viewModelScope.launch {
        _isLoadingRandom.value = true
        _randomError.value = null
        repository.fetchRandomRecipe()
            .onSuccess { recipe ->
                _randomRecipe.value = recipe
            }
            .onFailure { e ->
                _randomError.value = e.message ?: "Unknown network error"
            }
        _isLoadingRandom.value = false
    }
}
```

### 6.4 — Domain Mapper

`RecipeMapper.kt` converts the raw `RecipeDto` into a clean domain `Recipe`, 
including HTML tag stripping from the API summary, step parsing from `analyzedInstructions`, and ingredient amount formatting.

---

## 7. Local File System and DataStore

### 7.1 — File System (`RecipeImageManager`)

Images selected from the system photo picker are copied into the app's internal storage:

```kotlin
// data/local/file/RecipeImageManager.kt
suspend fun saveImageFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
    val dir = File(context.filesDir, "recipe_images")
        .also { it.mkdirs() }
    
    val fileName = "recipe_${System.currentTimeMillis()}.jpg"
    val targetFile = File(dir, fileName)

    context.contentResolver.openInputStream(uri)?.use { inputStream ->
        targetFile.outputStream().use { outputStream -> 
            inputStream.copyTo(outputStream) 
        }
    } ?: error("Could not open input stream for URI: $uri")

    targetFile.absolutePath
}

fun deleteImage(path: String) {
    try {
        val file = File(path)
        if (file.exists() && file.absolutePath.contains("recipe_images")) { 
            file.delete() 
        }

    } catch (e: Exception) {
        e.printStackTrace()
    }
}
```

Images are automatically deleted when a recipe is removed (bulk-delete path in `SharedRecipeViewModel.deleteSelectedAndGetDeleted()`).

### 7.2 — DataStore (Theme Preferences)

```kotlin
// data/local/datastore/ThemePreferencesManager.kt
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_prefs")

class ThemePreferencesManager(private val context: Context) {
    companion object {
        private val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    }

    val isDarkMode: Flow<Boolean> = context.dataStore.data
        .map { preferences -> 
            preferences[IS_DARK_MODE] ?: false 
        }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences -> 
            preferences[IS_DARK_MODE] = enabled 
        }
    }
}
```

The `SettingsViewModel` persists dark mode preference and the `CookingNotebookApp` composable observes it to re-apply the theme dynamically without restarting the activity.

---

## 8. Permissions, Alarms, Notifications, and Theme

### 8.1 — Alarms and Notifications

**`AlarmItem` + `AndroidAlarmScheduler`** schedule a system alarm tied to a recipe timer:

```kotlin
// data/alarm/AndroidAlarmScheduler.kt
fun schedule(item: AlarmItem) {
    val pendingIntent = PendingIntent.getBroadcast(
        context, item.recipeId.toInt(), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, 
            item.triggerAtMillis, 
            pendingIntent
        )
    } else {
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, 
            item.triggerAtMillis, 
            pendingIntent
        )
    }
}
```

**`AlarmReceiver`** (BroadcastReceiver) fires when the timer expires and posts a high-priority notification with a **deep-link PendingIntent** back to the recipe's detail screen:

```kotlin
// receiver/AlarmReceiver.kt
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val recipeId = intent.getLongExtra(EXTRA_RECIPE_ID, 0L)
        val recipeTitle = intent.getStringExtra(EXTRA_RECIPE_TITLE) 
            ?: context.getString(R.string.app_name)

        val deepLinkIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_RECIPE_ID, recipeId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent: PendingIntent = TaskStackBuilder.create(context).run {
            addNextIntentWithParentStack(deepLinkIntent)
            getPendingIntent(
                recipeId.toInt(),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } ?: return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.notif_timer_title))
            .setContentText(context.getString(R.string.notif_timer_text, recipeTitle))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        notificationManager.notify(recipeId.toInt(), notification)
    }
}
```

The notification channel is registered at app startup in `CookingNotebookApplication.onCreate()`.
**In-screen countdown timer** runs in `DetailViewModel` alongside the system alarm:

```kotlin
// ui/screens/detail/DetailViewModel.kt
fun startTimer(durationMinutes: Int, recipeId: Long, recipeTitle: String) {
    timerJob?.cancel()

    val totalSeconds = durationMinutes * 60L
    remainingSeconds = totalSeconds
    isTimerRunning   = true

    alarmScheduler.schedule(
        AlarmItem(
            recipeId = recipeId,
            recipeTitle = recipeTitle,
            triggerAtMillis = System.currentTimeMillis() + (durationMinutes * 60_000L)
        )
    )

    timerJob = viewModelScope.launch {
        while (remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds--
        }
        isTimerRunning = false
    }
}
```

### 8.2 — Permissions

Declared in `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

Runtime permission requests with rationale dialogs:

```kotlin
// ui/screens/detail/DetailScreen.kt
val notifPermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
) { granted ->
    if (granted) {
        checkAlarmAndOpenTimer(
            alarmManager = alarmManager,
            onNeedAlarmPerm = { showAlarmRationale = true },
            onReady = { showTimerDialog = true }
        )
    }
}

if (showNotifRationale) {
    NotificationRationaleDialog(
        onDismiss = { showNotifRationale = false },
        onConfirm = { notifPermLauncher.launch(POST_NOTIFICATIONS) }
    )
}

if (showAlarmRationale) {
    ExactAlarmRationaleDialog(
        onConfirm = { 
            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) 
        }
    )
}
```

### 8.3 — Colors and Themes

A fully custom Material 3 `ColorScheme` is defined for both light and dark modes:

```kotlin
// ui/theme/Color.kt
val TomatoRed = Color(0xFFEE404C)  
val FireOrange = Color(0xFFEE6C4D)  
val SteelBlue = Color(0xFF457B9D)   

// ui/theme/Theme.kt
private val LightColorScheme = lightColorScheme(
    primary = TomatoRed,
    secondary = SteelBlue, 
    background = SeafoamBackground,
    /*...*/
)
private val DarkColorScheme = darkColorScheme(
    primary = FireOrange, 
    background = AlmostBlack,
    /*...*/
)

@Composable
fun CookingNotebookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), 
    /*...*/
) {
    val colorScheme = when {
        /*...*/
    }
    MaterialTheme(
        colorScheme = colorScheme, 
        typography = Typography, 
        shapes = AppShapes, 
        content = content
    )
}
```

**`AppShapes`** defines custom rounded corners for all Material components:

```kotlin
// ui/theme/Shape.kt
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
```


---


| Feature                          | Description                                                                                                                                    | Location                                                          |
|----------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------|
| **Deep link navigation**   | Tapping a timer notification navigates directly to the recipe detail screen using `MainActivity.EXTRA_RECIPE_ID` and `TaskStackBuilder`        | `AlarmReceiver.kt`, `MainActivity.kt`, `CookingNotebookApp.kt`    |
| **Animated card selection** | `animateColorAsState` smoothly transitions card background color during multi-select                                                           | `RecipeCard.kt`                                                   |
| **Paginated list**      | Home and Favorites screens load recipes in pages of 10, with a loading indicator at the bottom and `snapshotFlow`-driven auto-load                       | `HomeViewModel.kt`, `FavoritesViewModel.kt`                       |
| **Ingredient autocomplete**     | The Editor provides live dropdown suggestions from the database as the user types ingredient names                                             | `EditorViewModel.kt`, `IngredientDao.kt`                          |
| **Undo delete**    | Bulk-deleted recipes can be restored within the Snackbar window using `sharedVm.restoreRecipes(deleted)`                                       | `SharedRecipeViewModel.kt`, `CookingNotebookApp.kt`               |
| **Network-fetched recipe preview** | A random recipe from the Spoonacular API can be previewed before being saved; the `DetailScreen` handles both DB and transient network recipes | `HomeScreen.kt`, `DetailScreen.kt`, `SharedRecipeViewModel.kt`    |
| **Many-to-many DB schema**       | `RecipeIngredientCrossRef` junction table with foreign keys and cascading deletes maintains data integrity across entities                     | `RecipeIngredientCrossRef.kt`, `AppDatabase.kt`                   |
| **DAO default interface method** | `IngredientDao.getOrCreate()` implements upsert logic as a Kotlin default interface method without requiring a separate repository call        | `IngredientDao.kt`                                                |
| **Multiple `AlertDialog` types** | Three distinct dialogs: `NotificationRationaleDialog`, `ExactAlarmRationaleDialog`, and `TimerDialog`, each serving a distinct UX purpose      | `DetailScreen.kt`                                                 |
| **Dark / Light theme toggle**    | Persisted in DataStore, applied at runtime without activity restart                                                                            | `ThemePreferencesManager.kt`, `SettingsViewModel.kt`, `CookingNotebookApp.kt` |
| **Photo picker integration**     | Uses `ActivityResultContracts.PickVisualMedia` for gallery access, with image saved to internal storage                                        | `EditorScreen.kt`, `RecipeImageManager.kt`                        |
| **Network availability check**   | `NetworkManager` uses `ConnectivityManager` and `NetworkCapabilities` to guard all API calls                                                   | `NetworkManager.kt`, `SharedRecipeViewModel.kt`                   |
| **Custom bottom navigation with raised center button** | The center "Add Recipe" button is visually elevated with `CircleShape` background and `offset(y = -12.dp)` for a modern pill/FAB hybrid look   | `BottomNavigationBar.kt`                        |
| **Sealed `BottomNavItem`**       | Navigation items defined as a sealed class hierarchy for type-safe, extensible navigation configuration                                        | `BottomNavItem.kt`                                                |