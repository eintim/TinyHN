package de.eintim.tinyhn.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.remote.interactions.RemoteActivityHelper
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import de.eintim.tinyhn.R
import de.eintim.tinyhn.data.HnStory
import de.eintim.tinyhn.presentation.theme.TinyHNTheme
import java.util.concurrent.Executor
import java.util.concurrent.Executors

private val remoteActivityExecutor: Executor = Executors.newSingleThreadExecutor()

private fun Context.openBrowseUrlOnPhone(url: String) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse(url)
        addCategory(Intent.CATEGORY_BROWSABLE)
    }
    val helper = RemoteActivityHelper(this, remoteActivityExecutor)
    try {
        Futures.addCallback(
            helper.startRemoteActivity(intent, null),
            object : FutureCallback<Void> {
                override fun onSuccess(result: Void?) {}

                override fun onFailure(t: Throwable) {}
            },
            ContextCompat.getMainExecutor(this)
        )
    } catch (_: IllegalArgumentException) {
        // Intent did not meet RemoteActivityHelper requirements.
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TinyHNApp()
        }
    }
}

@Composable
fun TinyHNApp(viewModel: TopStoriesViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedStory by remember { mutableStateOf<HnStory?>(null) }

    TinyHNTheme {
        AppScaffold {
            val story = selectedStory
            if (story != null) {
                StoryDetailScreen(
                    story = story,
                    onBack = { selectedStory = null }
                )
            } else {
                when (val state = uiState) {
                    is TopStoriesUiState.Loading -> LoadingScreen()
                    is TopStoriesUiState.Error -> ErrorScreen(
                        message = state.message,
                        onRetry = viewModel::loadStories
                    )
                    is TopStoriesUiState.Success -> StoriesScreen(
                        stories = state.stories,
                        isLoadingMore = state.isLoadingMore,
                        hasMore = state.hasMore,
                        onLoadMore = viewModel::loadMore,
                        onStoryClick = { selectedStory = it }
                    )
                }
            }
        }
    }
}

@Composable
fun LoadingScreen() {
    ScreenScaffold {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                Text(
                    text = stringResource(R.string.loading),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun ErrorScreen(message: String, onRetry: () -> Unit) {
    ScreenScaffold {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Button(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    }
}

@Composable
fun StoriesScreen(
    stories: List<HnStory>,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onStoryClick: (HnStory) -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            if (hasMore) {
                EdgeButton(
                    onClick = onLoadMore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    if (isLoadingMore) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    } else {
                        Text(stringResource(R.string.more))
                    }
                }
            }
        }
    ) { contentPadding ->
        TransformingLazyColumn(
            contentPadding = contentPadding,
            state = listState
        ) {
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec)
                ) {
                    Text(text = stringResource(R.string.top_stories))
                }
            }
            items(stories, key = { it.id }) { story ->
                StoryCard(
                    story = story,
                    onClick = { onStoryClick(story) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }
        }
    }
}

@Composable
fun StoryCard(
    story: HnStory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        transformation = transformation
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = story.title ?: "",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    R.string.story_meta,
                    story.score,
                    story.by ?: "unknown",
                    story.descendants
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StoryDetailScreen(
    story: HnStory,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(stringResource(R.string.back))
            }
        }
    ) { contentPadding ->
        TransformingLazyColumn(
            contentPadding = contentPadding,
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec)
                ) {
                    Text(
                        text = story.title ?: "",
                        textAlign = TextAlign.Center
                    )
                }
            }
            item {
                Text(
                    text = stringResource(
                        R.string.story_meta,
                        story.score,
                        story.by ?: "unknown",
                        story.descendants
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val articleUrl = story.url
            if (articleUrl != null) {
                item {
                    Button(
                        onClick = { context.openBrowseUrlOnPhone(articleUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                    ) {
                        Text(stringResource(R.string.open_article))
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val url = "https://news.ycombinator.com/item?id=${story.id}"
                        context.openBrowseUrlOnPhone(url)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text(stringResource(R.string.open_comments))
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
fun LoadingPreview() {
    TinyHNTheme {
        AppScaffold {
            LoadingScreen()
        }
    }
}

@WearPreviewDevices
@Composable
fun ErrorPreview() {
    TinyHNTheme {
        AppScaffold {
            ErrorScreen(message = "Network error", onRetry = {})
        }
    }
}

@WearPreviewDevices
@Composable
fun StoriesPreview() {
    val sampleStories = listOf(
        HnStory(id = 1, title = "Show HN: Something cool", by = "user1", score = 142, descendants = 45, type = "story"),
        HnStory(id = 2, title = "A very long title that should wrap", by = "user2", score = 89, descendants = 23, type = "story")
    )
    TinyHNTheme {
        AppScaffold {
            StoriesScreen(
                stories = sampleStories,
                isLoadingMore = false,
                hasMore = true,
                onLoadMore = {},
                onStoryClick = {}
            )
        }
    }
}

@WearPreviewDevices
@Composable
fun StoryDetailPreview() {
    val sampleStory = HnStory(
        id = 12345,
        title = "Show HN: A cool new project with a long title",
        by = "user123",
        score = 142,
        descendants = 45,
        url = "https://example.com",
        type = "story"
    )
    TinyHNTheme {
        AppScaffold {
            StoryDetailScreen(
                story = sampleStory,
                onBack = {}
            )
        }
    }
}
