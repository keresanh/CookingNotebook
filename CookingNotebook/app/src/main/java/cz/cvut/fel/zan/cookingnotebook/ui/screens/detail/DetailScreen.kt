package cz.cvut.fel.zan.cookingnotebook.ui.screens.detail

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import cz.cvut.fel.zan.cookingnotebook.CookingNotebookApplication
import cz.cvut.fel.zan.cookingnotebook.R
import cz.cvut.fel.zan.cookingnotebook.domain.model.Ingredient
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import cz.cvut.fel.zan.cookingnotebook.ui.components.SegmentedTabControl
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width

private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

/**
 * Screen displaying detailed recipe information.
 * Supports both local database recipes and temporary network recipes.
 * Allows viewing ingredients, cooking steps, favorites, and cooking timer actions.
 *
 * @param recipeId Recipe ID. Value 0L means a temporary network recipe.
 * @param sharedVm Shared ViewModel used across screens.
 * @param onNavigateToEditor Callback for navigation to the recipe editor screen.
 * @param onNavigateUp Callback for returning to the previous screen.
 * @param modifier Modifier for customizing the layout.
 */
@Composable
fun DetailScreen(
    recipeId: Long,
    sharedVm: SharedRecipeViewModel,
    onNavigateToEditor: (recipeId: Long) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as CookingNotebookApplication
    val context = LocalContext.current

    val viewModel: DetailViewModel = viewModel(
        factory = DetailViewModel.factory(recipeId, app.container.recipeRepository, app.container.alarmScheduler)
    )

    val isNetworkRecipe = recipeId == 0L
    val dbRecipe by viewModel.recipe.collectAsStateWithLifecycle()
    val networkRecipe by sharedVm.randomRecipe.collectAsStateWithLifecycle()

    var localNetworkRecipe by remember {
        mutableStateOf<Recipe?>(null)
    }

    LaunchedEffect(networkRecipe) {
        if (networkRecipe != null) {
            localNetworkRecipe = networkRecipe
        }
    }

    val recipe = if (isNetworkRecipe) {
        localNetworkRecipe
    } else {
        dbRecipe
    }
    BackHandler(enabled = isNetworkRecipe) {
        sharedVm.clearRandomRecipe()
        onNavigateUp()
    }

    if (recipe == null) {
        Box(modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var showNotifRationale by remember { mutableStateOf(false) }
    var showAlarmRationale by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }

    val alarmManager = remember {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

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

    val onStartTimerTapped = {
        when {

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    !alarmManager.canScheduleExactAlarms() -> {
                showAlarmRationale = true
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context, POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED -> {
                showNotifRationale = true
            }
            else -> showTimerDialog = true
        }
    }

    val isFavorite = recipe.isFavorite
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            if (!recipe.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = recipe.imageUrl,
                    contentDescription = recipe.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = painterResource(R.drawable.image_24dp_e3e3e3_fill0_wght400_grad0_opsz24)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.image_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isNetworkRecipe) {
                IconButton(
                    onClick = { sharedVm.onFavoriteToggle(recipeId) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = stringResource(R.string.card_favorite),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.card_favorite),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = recipe.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (recipe.description.isNotBlank()) {
                Text(
                    text = recipe.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoBadge(
                        iconRes = R.drawable.menu_book_2_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
                        label = stringResource(R.string.detail_category),
                        value = recipe.category.ifBlank { "—" },
                        modifier = Modifier.weight(1f)
                    )
                    InfoBadge(
                        iconRes = R.drawable.chef_hat_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
                        label = stringResource(R.string.detail_level),
                        value = recipe.difficulty.ifBlank { "—" },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoBadge(
                        iconRes = R.drawable.local_fire_department_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
                        label = stringResource(R.string.detail_calories),
                        value = if (recipe.calories > 0)
                            stringResource(R.string.detail_kcal_format, recipe.calories)
                        else "—",
                        modifier = Modifier.weight(1f)
                    )
                    InfoBadge(
                        iconRes = R.drawable.group_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
                        label = stringResource(R.string.detail_servings),
                        value = "${recipe.servings}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoBadge(
                        iconRes = R.drawable.schedule_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
                        label = stringResource(R.string.detail_time),
                        value = stringResource(R.string.detail_min_format, recipe.timeMinutes),
                        modifier = Modifier.weight(1f)
                    )
                    if (!isNetworkRecipe) {
                        TimerBadge(
                            isRunning = viewModel.isTimerRunning,
                            remainingSeconds = viewModel.remainingSeconds,
                            onStartClick = { onStartTimerTapped() },
                            onCancelClick = { viewModel.cancelTimer(recipe.id) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            SegmentedTabControl(
                selectedIndex = viewModel.selectedTab,
                onTabSelected = viewModel::onTabSelected,
                tabLabels = listOf(
                    stringResource(R.string.detail_ingredients),
                    stringResource(R.string.detail_instructions)
                )
            )

            when (viewModel.selectedTab) {
                0 -> IngredientsContent(ingredients = recipe.ingredients)
                1 -> InstructionsContent(steps = recipe.steps)
            }

            if (isNetworkRecipe) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            sharedVm.clearRandomRecipe()
                            onNavigateUp()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.editor_cancel))
                    }
                    Button(
                        onClick = {
                            sharedVm.addRecipe(recipe)
                            sharedVm.clearRandomRecipe()
                            onNavigateUp()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.home_random_add))
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (showTimerDialog) {
        TimerDialog(
            initialMinutes = recipe.timeMinutes,
            onDismiss = { showTimerDialog = false },
            onConfirm = { minutes ->
                viewModel.startTimer(minutes, recipe.id, recipe.title)
                showTimerDialog = false
            }
        )
    }

    if (showNotifRationale) {
        NotificationRationaleDialog(
            onDismiss = {
                showNotifRationale = false
            },
            onConfirm = {
                showNotifRationale = false
                notifPermLauncher.launch(POST_NOTIFICATIONS)
            }
        )
    }

    if (showAlarmRationale) {
        ExactAlarmRationaleDialog(
            onDismiss = {
                showAlarmRationale = false
            },
            onConfirm = {
                showAlarmRationale = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    )
                }
            }
        )
    }
}

/**
 * Checks whether exact alarm permission is available before opening the timer dialog.
 *
 * @param alarmManager Android AlarmManager instance.
 * @param onNeedAlarmPerm Called when exact alarm permission is required.
 * @param onReady Called when the timer dialog can be opened.
 */
private fun checkAlarmAndOpenTimer(
    alarmManager: AlarmManager,
    onNeedAlarmPerm: () -> Unit,
    onReady: () -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        onNeedAlarmPerm()
    } else {
        onReady()
    }
}

/**
 * Badge displaying cooking timer state.
 * Allows starting or canceling the recipe timer.
 *
 * @param isRunning Whether the timer is currently running.
 * @param remainingSeconds Remaining timer duration in seconds.
 * @param onStartClick Callback triggered when the timer starts.
 * @param onCancelClick Callback triggered when the timer is canceled.
 * @param modifier Optional modifier for customizing the layout.
 */

@Composable
private fun TimerBadge(
    isRunning: Boolean,
    remainingSeconds: Long,
    onStartClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.width(140.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = !isRunning) { onStartClick() },
            contentAlignment = Alignment.Center
        ) {

            if (!isRunning) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(6.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            R.drawable.timer_24dp_e3e3e3_fill0_wght400_grad0_opsz24
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = stringResource(R.string.timer_badge_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "%02d:%02d".format(
                        remainingSeconds / 60,
                        remainingSeconds % 60
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (!isRunning) {
                TextButton(
                    onClick = onStartClick,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.timer_start),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.timer_cancel),
                    modifier = Modifier.clickable { onCancelClick() },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                )
            }
        }
    }
}

/**
 * Dialog explaining why notification permission is required.
 *
 * @param onDismiss Called when the dialog is dismissed.
 * @param onConfirm Called when the user accepts the permission request.
 */
@Composable
private fun NotificationRationaleDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.perm_notif_title))
        },
        text = {
            Text(
                text = stringResource(R.string.perm_notif_rationale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.perm_allow))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.editor_cancel))
            }
        }
    )
}

