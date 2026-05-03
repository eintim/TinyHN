package de.eintim.tinyhn.presentation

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import de.eintim.tinyhn.R
import de.eintim.tinyhn.data.HnStory
import de.eintim.tinyhn.presentation.theme.TinyHNTheme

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

    TinyHNTheme {
        AppScaffold {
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
                    onLoadMore = viewModel::loadMore
                )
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
    onLoadMore: () -> Unit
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
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation
) {
    Card(
        onClick = { },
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
                onLoadMore = {}
            )
        }
    }
}
