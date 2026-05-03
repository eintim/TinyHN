package de.eintim.tinyhn.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class HnRepository(
    private val api: HackerNewsApi = HackerNewsApi(),
) {
    private var storyIds: List<Long> = emptyList()
    private var loadedStories: MutableList<HnStory> = mutableListOf()
    private var currentOffset = 0

    suspend fun loadInitial(): Result<List<HnStory>> {
        return try {
            storyIds = api.getTopStoryIds().take(MAX_STORIES)
            loadedStories.clear()
            currentOffset = 0
            loadNextBatch()
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadMore(): Result<List<HnStory>> {
        return loadNextBatch()
    }

    val hasMore: Boolean
        get() = currentOffset < storyIds.size

    private suspend fun loadNextBatch(): Result<List<HnStory>> = coroutineScope {
        try {
            val idsToLoad = storyIds
                .asSequence()
                .drop(currentOffset)
                .take(BATCH_SIZE)
                .toList()

            if (idsToLoad.isEmpty()) {
                return@coroutineScope Result.success(loadedStories.toList())
            }

            val newStories = idsToLoad
                .map { id -> async { api.getStory(id) } }
                .awaitAll()
                .filterNotNull()
                .filter { it.isValid }

            loadedStories.addAll(newStories)
            currentOffset += idsToLoad.size

            Result.success(loadedStories.toList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadRandomTopStory(): Result<HnStory> {
        return try {
            val ids = api.getTopStoryIds().take(RANDOM_POOL_SIZE).shuffled()
            for (id in ids) {
                val story = api.getStory(id)
                if ((story != null) && story.isValid) {
                    return Result.success(story)
                }
            }
            Result.failure(Exception("No valid story found"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val MAX_STORIES = 10
        private const val BATCH_SIZE = MAX_STORIES
        private const val RANDOM_POOL_SIZE = 50
    }
}
