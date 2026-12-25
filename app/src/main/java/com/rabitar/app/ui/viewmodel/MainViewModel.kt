package com.rabitar.app.ui.viewmodel

import com.rabitar.app.data.model.Job
import com.rabitar.app.data.network.ConnectivityObserver
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.UiLoadState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class FeedPaginationState(
    val pageSize: Int = DEFAULT_PAGE_SIZE,
    val visibleCount: Int = DEFAULT_PAGE_SIZE
) {
    fun hasMore(totalCount: Int): Boolean = visibleCount < totalCount

    fun loadMore(totalCount: Int): FeedPaginationState {
        val safePageSize = pageSize.coerceAtLeast(1)
        if (totalCount <= 0) return copy(visibleCount = safePageSize)
        val maxVisible = totalCount.coerceAtLeast(safePageSize)
        return copy(visibleCount = (visibleCount + safePageSize).coerceAtMost(maxVisible))
    }

    fun reset(): FeedPaginationState = copy(visibleCount = pageSize.coerceAtLeast(1))

    companion object {
        const val DEFAULT_PAGE_SIZE = 10
    }
}

class MainViewModel(
    private val connectivityObserver: ConnectivityObserver? = null
) {
    val jobs: List<Job> get() = JobRepository.jobs

    val isOnline: StateFlow<Boolean> =
        connectivityObserver?.isOnline ?: MutableStateFlow(true).asStateFlow()

    var deckPagination: FeedPaginationState = FeedPaginationState()
        private set

    var batchPagination: FeedPaginationState = FeedPaginationState()
        private set

    var trackerPagination: FeedPaginationState = FeedPaginationState()
        private set

    fun onToggleSave(jobId: String) {
        JobRepository.toggleSave(jobId)
    }

    fun onStartAutoApply(job: Job) {
        JobRepository.startAutoApply(job)
    }

    fun refreshConnectivity(): Boolean = connectivityObserver?.refresh() ?: true

    fun resolveLoadState(
        isOnline: Boolean,
        hasItems: Boolean,
        isLoading: Boolean = false,
        hasError: Boolean = false
    ): UiLoadState = when {
        isLoading -> UiLoadState.Loading
        hasError -> if (!isOnline) UiLoadState.Offline else UiLoadState.Error
        !isOnline && !hasItems -> UiLoadState.Offline
        !hasItems -> UiLoadState.Empty
        else -> UiLoadState.Content
    }

    fun loadMoreBatch(totalCount: Int = jobs.size) {
        batchPagination = batchPagination.loadMore(totalCount)
    }

    fun loadMoreTracker(totalCount: Int = JobRepository.applications.size) {
        trackerPagination = trackerPagination.loadMore(totalCount)
    }

    fun resetPagination() {
        deckPagination = deckPagination.reset()
        batchPagination = batchPagination.reset()
        trackerPagination = trackerPagination.reset()
    }
}
