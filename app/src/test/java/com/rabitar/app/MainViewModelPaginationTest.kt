package com.rabitar.app

import com.rabitar.app.data.network.ConnectivityObserver
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.viewmodel.FeedPaginationState
import com.rabitar.app.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainViewModelPaginationTest {

    private class FakeConnectivityObserver(initialOnline: Boolean) : ConnectivityObserver {
        private val _isOnline = MutableStateFlow(initialOnline)
        override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

        var nextRefreshResult: Boolean = initialOnline
        var refreshCallCount: Int = 0
            private set

        fun emit(online: Boolean) {
            _isOnline.value = online
        }

        override fun refresh(): Boolean {
            refreshCallCount += 1
            _isOnline.value = nextRefreshResult
            return nextRefreshResult
        }
    }

    @Test
    fun feedPagination_initialState_respectsPageSize() {
        val defaultState = FeedPaginationState()
        assertEquals(FeedPaginationState.DEFAULT_PAGE_SIZE, defaultState.pageSize)
        assertEquals(FeedPaginationState.DEFAULT_PAGE_SIZE, defaultState.visibleCount)

        val customState = FeedPaginationState(pageSize = 5, visibleCount = 5)
        assertEquals(5, customState.pageSize)
        assertEquals(5, customState.visibleCount)
    }

    @Test
    fun feedPagination_hasMore_reportsAccurately() {
        val state = FeedPaginationState(pageSize = 10, visibleCount = 10)
        assertFalse(state.hasMore(0))
        assertFalse(state.hasMore(5))
        assertFalse(state.hasMore(10))
        assertTrue(state.hasMore(11))
    }

    @Test
    fun feedPagination_loadMore_advancesByPageSizeAndClampsToTotal() {
        var state = FeedPaginationState(pageSize = 4, visibleCount = 4)
        assertTrue(state.hasMore(10))

        state = state.loadMore(totalCount = 10)
        assertEquals(8, state.visibleCount)
        assertTrue(state.hasMore(10))

        state = state.loadMore(totalCount = 10)
        assertEquals(10, state.visibleCount)
        assertFalse(state.hasMore(10))

        state = state.loadMore(totalCount = 10)
        assertEquals(10, state.visibleCount)
    }

    @Test
    fun feedPagination_loadMore_whenTotalSmallerThanPageSize_keepsPageSize() {
        val state = FeedPaginationState(pageSize = 6, visibleCount = 6)
        val next = state.loadMore(totalCount = 3)
        assertEquals(6, next.visibleCount)
        assertFalse(next.hasMore(3))
    }

    @Test
    fun feedPagination_loadMore_whenTotalIsZero_returnsPageSize() {
        val state = FeedPaginationState(pageSize = 5, visibleCount = 15)
        val next = state.loadMore(totalCount = 0)
        assertEquals(5, next.visibleCount)
    }

    @Test
    fun feedPagination_reset_restoresInitialPageSize() {
        val expanded = FeedPaginationState(pageSize = 4, visibleCount = 12)
        val reset = expanded.reset()
        assertEquals(4, reset.pageSize)
        assertEquals(4, reset.visibleCount)
    }

    @Test
    fun resolveLoadState_coversAllConnectivityAndContentCombinations() {
        val viewModel = MainViewModel()

        assertEquals(
            UiLoadState.Loading,
            viewModel.resolveLoadState(isOnline = false, hasItems = false, isLoading = true, hasError = true)
        )
        assertEquals(
            UiLoadState.Offline,
            viewModel.resolveLoadState(isOnline = false, hasItems = true, isLoading = false, hasError = true)
        )
        assertEquals(
            UiLoadState.Error,
            viewModel.resolveLoadState(isOnline = true, hasItems = true, isLoading = false, hasError = true)
        )
        assertEquals(
            UiLoadState.Offline,
            viewModel.resolveLoadState(isOnline = false, hasItems = false)
        )
        assertEquals(
            UiLoadState.Content,
            viewModel.resolveLoadState(isOnline = false, hasItems = true)
        )
        assertEquals(
            UiLoadState.Empty,
            viewModel.resolveLoadState(isOnline = true, hasItems = false)
        )
        assertEquals(
            UiLoadState.Content,
            viewModel.resolveLoadState(isOnline = true, hasItems = true)
        )
    }

    @Test
    fun connectivityObserver_updatesIsOnlineAndRefreshConnectivity() {
        val fakeObserver = FakeConnectivityObserver(initialOnline = true)
        val viewModel = MainViewModel(connectivityObserver = fakeObserver)

        assertTrue(viewModel.isOnline.value)

        fakeObserver.emit(false)
        assertFalse(viewModel.isOnline.value)

        fakeObserver.nextRefreshResult = true
        assertTrue(viewModel.refreshConnectivity())
        assertTrue(viewModel.isOnline.value)
        assertEquals(1, fakeObserver.refreshCallCount)

        fakeObserver.nextRefreshResult = false
        assertFalse(viewModel.refreshConnectivity())
        assertFalse(viewModel.isOnline.value)
        assertEquals(2, fakeObserver.refreshCallCount)
    }

    @Test
    fun nullConnectivityObserver_defaultsToOnline() {
        val viewModel = MainViewModel(connectivityObserver = null)
        assertTrue(viewModel.isOnline.value)
        assertTrue(viewModel.refreshConnectivity())
    }

    @Test
    fun viewModelPaginationHelpers_loadMoreAndReset() {
        val viewModel = MainViewModel()

        viewModel.loadMoreBatch(totalCount = 25)
        assertEquals(20, viewModel.batchPagination.visibleCount)

        viewModel.loadMoreTracker(totalCount = 15)
        assertEquals(15, viewModel.trackerPagination.visibleCount)

        viewModel.resetPagination()
        assertEquals(FeedPaginationState.DEFAULT_PAGE_SIZE, viewModel.deckPagination.visibleCount)
        assertEquals(FeedPaginationState.DEFAULT_PAGE_SIZE, viewModel.batchPagination.visibleCount)
        assertEquals(FeedPaginationState.DEFAULT_PAGE_SIZE, viewModel.trackerPagination.visibleCount)
    }
}
