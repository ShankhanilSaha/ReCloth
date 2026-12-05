package com.example.recloth.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.recloth.R
import com.example.recloth.data.auth.AuthUser
import com.example.recloth.data.catalog.Category
import com.example.recloth.data.catalog.Product
import com.example.recloth.ui.theme.ReClothTheme
import com.example.recloth.ui.theme.StatusBarIcons
import kotlinx.coroutines.launch
import java.text.NumberFormat

private val ScreenGutter = 16.dp


@Composable
fun HomeScreen(
    onRecycleClick: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        user = user,
        onCategorySelected = viewModel::selectCategory,
        onRetry = viewModel::retry,
        onRecycleClick = onRecycleClick,
        onSignOut = {
            viewModel.signOut()
            onSignedOut()
        },
    )
}

@Composable
internal fun HomeContent(
    state: HomeUiState,
    user: AuthUser?,
    onCategorySelected: (Category) -> Unit,
    onRetry: () -> Unit,
    onRecycleClick: () -> Unit,
    onSignOut: () -> Unit,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val pointsFormat = remember { NumberFormat.getIntegerInstance() }

    // Cap the hero on short (landscape) screens so products stay reachable.
    val heroHeight = min(260.dp, LocalConfiguration.current.screenHeightDp.dp * 0.45f)
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density)
    val heroHeightPx = with(density) { heroHeight.roundToPx() }
    // Scroll offset at which the hero stops covering the status bar.
    val heroTuckedPx = (heroHeightPx - statusBarPx).coerceAtLeast(0)
    val heroVisible by remember(heroTuckedPx) {
        derivedStateOf {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < heroTuckedPx
        }
    }

    StatusBarIcons(lightIcons = heroVisible || isSystemInDarkTheme())

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onRecycleClick,
                expanded = heroVisible,
                icon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                text = { Text(stringResource(R.string.home_recycle)) },
            )
        },
    ) { insets ->
        val layoutDirection = LocalLayoutDirection.current
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 156.dp),
                // The hero draws behind the status bar, so only side and bottom insets apply.
                contentPadding = PaddingValues(
                    start = ScreenGutter + insets.calculateStartPadding(layoutDirection),
                    end = ScreenGutter + insets.calculateEndPadding(layoutDirection),
                    bottom = insets.calculateBottomPadding() + 96.dp, // clear the FAB
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
                    Hero(
                        user = user,
                        onSignOut = onSignOut,
                        modifier = Modifier
                            .fullBleed(ScreenGutter)
                            .height(heroHeight),
                    )
                }
                item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
                    CategoryPicker(
                        selected = state.category,
                        onSelect = { category ->
                            onCategorySelected(category)
                            // Switching from deep in a list: bring the picker back to just
                            // below the status bar (the hero stays scrolled away).
                            if (!heroVisible) {
                                scope.launch { gridState.scrollToItem(0, heroTuckedPx) }
                            }
                        },
                    )
                }
                productItems(state, pointsFormat, onRetry)
            }

            // Once the hero scrolls away, give the status bar a solid backing.
            if (!heroVisible) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(MaterialTheme.colorScheme.surface)
                )
            }
        }
    }
}

private fun LazyGridScope.productItems(
    state: HomeUiState,
    pointsFormat: NumberFormat,
    onRetry: () -> Unit,
) {
    when (val products = state.products) {
        ProductsState.Loading -> item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
        }

        ProductsState.Error -> item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
            Message(
                text = stringResource(R.string.home_error, stringResource(state.category.label)),
                action = {
                    OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.home_retry)) }
                },
            )
        }

        is ProductsState.Loaded -> if (products.products.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Message(text = stringResource(R.string.home_empty, stringResource(state.category.label)))
            }
        } else {
            items(products.products, key = { it.id }, contentType = { "product" }) { product ->
                ProductCard(product, pointsFormat)
            }
        }
    }
}

@Composable
private fun Hero(user: AuthUser?, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(R.drawable.backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.45f),
                        0.35f to Color.Black.copy(alpha = 0.1f),
                        1f to Color.Black.copy(alpha = 0.75f),
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = ScreenGutter + 4.dp, vertical = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.home_welcome),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.9f),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (user != null) {
            AccountMenu(
                user = user,
                onSignOut = onSignOut,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End))
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun AccountMenu(user: AuthUser, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded = true }) {
            val description = stringResource(R.string.home_account)
            if (user.photoUrl != null) {
                AsyncImage(
                    model = user.photoUrl,
                    contentDescription = description,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Color.White, CircleShape),
                )
            } else {
                Icon(
                    Icons.Filled.AccountCircle,
                    contentDescription = description,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            user.displayName?.let { name ->
                Text(
                    text = stringResource(R.string.home_greeting, name),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.home_sign_out)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                onClick = {
                    expanded = false
                    onSignOut()
                },
            )
        }
    }
}

@Composable
private fun CategoryPicker(selected: Category, onSelect: (Category) -> Unit) {
    Column(Modifier.padding(top = 20.dp)) {
        Text(
            text = stringResource(R.string.home_store_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.home_store_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        val rowState = rememberLazyListState()
        // Bring the selected chip into view, e.g. after rotation or returning to the screen.
        LaunchedEffect(selected) {
            val info = rowState.layoutInfo
            val chip = info.visibleItemsInfo.firstOrNull { it.index == selected.ordinal }
            val fullyVisible = chip != null &&
                chip.offset >= info.viewportStartOffset &&
                chip.offset + chip.size <= info.viewportEndOffset
            if (!fullyVisible) rowState.animateScrollToItem((selected.ordinal - 1).coerceAtLeast(0))
        }
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = ScreenGutter),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fullBleed(ScreenGutter)
                .selectableGroup(),
        ) {
            items(Category.entries, key = { it.name }) { category ->
                CategoryChip(category, selected = category == selected, onClick = { onSelect(category) })
            }
        }
    }
}

@Composable
private fun CategoryChip(category: Category, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(88.dp)
            .clip(shape)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(4.dp),
    ) {
        Image(
            painter = painterResource(category.image),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(80.dp)
                .clip(shape)
                .background(Color.White)
                .border(
                    BorderStroke(if (selected) 3.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
                    shape,
                )
                .padding(4.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(category.label),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProductCard(product: Product, pointsFormat: NumberFormat) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(product.imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = null, // the brand name is right below
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = product.brand,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.home_points, pointsFormat.format(product.points)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Message(text: String, action: (@Composable () -> Unit)? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (action != null) {
            Spacer(Modifier.height(12.dp))
            action()
        }
    }
}

/** Lets a child of padded content (the grid's gutter) extend edge to edge. */
private fun Modifier.fullBleed(gutter: Dp): Modifier = layout { measurable, constraints ->
    val extra = gutter.roundToPx() * 2
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

@Preview(showSystemUi = true)
@Composable
private fun HomePreview() {
    ReClothTheme {
        HomeContent(
            state = HomeUiState(category = Category.Jeans, products = ProductsState.Error),
            user = AuthUser("uid", "Alex", null),
            onCategorySelected = {},
            onRetry = {},
            onRecycleClick = {},
            onSignOut = {},
        )
    }
}
