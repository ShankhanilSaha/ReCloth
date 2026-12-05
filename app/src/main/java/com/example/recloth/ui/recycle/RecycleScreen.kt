package com.example.recloth.ui.recycle

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.recloth.R
import com.example.recloth.ui.theme.ReClothTheme
import com.example.recloth.ui.theme.StatusBarIcons
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class InfoSection(val emoji: String, @StringRes val title: Int, @StringRes val body: Int)

private val Sections = listOf(
    InfoSection("🧥", R.string.recycle_what_title, R.string.recycle_what_body),
    InfoSection("♻️", R.string.recycle_why_title, R.string.recycle_why_body),
    InfoSection("📦", R.string.recycle_how_title, R.string.recycle_how_body),
    InfoSection("🎁", R.string.recycle_points_title, R.string.recycle_points_body),
    InfoSection("🌍", R.string.recycle_join_title, R.string.recycle_join_body),
)

@Composable
fun RecycleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val query = stringResource(R.string.recycle_search_query)
    val noMapsMessage = stringResource(R.string.recycle_no_maps)

    val openDropOffSearch = {
        if (!DropOffSearch.open(context, query)) {
            scope.launch { snackbarHostState.showSnackbar(noMapsMessage) }
        }
    }
    // Location only centres the search; if it's denied we still search, and Maps falls back
    // to its own idea of where the user is.
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { openDropOffSearch() }

    RecycleContent(
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        onFindDropOff = {
            if (DropOffSearch.hasLocationPermission(context)) {
                openDropOffSearch()
            } else {
                locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecycleContent(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onFindDropOff: () -> Unit,
) {
    StatusBarIcons(lightIcons = isSystemInDarkTheme())
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.recycle_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                        .padding(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.recycle_location_rationale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = 560.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onFindDropOff,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .height(52.dp),
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.recycle_find_dropoff))
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            items(Sections, key = { it.title }) { section ->
                SectionCard(section, Modifier.widthIn(max = 640.dp))
            }
        }
    }
}

@Composable
private fun SectionCard(section: InfoSection, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "${section.emoji}  ${stringResource(section.title)}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(section.body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Opens a maps search for clothing drop-off points, centred on the user when we can. */
internal object DropOffSearch {

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Returns false if nothing on the device can show the search. */
    fun open(context: Context, query: String): Boolean {
        val encoded = Uri.encode(query)
        val location = lastKnownLocation(context)
        val geoUri = if (location != null) {
            // Locale.US: some locales would otherwise write "22,57" and break the URI.
            String.format(Locale.US, "geo:%.5f,%.5f?q=%s", location.latitude, location.longitude, encoded)
        } else {
            "geo:0,0?q=$encoded"
        }
        val candidates = listOf(
            geoUri.toUri(),
            "https://www.google.com/maps/search/?api=1&query=$encoded".toUri(),
        )
        return candidates.any { uri ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                true
            } catch (e: ActivityNotFoundException) {
                false
            }
        }
    }

    /** Older cached fixes could be from another city; then we let Maps locate the user itself. */
    private val MaxLocationAgeNanos = TimeUnit.MINUTES.toNanos(30)

    @SuppressLint("MissingPermission") // Checked by hasLocationPermission.
    private fun lastKnownLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val now = SystemClock.elapsedRealtimeNanos()
        return manager.getProviders(true)
            .mapNotNull { provider ->
                try {
                    manager.getLastKnownLocation(provider)
                } catch (e: SecurityException) {
                    null // e.g. the GPS provider when only approximate location is granted
                } catch (e: IllegalArgumentException) {
                    null
                }
            }
            .filter { now - it.elapsedRealtimeNanos in 0..MaxLocationAgeNanos }
            .maxByOrNull { it.elapsedRealtimeNanos }
    }
}

@Preview(showSystemUi = true)
@Composable
private fun RecyclePreview() {
    ReClothTheme {
        RecycleContent(onBack = {}, snackbarHostState = remember { SnackbarHostState() }, onFindDropOff = {})
    }
}
