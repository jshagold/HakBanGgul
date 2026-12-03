package com.hak.hakbanggul.feature.homewidget.domain

import com.hak.hakbanggul.feature.marketdata.domain.ObserveRefreshStateUseCase
import com.hak.hakbanggul.feature.marketdata.domain.RefreshCondition
import com.hak.hakbanggul.feature.marketdata.domain.RefreshRequestResult
import com.hak.hakbanggul.feature.marketdata.domain.RequestRefreshUseCase
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

// 위젯이 시장 분위기에 받아 달라고 청하는 곳. 앱 전체에 하나다.
// 조건(6시간, 1분, 키)을 따지는 것과 받기를 겹쳐 시작하지 않는 것은 시장 분위기가 한다.
@Singleton
class WidgetRefreshCoordinator @Inject constructor(
    private val requestRefresh: RequestRefreshUseCase,
    private val observeRefreshState: ObserveRefreshStateUseCase,
) {
    // 새로 고침을 눌러 받는 중인지. 메모리에만 둔다. 저장하면 받는 도중에 앱이 꺼졌을 때 참인 채로 남는다.
    private val _isManualRefreshing = MutableStateFlow(false)
    val isManualRefreshing: StateFlow<Boolean> = _isManualRefreshing.asStateFlow()

    // 지금 눌러 받는 중을 참으로 바꾼 청의 표. 자기가 참으로 바꾼 것만 거짓으로 돌리게 한다. lock 안에서만 읽고 쓴다.
    private val lock = Any()
    private var owner: Any? = null

    // 까닭에 맞는 조건으로 청하고, 그것이 돌아올 때까지 기다린 뒤 돌아온다.
    // 취소가 아닌 예외는 밖으로 던지지 않는다.
    suspend fun request(trigger: WidgetRefreshTrigger) {
        when (trigger) {
            WidgetRefreshTrigger.FIRST_PLACED -> requestQuietly(RefreshCondition.WHEN_STALE)
            WidgetRefreshTrigger.PERIODIC -> requestQuietly(RefreshCondition.WHEN_KEYS_AVAILABLE)
            WidgetRefreshTrigger.MANUAL -> requestManual()
            // 앱을 바꾼 때는 놓은 때와 같이 오래되었을 때만 받고, 눌러 받는 중을 바꾸지 않는다.
            WidgetRefreshTrigger.APP_UPDATED -> requestQuietly(RefreshCondition.WHEN_STALE)
        }
    }

    // 눌러 받는 중이면 아무것도 하지 않는다. 보고 바꾸는 것을 한 번에 해 두 누름이 함께 와도 하나만 청한다.
    // 눌러 받는 중은 전체 시장의 값을 받은 때(이미 받은 뒤 누르면 1초 뒤), 또는 청이 돌아온 때(받지 않았으면 1초 뒤)
    // 가운데 먼저 오는 때에 푼다. 청은 받기가 끝날 때까지 기다렸다 돌아온다. 어떻게 끝나든 푼다.
    private suspend fun requestManual() {
        val token = acquire() ?: return
        try {
            coroutineScope {
                val atPress = observeRefreshState().first()
                if (atPress.isRefreshing && atPress.broadMarketReceived) {
                    // 이미 전체 시장의 값을 받은 받기에 합쳐진다. 진행 표시는 잠깐만 보인다.
                    launch {
                        delay(HOLD_MILLIS)
                        release(token)
                    }
                    requestQuietly(RefreshCondition.WHEN_NOT_RECENTLY_STARTED)
                } else {
                    val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
                        observeRefreshState().first { it.isRefreshing && it.broadMarketReceived }
                        release(token)
                    }
                    val result = requestQuietly(RefreshCondition.WHEN_NOT_RECENTLY_STARTED)
                    watcher.cancel()
                    if (result == RefreshRequestResult.SKIPPED) delay(HOLD_MILLIS)
                    release(token)
                }
            }
        } finally {
            withContext(NonCancellable) { release(token) }
        }
    }

    // 눌러 받는 중이 거짓이면 참으로 바꾸고 이 청의 표를 돌려준다. 이미 참이면 null이다.
    private fun acquire(): Any? = synchronized(lock) {
        if (_isManualRefreshing.value) return null
        Any().also {
            owner = it
            _isManualRefreshing.value = true
        }
    }

    // 이 청이 참으로 바꾼 것일 때만 거짓으로 돌린다. 다른 누름이 다시 참으로 바꿨으면 건드리지 않는다.
    private fun release(token: Any) = synchronized(lock) {
        if (owner === token) {
            owner = null
            _isManualRefreshing.value = false
        }
    }

    // 취소가 아닌 예외는 결과 없음(null)으로 돌려준다.
    private suspend fun requestQuietly(condition: RefreshCondition): RefreshRequestResult? =
        try {
            requestRefresh(condition)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    private companion object {
        // 받지 않았을 때, 이미 전체 시장의 값을 받은 받기에 합쳐질 때 진행 표시를 보여 두는 시간
        const val HOLD_MILLIS = 1_000L
    }
}
