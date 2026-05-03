package de.eintim.tinyhn.tile

import android.content.Context
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.ResourceBuilders.Resources
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography.BODY_SMALL
import androidx.wear.protolayout.material3.Typography.TITLE_SMALL
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.RequestBuilders.ResourcesRequest
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import androidx.wear.tiles.tooling.preview.Preview
import androidx.wear.tiles.tooling.preview.TilePreviewData
import androidx.wear.tooling.preview.devices.WearDevices
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import de.eintim.tinyhn.R
import de.eintim.tinyhn.data.HnRepository
import de.eintim.tinyhn.data.HnStory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val RESOURCES_VERSION = "0"
private val FRESHNESS_INTERVAL = TimeUnit.MINUTES.toMillis(30)

class MainTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repository = HnRepository()

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val future = SettableFuture.create<TileBuilders.Tile>()
        serviceScope.launch {
            val result = repository.loadRandomTopStory()
            val tile = result.fold(
                onSuccess = { story -> storyTile(requestParams, this@MainTileService, story) },
                onFailure = { errorTile(requestParams, this@MainTileService) }
            )
            future.set(tile)
        }
        return future
    }

    override fun onTileResourcesRequest(requestParams: ResourcesRequest): ListenableFuture<Resources> =
        Futures.immediateFuture(resources())

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}

private fun resources(): Resources {
    return Resources.Builder()
        .setVersion(RESOURCES_VERSION)
        .build()
}

private fun storyTile(
    requestParams: RequestBuilders.TileRequest,
    context: Context,
    story: HnStory
): TileBuilders.Tile {
    return TileBuilders.Tile.Builder()
        .setResourcesVersion(RESOURCES_VERSION)
        .setFreshnessIntervalMillis(FRESHNESS_INTERVAL)
        .setTileTimeline(
            TimelineBuilders.Timeline.fromLayoutElement(
                materialScope(context, requestParams.deviceConfiguration) {
                    primaryLayout(
                        titleSlot = { text(context.getString(R.string.app_name).layoutString) },
                        mainSlot = { storyContent(context, story) }
                    )
                }
            )
        )
        .build()
}

private fun MaterialScope.storyContent(context: Context, story: HnStory): LayoutElement {
    return Column.Builder()
        .addContent(
            text(
                (story.title ?: "").layoutString,
                typography = TITLE_SMALL,
                maxLines = 3
            )
        )
        .addContent(Spacer.Builder().setHeight(dp(4f)).build())
        .addContent(
            text(
                context.getString(R.string.tile_story_meta, story.score, story.by ?: "?").layoutString,
                typography = BODY_SMALL,
                color = LayoutColor(0xFFAAAAAA.toInt())
            )
        )
        .build()
}

private fun errorTile(
    requestParams: RequestBuilders.TileRequest,
    context: Context
): TileBuilders.Tile {
    return TileBuilders.Tile.Builder()
        .setResourcesVersion(RESOURCES_VERSION)
        .setFreshnessIntervalMillis(TimeUnit.MINUTES.toMillis(5))
        .setTileTimeline(
            TimelineBuilders.Timeline.fromLayoutElement(
                materialScope(context, requestParams.deviceConfiguration) {
                    primaryLayout(
                        titleSlot = { text(context.getString(R.string.app_name).layoutString) },
                        mainSlot = {
                            text(
                                context.getString(R.string.tile_error).layoutString,
                                typography = BODY_SMALL
                            )
                        }
                    )
                }
            )
        )
        .build()
}

@Preview(device = WearDevices.SMALL_ROUND)
@Preview(device = WearDevices.LARGE_ROUND)
fun tilePreview(context: Context) = TilePreviewData(onTileResourceRequest = { resources() }) {
    storyTile(
        it,
        context,
        HnStory(
            id = 1,
            title = "Show HN: A cool new project",
            by = "user123",
            score = 142,
            descendants = 45,
            type = "story"
        )
    )
}

@Preview(device = WearDevices.SMALL_ROUND)
fun tileErrorPreview(context: Context) = TilePreviewData(onTileResourceRequest = { resources() }) {
    errorTile(it, context)
}