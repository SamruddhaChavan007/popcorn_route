package com.example.popcornroute.home.benchmark

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.example.popcornroute.home.domain.model.HomeContent
import com.example.popcornroute.home.domain.model.HomeMedia
import com.example.popcornroute.home.domain.model.HomeMediaType
import com.example.popcornroute.home.presentation.HomeScreen
import com.example.popcornroute.home.presentation.HomeFeedUiMapper
import com.example.popcornroute.home.presentation.HomeFilter
import com.example.popcornroute.home.presentation.HomeUiState
import com.example.popcornroute.ui.theme.PopcornRouteTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/** Deterministic, benchmark-only host for measuring the real HomeScreen composable. */
class HomeBenchmarkActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shimmerOnly = intent.getBooleanExtra(EXTRA_SHIMMER_ONLY, false)
        val benchmarkFeed = if (shimmerOnly) {
            null
        } else {
            HomeFeedUiMapper.map(benchmarkContent(createBenchmarkImages()))[HomeFilter.FOR_YOU]
        }

        setContent {
            PopcornRouteTheme(dynamicColor = false) {
                var state by remember {
                    mutableStateOf(
                        if (shimmerOnly) {
                            HomeUiState(isCheckingConnectivity = false, isLoading = true)
                        } else {
                            HomeUiState(
                                feed = checkNotNull(benchmarkFeed),
                                isCheckingConnectivity = false,
                            )
                        },
                    )
                }
                val scope = rememberCoroutineScope()

                LaunchedEffect(shimmerOnly) {
                    if (!shimmerOnly) return@LaunchedEffect
                    // Keep producing shimmer frames for the full measured interval.
                    state = state.copy(isLoading = true)
                }

                HomeScreen(
                    state = state,
                    onRefresh = {
                        if (!state.isRefreshing) {
                            state = state.copy(isRefreshing = true, refreshError = null)
                            scope.launch {
                                delay(REFRESH_DURATION_MILLIS)
                                state = state.copy(isRefreshing = false)
                            }
                        }
                    },
                    onRetry = {},
                    onFilterSelected = { filter -> state = state.copy(selectedFilter = filter) },
                    onDismissRefreshError = {},
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                )
            }
        }
    }

    companion object {
        const val EXTRA_SHIMMER_ONLY = "shimmer_only"
        private const val REFRESH_DURATION_MILLIS = 1_200L
    }
}

private data class BenchmarkImages(
    val posters: List<String>,
    val backdrops: List<String>,
)

private fun media(index: Int, type: HomeMediaType, images: BenchmarkImages) = HomeMedia(
    tmdbId = index,
    mediaType = type,
    title = if (type == HomeMediaType.MOVIE) "Benchmark Movie $index" else "Benchmark Show $index",
    posterUrl = images.posters[index % images.posters.size],
    backdropUrl = images.backdrops[index % images.backdrops.size],
    year = "2026",
)

private fun benchmarkContent(images: BenchmarkImages) = HomeContent(
    featured = List(6) { index ->
        media(index + 1, if (index % 2 == 0) HomeMediaType.MOVIE else HomeMediaType.TV, images)
    },
    topMovies = List(10) { index -> media(index + 100, HomeMediaType.MOVIE, images) },
    topShows = List(10) { index -> media(index + 200, HomeMediaType.TV, images) },
    nowPlaying = List(20) { index -> media(index + 300, HomeMediaType.MOVIE, images) },
    comingSoon = List(20) { index -> media(index + 400, HomeMediaType.MOVIE, images) },
)

private fun HomeBenchmarkActivity.createBenchmarkImages(): BenchmarkImages {
    val directory = File(cacheDir, "home-benchmark-images").apply { mkdirs() }
    val posters = listOf(
        writeRasterFixture(directory, "poster-blue.webp", 500, 750, 0xFF172554.toInt(), 0xFFDB2777.toInt()),
        writeRasterFixture(directory, "poster-amber.webp", 500, 750, 0xFF3F1D2E.toInt(), 0xFFF59E0B.toInt()),
        writeRasterFixture(directory, "poster-green.webp", 500, 750, 0xFF052E16.toInt(), 0xFF22C55E.toInt()),
    )
    val backdrops = listOf(
        writeRasterFixture(directory, "backdrop-cyan.webp", 780, 439, 0xFF1E1B4B.toInt(), 0xFF06B6D4.toInt()),
        writeRasterFixture(directory, "backdrop-orange.webp", 780, 439, 0xFF450A0A.toInt(), 0xFFF97316.toInt()),
    )
    return BenchmarkImages(
        posters = posters.map { Uri.fromFile(it).toString() },
        backdrops = backdrops.map { Uri.fromFile(it).toString() },
    )
}

@Suppress("DEPRECATION")
private fun writeRasterFixture(
    directory: File,
    name: String,
    width: Int,
    height: Int,
    startColor: Int,
    endColor: Int,
): File {
    val file = File(directory, name)
    if (file.exists() && file.length() > 0L) return file

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            startColor,
            endColor,
            Shader.TileMode.CLAMP,
        )
    }
    Canvas(bitmap).apply {
        drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        paint.color = Color.argb(150, 255, 255, 255)
        drawCircle(width * 0.68f, height * 0.32f, width * 0.18f, paint)
    }
    file.outputStream().use { output ->
        check(bitmap.compress(Bitmap.CompressFormat.WEBP, 82, output))
    }
    bitmap.recycle()
    return file
}