/**
 * Dialog explaining why exact alarm permission is required.
 *
 * @param onDismiss Called when the dialog is dismissed.
 * @param onConfirm Called when the user opens alarm settings.
 */
@Composable
private fun ExactAlarmRationaleDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.perm_alarm_title))
        },
        text = {
            Text(
                text = stringResource(R.string.perm_alarm_rationale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.perm_open_settings))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.editor_cancel))
            }
        }
    )
}

/**
 * Dialog used for entering timer duration in minutes.
 *
 * @param initialMinutes Default timer duration.
 * @param onDismiss Called when the dialog is dismissed.
 * @param onConfirm Called when the timer duration is confirmed.
 */
@Composable
private fun TimerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var input by remember { mutableStateOf(initialMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.timer_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) input = v },
                    label = { Text(stringResource(R.string.timer_dialog_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(input.toIntOrNull() ?: initialMinutes) },
                enabled = input.isNotBlank() && (input.toIntOrNull() ?: 0) > 0
            ) { Text(stringResource(R.string.timer_dialog_start)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.timer_dialog_cancel))
            }
        }
    )
}

/**
 * Small information badge displaying recipe details such as
 * category, difficulty, calories, or servings.
 *
 * @param iconRes Icon resource ID.
 * @param label Badge title text.
 * @param value Badge value text.
 * @param modifier Optional modifier for customizing the layout.
 */
@Composable
private fun InfoBadge(
    iconRes: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(6.dp)
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Displays the list of recipe ingredients and their amounts.
 *
 * @param ingredients List of recipe ingredients.
 * @param modifier Optional modifier for customizing the layout.
 */
@Composable
private fun IngredientsContent(
    ingredients: List<Ingredient>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.detail_ingredients),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (ingredients.isEmpty()) {
            Text(
                text = "No ingredients listed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            ingredients.forEach { ingredient ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ingredient.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = ingredient.amount,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

/**
 * Displays the list of cooking instructions for a recipe.
 *
 * @param steps List of recipe preparation steps.
 * @param modifier Optional modifier for customizing the layout.
 */
@Composable
private fun InstructionsContent(
    steps: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.detail_instructions),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (steps.isEmpty()) {
            Text(
                text = "No instructions available.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            steps.forEachIndexed { index, step ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                   Text(
                        text = stringResource(R.string.detail_step, index + 1),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}