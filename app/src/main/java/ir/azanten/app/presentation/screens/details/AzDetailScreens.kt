package ir.azanten.app.presentation.screens.details

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import ir.azanten.app.data.remote.dto.AzEpisodeDto
import ir.azanten.app.data.remote.dto.AzGenreDto
import ir.azanten.app.data.remote.dto.AzTagDto
import ir.azanten.app.presentation.components.AzErrorState
import ir.azanten.app.presentation.components.AzLoadingState
import ir.azanten.app.presentation.theme.*
import ir.azanten.app.util.AzFormatters
import ir.azanten.app.util.DeviceCapabilities

private fun shareAzAntenLink(context: Context, title: String, path: String, referralCode: String?) {
    val refParam = if (!referralCode.isNullOrBlank()) "?ref=$referralCode" else ""
    val url = "https://azanten.ir$path$refParam"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$url")
    }
    context.startActivity(Intent.createChooser(intent, "معرفی به دوستان"))
}

// ─── Movie Detail Screen ───────────────────────────────────────────────────────

@Composable
fun AzMovieDetailScreen(
    slug: String,
    onBack: () -> Unit,
    onPlayMovie: (movieId: Long, slug: String, resumeSec: Long) -> Unit,
    viewModel: AzMovieDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(slug) { viewModel.load(slug) }
    val uiState by viewModel.uiState.collectAsState()
    val saveLoading by viewModel.saveLoading.collectAsState()
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(PrimeBg)) {
        when (val state = uiState) {
            is AzMovieDetailUiState.Loading -> AzLoadingState()
            is AzMovieDetailUiState.Error -> AzErrorState(state.message, onRetry = { viewModel.load(slug) })
            is AzMovieDetailUiState.Success -> {
                val movie = state.movie
                val resumeSec = state.savedProgress?.positionSeconds?.takeIf { it > 10 } ?: 0L
                val primaryFocus = remember { FocusRequester() }
                LaunchedEffect(movie.id) {
                    runCatching { primaryFocus.requestFocus() }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item {
                        DetailHeroBanner(
                            bannerUrl = state.bannerUrl,
                            posterUrl = state.posterUrl,
                            ageClass = movie.ageClass,
                            status = movie.status,
                            onBack = onBack
                        )
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(movie.title, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)
                            if (!movie.subTitle.isNullOrBlank()) {
                                Text(movie.subTitle, color = TextSecondary.copy(alpha = 0.75f), fontSize = 14.sp)
                            }

                            MetadataChipsRow(
                                genres = movie.genres,
                                releaseDate = movie.releaseDate,
                                imdbRating = movie.imdbRating,
                                durationInMinutes = movie.durationInMinutes
                            )

                            // Action Buttons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (movie.status == "COMING_SOON") {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(RatingGold.copy(alpha = 0.2f))
                                            .padding(horizontal = 20.dp, vertical = 12.dp)
                                    ) {
                                        Text("بزودی", color = RatingGold, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { onPlayMovie(movie.id, movie.slug, resumeSec) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .focusRequester(primaryFocus)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (resumeSec > 0) "ادامه تماشا" else "تماشای فیلم",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                SaveActionButton(
                                    isSaved = state.isSaved,
                                    loading = saveLoading,
                                    onClick = { viewModel.toggleSave() }
                                )

                                OutlinedButton(
                                    onClick = {
                                        shareAzAntenLink(context, movie.title, "/movies/${movie.slug}", state.referralCode)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("معرفی (۱۰٪ تخفیف)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            DescriptionBlock(
                                about = movie.about,
                                description = movie.description,
                                descriptionTr = movie.descriptionTr,
                                tags = movie.tags
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Series Detail Screen ──────────────────────────────────────────────────────

@Composable
fun AzSeriesDetailScreen(
    slug: String,
    onBack: () -> Unit,
    onPlayEpisode: (seriesSlug: String, seasonId: Long, episodeId: Long) -> Unit,
    viewModel: AzSeriesDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(slug) { viewModel.load(slug) }
    val uiState by viewModel.uiState.collectAsState()
    val saveLoading by viewModel.saveLoading.collectAsState()
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(PrimeBg)) {
        when (val state = uiState) {
            is AzSeriesDetailUiState.Loading -> AzLoadingState()
            is AzSeriesDetailUiState.Error -> AzErrorState(state.message, onRetry = { viewModel.load(slug) })
            is AzSeriesDetailUiState.Success -> {
                val series = state.series
                val seasons = series.seasons
                val activeSeason = seasons.getOrNull(state.selectedSeasonIndex)
                val firstPlayable = seasons.firstOrNull()?.episodes?.firstOrNull { it.status != "COMING_SOON" }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item {
                        DetailHeroBanner(
                            bannerUrl = state.bannerUrl,
                            posterUrl = state.posterUrl,
                            ageClass = series.ageClass,
                            status = series.status,
                            onBack = onBack
                        )
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(series.title, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)
                            if (!series.subTitle.isNullOrBlank()) {
                                Text(series.subTitle, color = TextSecondary.copy(alpha = 0.75f), fontSize = 14.sp)
                            }

                            MetadataChipsRow(
                                genres = series.genres,
                                releaseDate = series.releaseDate,
                                imdbRating = series.imdbRating,
                                durationInMinutes = null
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (firstPlayable != null && seasons.isNotEmpty()) {
                                    Button(
                                        onClick = { onPlayEpisode(series.slug, seasons.first().id, firstPlayable.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                        Spacer(Modifier.width(6.dp))
                                        Text("تماشای قسمت اول", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }

                                SaveActionButton(
                                    isSaved = state.isSaved,
                                    loading = saveLoading,
                                    onClick = { viewModel.toggleSave() }
                                )

                                OutlinedButton(
                                    onClick = {
                                        shareAzAntenLink(context, series.title, "/serieses/${series.slug}", state.referralCode)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("معرفی (۱۰٪ تخفیف)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            DescriptionBlock(
                                about = series.about,
                                description = series.description,
                                descriptionTr = series.descriptionTr,
                                tags = series.tags
                            )

                            if (seasons.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("فصل‌ها و قسمت‌ها:", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    seasons.forEachIndexed { idx, season ->
                                        FilterChip(
                                            selected = idx == state.selectedSeasonIndex,
                                            onClick = { viewModel.selectSeason(idx) },
                                            label = {
                                                Text(
                                                    text = "${season.title} (${AzFormatters.toFaDigits(season.episodes.size)})",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PrimeBlue,
                                                selectedLabelColor = Color.White,
                                                containerColor = PrimeSurface,
                                                labelColor = TextSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeSeason != null) {
                        itemsIndexed(activeSeason.episodes.orEmpty(), key = { idx, ep -> "ep_${ep.id}_$idx" }) { _, ep ->
                            EpisodeListRow(
                                episode = ep,
                                onClick = {
                                    if (ep.status != "COMING_SOON") {
                                        onPlayEpisode(series.slug, activeSeason.id, ep.id)
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Live Detail Screen ────────────────────────────────────────────────────────

@Composable
fun AzLiveDetailScreen(
    slug: String,
    onBack: () -> Unit,
    onPlayLive: (String) -> Unit,
    viewModel: AzLiveDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(slug) { viewModel.load(slug) }
    val uiState by viewModel.uiState.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(PrimeBg)) {
        when (val state = uiState) {
            is AzLiveDetailUiState.Loading -> AzLoadingState()
            is AzLiveDetailUiState.Error -> AzErrorState(state.message, onRetry = { viewModel.load(slug) })
            is AzLiveDetailUiState.Success -> {
                val live = state.live
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item {
                        DetailHeroBanner(
                            bannerUrl = state.bannerUrl,
                            posterUrl = state.posterUrl,
                            ageClass = live.ageClass,
                            status = live.state,
                            onBack = onBack
                        )
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(live.title, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onPlayLive(live.slug) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimeBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("پخش زنده آنلاین", color = Color.White, fontWeight = FontWeight.Bold)
                                }

                                SaveActionButton(
                                    isSaved = state.isSaved,
                                    loading = false,
                                    onClick = { viewModel.toggleSave() }
                                )
                            }

                            DescriptionBlock(
                                about = null,
                                description = live.description,
                                descriptionTr = live.descriptionTr,
                                tags = emptyList()
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Shared Detail Subcomponents ───────────────────────────────────────────────

@Composable
private fun DetailHeroBanner(
    bannerUrl: String?,
    posterUrl: String?,
    ageClass: String?,
    status: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { DeviceCapabilities.isTv(context) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isTv) 320.dp else 250.dp)
            .background(PrimeSurface)
    ) {
        AsyncImage(
            model = bannerUrl ?: posterUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PrimeBg.copy(alpha = 0.35f),
                            Color.Transparent,
                            PrimeBg
                        )
                    )
                )
        )

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(14.dp)
                .align(Alignment.TopStart)
                .clip(RoundedCornerShape(12.dp))
                .background(PrimeBgDeep.copy(alpha = 0.75f))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = TextPrimary)
        }

        val ageText = AzFormatters.formatAgeClass(ageClass)
        if (ageText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(14.dp)
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PrimeBlue)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(ageText, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MetadataChipsRow(
    genres: List<AzGenreDto>,
    releaseDate: Int?,
    imdbRating: Double?,
    durationInMinutes: Long?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val rating = AzFormatters.formatRating(imdbRating)
        if (rating.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PrimeSurface)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(14.dp))
                Text(rating, color = RatingGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (releaseDate != null && releaseDate > 0) {
            MetaChip(AzFormatters.toFaDigits(releaseDate))
        }

        val duration = AzFormatters.formatDuration(durationInMinutes)
        if (duration.isNotEmpty()) {
            MetaChip(duration)
        }

        genres.forEach { g ->
            MetaChip(g.name)
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(PrimeSurfaceHigh)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun SaveActionButton(
    isSaved: Boolean,
    loading: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !loading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSaved) PrimeBlue.copy(alpha = 0.18f) else PrimeSurface
        ),
        modifier = Modifier.height(48.dp)
    ) {
        Icon(
            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            contentDescription = null,
            tint = if (isSaved) AzPrimaryLight else TextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (isSaved) "ذخیره شده" else "افزودن به لیست من",
            color = if (isSaved) AzPrimaryLight else TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DescriptionBlock(
    about: String?,
    description: String?,
    descriptionTr: String?,
    tags: List<AzTagDto>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!about.isNullOrBlank()) {
            Text("درباره:", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(about, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
        }
        if (!description.isNullOrBlank()) {
            Text("توضیحات:", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(description, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
        }
        if (!descriptionTr.isNullOrBlank()) {
            Text("توضیحات ترکی:", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(descriptionTr, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
        }
        if (tags.isNotEmpty()) {
            Text("کلمات کلیدی:", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, BadgeOutline, RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(tag.name, color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeListRow(
    episode: AzEpisodeDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val comingSoon = episode.status == "COMING_SOON"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) PrimeSurfaceHigh else PrimeSurface)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) PrimeBlue else BadgeOutline,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(enabled = !comingSoon, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = if (comingSoon) TextTertiary else PrimeBlue
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val epLabel = if (episode.episodeNumber != null) {
                    "${episode.title} (قسمت ${AzFormatters.toFaDigits(episode.episodeNumber)})"
                } else episode.title
                Text(
                    text = epLabel,
                    color = if (comingSoon) TextTertiary else TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val dur = AzFormatters.formatDuration(episode.durationInMinutes)
                if (dur.isNotEmpty()) {
                    Text(dur, color = TextTertiary, fontSize = 11.sp)
                }
            }
        }

        if (comingSoon) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(RatingGold.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("بزودی", color = RatingGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
