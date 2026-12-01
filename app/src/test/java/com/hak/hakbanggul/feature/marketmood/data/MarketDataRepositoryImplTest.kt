package com.hak.hakbanggul.feature.marketmood.data

import com.hak.hakbanggul.feature.marketmood.domain.RefreshStamp
import com.hak.hakbanggul.core.database.DailyValueDao
import com.hak.hakbanggul.core.database.DailyValueEntity
import com.hak.hakbanggul.core.database.SyncStampDao
import com.hak.hakbanggul.core.database.SyncStampEntity
import com.hak.hakbanggul.core.database.TransactionRunner
import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.core.network.SourceCallExecutor
import com.hak.hakbanggul.core.network.SourceResponseClassifier
import com.hak.hakbanggul.feature.marketmood.domain.StoredMarketData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

class MarketDataRepositoryImplTest {

    // 호출마다 트랜잭션 안이었는지 함께 적는 가짜 DB

    private var inTransaction = false
    private val calls = mutableListOf<Pair<String, Boolean>>()

    private inner class FakeDailyValueDao : DailyValueDao {
        val rows = MutableStateFlow<List<DailyValueEntity>>(emptyList())
        var failOnObserve = false
        var failOnDeleteAll = false
        var deleteAllCalls = 0

        override fun observeAll(): Flow<List<DailyValueEntity>> =
            if (failOnObserve) flow { throw IllegalStateException("읽기 실패") } else rows

        override suspend fun deleteBySeries(seriesId: String) {
            calls += "deleteBySeries:$seriesId" to inTransaction
            rows.update { list -> list.filterNot { it.seriesId == seriesId } }
        }

        override suspend fun insertAll(rows: List<DailyValueEntity>) {
            calls += "insertAll" to inTransaction
            this.rows.update { it + rows }
        }

        override suspend fun deleteAll() {
            deleteAllCalls++
            if (failOnDeleteAll) throw IllegalStateException("지우기 실패")
            rows.value = emptyList()
        }
    }

    private inner class FakeSyncStampDao : SyncStampDao {
        val stamps = MutableStateFlow<Map<String, Long>>(emptyMap())
        var failOnDeleteAll = false
        var failOnObserve = false
        var failOnUpsert = false
        var failOnGetByPrefix = false
        var deleteAllCalls = 0

        // Room처럼 어느 이름의 행이 바뀌든 다시 내보낸다(같은 값이어도).
        override fun observe(name: String): Flow<Long?> =
            if (failOnObserve) flow { throw IllegalStateException("읽기 실패") } else stamps.map { it[name] }

        override suspend fun getByPrefix(prefix: String): List<SyncStampEntity> {
            if (failOnGetByPrefix) throw IllegalStateException("읽기 실패")
            return stamps.value.filterKeys { it.startsWith(prefix) }.map { (name, millis) -> SyncStampEntity(name, millis) }
        }

        override suspend fun upsert(stamp: SyncStampEntity) {
            if (failOnUpsert) throw IllegalStateException("쓰기 실패")
            calls += "upsert" to inTransaction
            stamps.update { it + (stamp.name to stamp.timestampMillis) }
        }

        override suspend fun deleteAll() {
            deleteAllCalls++
            if (failOnDeleteAll) throw IllegalStateException("지우기 실패")
            stamps.value = emptyMap()
        }
    }

    private inner class FakeTransactionRunner : TransactionRunner {
        var runCalls = 0
        var failure: Exception? = null

        override suspend fun <T> run(block: suspend () -> T): T {
            runCalls++
            failure?.let { throw it }
            inTransaction = true
            try {
                return block()
            } finally {
                inTransaction = false
            }
        }
    }

    // 저장과 읽기 테스트에서는 요청을 보내지 않는다.
    private val unusedTwelveData = object : TwelveDataTimeSeriesApi {
        override suspend fun timeSeries(symbol: String, startDate: String, interval: String, outputSize: Int): Response<ResponseBody> =
            error("쓰지 않음")
    }
    private val unusedFred = object : FredObservationsApi {
        override suspend fun observations(seriesId: String, observationStart: String, fileType: String): Response<ResponseBody> =
            error("쓰지 않음")
    }

    private val dailyDao = FakeDailyValueDao()
    private val stampDao = FakeSyncStampDao()
    private val runner = FakeTransactionRunner()
    private val repository = MarketDataRepositoryImpl(
        unusedTwelveData,
        unusedFred,
        SourceCallExecutor(SourceResponseClassifier()),
        MarketResponseMapper(Json { ignoreUnknownKeys = true }),
        dailyDao,
        stampDao,
        runner,
    )

    private fun row(series: String, date: String, value: Double) = DailyValueEntity(series, date, value)

    private fun value(date: String, value: Double) = DailyValue(LocalDate.parse(date), value)

    // R-54

    @Test
    fun `R-54 넘긴 시리즈는 통째로 바뀌고 다른 시리즈는 그대로다`() = runTest {
        dailyDao.rows.value = listOf(
            row("SPY", "2026-11-19", 100.0),
            row("SPY", "2026-11-20", 100.0),
            row("QQQ", "2026-11-20", 100.0),
        )

        repository.save(mapOf("SPY" to listOf(value("2026-11-20", 101.0), value("2026-11-23", 102.0))), Instant.parse("2026-11-24T01:00:00Z"), emptyMap())

        assertEquals(
            listOf(row("SPY", "2026-11-20", 101.0), row("SPY", "2026-11-23", 102.0)),
            dailyDao.rows.value.filter { it.seriesId == "SPY" }.sortedBy { it.date },
        )
        assertEquals(listOf(row("QQQ", "2026-11-20", 100.0)), dailyDao.rows.value.filter { it.seriesId == "QQQ" })
    }

    // R-55 한 번에 저장

    @Test
    fun `R-55 R-109 지우기, 넣기, 받은 때 적기가 모두 한 트랜잭션 안에서 불리고 시리즈마다 받은 때가 적힌다`() = runTest {
        dailyDao.rows.value = listOf(row("SPY", "2026-11-20", 100.0), row("QQQ", "2026-11-20", 100.0))

        repository.save(
            mapOf(
                "SPY" to listOf(value("2026-11-23", 102.0)),
                "QQQ" to listOf(value("2026-11-23", 103.0)),
            ),
            Instant.parse("2026-11-24T01:00:00Z"),
            emptyMap(),
        )

        assertEquals(1, runner.runCalls)
        assertEquals(
            listOf(row("QQQ", "2026-11-23", 103.0), row("SPY", "2026-11-23", 102.0)),
            dailyDao.rows.value.sortedBy { it.seriesId },
        )
        assertEquals(2, calls.count { it.first == "upsert" })
        assertEquals(setOf("deleteBySeries:SPY", "deleteBySeries:QQQ", "insertAll", "upsert"), calls.map { it.first }.toSet())
        assertTrue(calls.all { it.second })
        assertEquals(1795482000000L, stampDao.stamps.value["market_mood_fetched:SPY"])
        assertEquals(1795482000000L, stampDao.stamps.value["market_mood_fetched:QQQ"])
    }

    @Test
    fun `R-109 저장한 받은 때를 읽고 다른 때의 행은 들지 않는다`() = runTest {
        repository.save(mapOf("SPY" to listOf(value("2026-11-23", 102.0)), "QQQ" to listOf(value("2026-11-23", 103.0))), t0100, emptyMap())
        stampDao.stamps.update {
            it + mapOf(
                "market_mood_refresh_started" to 1L,
                "market_mood_refresh_finished" to 2L,
                "twelve_data_last_request" to 3L,
                "market_mood_refresh" to 4L,
            )
        }

        assertEquals(mapOf("SPY" to t0100, "QQQ" to t0100), repository.getFetchedAt())
    }

    @Test
    fun `R-109 같은 시리즈를 다시 저장하면 그 시리즈의 받은 때가 바뀐다`() = runTest {
        repository.save(mapOf("SPY" to listOf(value("2026-11-23", 102.0)), "QQQ" to listOf(value("2026-11-23", 103.0))), t0100, emptyMap())
        repository.save(mapOf("SPY" to listOf(value("2026-11-23", 102.0))), t0105, emptyMap())

        assertEquals(mapOf("SPY" to t0105, "QQQ" to t0100), repository.getFetchedAt())
    }

    @Test
    fun `R-109 받은 때를 읽다가 예외가 나면 예외 없이 빈 맵`() = runTest {
        repository.save(spy, t0100, emptyMap())
        stampDao.failOnGetByPrefix = true

        assertEquals(emptyMap<String, Instant>(), repository.getFetchedAt())
    }

    @Test
    fun `R-48 받은 때의 행만 바뀌거나 세 때를 적어도 받아 둔 값의 Flow는 새 값을 내보내지 않는다`() = runTest {
        stampDao.stamps.value = mapOf("market_mood_refresh" to 1L)
        repository.save(spy, t0100, emptyMap())
        val received = mutableListOf<StoredMarketData>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.observeStored().toList(received) }
        assertEquals(listOf(StoredMarketData(mapOf("SPY" to listOf(value("2026-11-23", 102.0))))), received)

        stampDao.upsert(SyncStampEntity("market_mood_fetched:SPY", t0105.toEpochMilli()))
        repository.saveStamp(RefreshStamp.STARTED, t0100)
        repository.saveStamp(RefreshStamp.TWELVE_DATA_REQUESTED, t0101)
        repository.saveStamp(RefreshStamp.FINISHED, t0102)

        assertEquals(1, received.size)
    }

    @Test
    fun `R-55 트랜잭션이 예외를 던지면 IOException이 난다`() = runTest {
        runner.failure = IllegalStateException("트랜잭션 실패")
        try {
            repository.save(mapOf("SPY" to listOf(value("2026-11-23", 102.0))), t0100, emptyMap())
            fail("IOException이 나야 한다")
        } catch (e: IOException) {
            // 기대한 대로
        }
    }

    // R-56

    @Test
    fun `R-56 읽다가 예외가 나면 두 표를 비우고 받아 둔 값이 없는 것으로 내준다`() = runTest {
        dailyDao.failOnObserve = true

        val stored = repository.observeStored().first()

        assertEquals(StoredMarketData(emptyMap()), stored)
        assertTrue(dailyDao.deleteAllCalls > 0)
        assertTrue(stampDao.deleteAllCalls > 0)
    }

    @Test
    fun `R-56 비우다가 예외가 나도 같은 값을 내준다`() = runTest {
        dailyDao.failOnObserve = true
        dailyDao.failOnDeleteAll = true
        stampDao.failOnDeleteAll = true

        val stored = repository.observeStored().first()

        assertEquals(StoredMarketData(emptyMap()), stored)
    }

    // R-62 마지막으로 받기를 시작한 때

    private val t0100 = Instant.parse("2026-11-24T01:00:00Z")
    private val t0105 = Instant.parse("2026-11-24T01:05:00Z")
    private val spy = mapOf("SPY" to listOf(value("2026-11-23", 102.0)))

    @Test
    fun `R-62 적은 것이 없으면 null`() = runTest {
        assertNull(repository.getStamp(RefreshStamp.STARTED))
    }

    @Test
    fun `R-62 적은 때를 읽고 started 행에 UTC 밀리초로 들어 있다`() = runTest {
        repository.saveStamp(RefreshStamp.STARTED, t0100)

        assertEquals(t0100, repository.getStamp(RefreshStamp.STARTED))
        assertEquals(t0100.toEpochMilli(), stampDao.stamps.value["market_mood_refresh_started"])
    }

    @Test
    fun `R-62 다시 적으면 바뀐다`() = runTest {
        repository.saveStamp(RefreshStamp.STARTED, t0100)
        repository.saveStamp(RefreshStamp.STARTED, t0105)

        assertEquals(t0105, repository.getStamp(RefreshStamp.STARTED))
    }

    @Test
    fun `R-62 시작한 때를 적어도 받은 때는 그대로다`() = runTest {
        repository.save(spy, Instant.parse("2026-11-24T00:00:00Z"), emptyMap())
        repository.saveStamp(RefreshStamp.STARTED, t0100)

        assertEquals(mapOf("SPY" to Instant.parse("2026-11-24T00:00:00Z")), repository.getFetchedAt())
        assertEquals(t0100, repository.getStamp(RefreshStamp.STARTED))
    }

    @Test
    fun `R-62 저장해도 시작한 때는 그대로다`() = runTest {
        repository.saveStamp(RefreshStamp.STARTED, t0100)
        repository.save(spy, Instant.parse("2026-11-24T02:00:00Z"), emptyMap())

        assertEquals(t0100, repository.getStamp(RefreshStamp.STARTED))
    }

    @Test
    fun `R-62 시작한 때를 적어도 observeStored가 더 내보내지 않는다`() = runTest {
        repository.save(spy, Instant.parse("2026-11-24T00:00:00Z"), emptyMap())
        val received = mutableListOf<StoredMarketData>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.observeStored().toList(received) }
        assertEquals(1, received.size)

        repository.saveStamp(RefreshStamp.STARTED, t0100)

        assertEquals(1, received.size)
    }

    @Test
    fun `R-62 읽다가 예외가 나면 예외 없이 null`() = runTest {
        stampDao.failOnObserve = true

        assertNull(repository.getStamp(RefreshStamp.STARTED))
    }

    @Test
    fun `R-62 적다가 예외가 나면 IOException이 난다`() = runTest {
        stampDao.failOnUpsert = true
        try {
            repository.saveStamp(RefreshStamp.STARTED, t0100)
            fail("IOException이 나야 한다")
        } catch (e: IOException) {
            // 기대한 대로
        }
    }

    // R-62, R-103 세 때

    private val t0101 = Instant.parse("2026-11-24T01:01:00Z")
    private val t0102 = Instant.parse("2026-11-24T01:02:00Z")

    @Test
    fun `R-103 세 때를 적고 읽으며 sync_stamps의 이름은 셋이다`() = runTest {
        repository.saveStamp(RefreshStamp.STARTED, t0100)
        repository.saveStamp(RefreshStamp.FINISHED, t0102)
        repository.saveStamp(RefreshStamp.TWELVE_DATA_REQUESTED, t0101)

        assertEquals(t0100, repository.getStamp(RefreshStamp.STARTED))
        assertEquals(t0102, repository.getStamp(RefreshStamp.FINISHED))
        assertEquals(t0101, repository.getStamp(RefreshStamp.TWELVE_DATA_REQUESTED))
        assertEquals(
            mapOf(
                "market_mood_refresh_started" to t0100.toEpochMilli(),
                "market_mood_refresh_finished" to t0102.toEpochMilli(),
                "twelve_data_last_request" to t0101.toEpochMilli(),
            ),
            stampDao.stamps.value,
        )
    }

    @Test
    fun `R-103 같은 때를 두 번 적으면 나중 것이다`() = runTest {
        RefreshStamp.entries.forEach { stamp ->
            repository.saveStamp(stamp, t0100)
            repository.saveStamp(stamp, t0105)
            assertEquals(stamp.name, t0105, repository.getStamp(stamp))
        }
    }

    @Test
    fun `R-103 읽기에 실패하면 null, 쓰기에 실패하면 IOException`() = runTest {
        repository.saveStamp(RefreshStamp.FINISHED, t0100)
        stampDao.failOnObserve = true
        RefreshStamp.entries.forEach { assertNull(it.name, repository.getStamp(it)) }

        stampDao.failOnUpsert = true
        RefreshStamp.entries.forEach { stamp ->
            try {
                repository.saveStamp(stamp, t0100)
                fail("IOException이 나야 한다: $stamp")
            } catch (e: IOException) {
                // 기대한 대로
            }
        }
    }

    @Test
    fun `R-103 세 때를 적어도 받아 둔 값의 Flow는 새 값을 내보내지 않는다`() = runTest {
        repository.save(spy, Instant.parse("2026-11-24T00:00:00Z"), emptyMap())
        val received = mutableListOf<StoredMarketData>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.observeStored().toList(received) }
        assertEquals(1, received.size)

        repository.saveStamp(RefreshStamp.STARTED, t0100)
        repository.saveStamp(RefreshStamp.TWELVE_DATA_REQUESTED, t0101)
        repository.saveStamp(RefreshStamp.FINISHED, t0102)

        assertEquals(1, received.size)
    }

    // 버전업-006: 받은 기간 (R-48, R-55, R-56, R-109, R-143, P-75)

    private val dfii10 = mapOf("DFII10" to listOf(value("2026-11-23", 2.0)))

    @Test
    fun `R-143 R-48 R-55 받은 기간을 값, 받은 때와 같은 트랜잭션 안에서 적고 읽는다`() = runTest {
        repository.save(spy + dfii10, t0100, mapOf("SPY" to 14, "DFII10" to 11))

        assertEquals(1, runner.runCalls)
        assertTrue(calls.all { it.second })
        assertEquals(14L, stampDao.stamps.value["market_mood_fetch_years:SPY"])
        assertEquals(11L, stampDao.stamps.value["market_mood_fetch_years:DFII10"])
        assertEquals(mapOf("SPY" to 14, "DFII10" to 11), repository.getFetchedYears())
    }

    @Test
    fun `R-143 다시 적으면 그 시리즈의 받은 기간만 바뀐다`() = runTest {
        repository.save(spy + dfii10, t0100, mapOf("SPY" to 14, "DFII10" to 11))
        repository.save(spy, t0100, mapOf("SPY" to 6))

        assertEquals(mapOf("SPY" to 6, "DFII10" to 11), repository.getFetchedYears())
    }

    @Test
    fun `R-143 받은 기간에 없는 시리즈는 받은 기간이 그대로다`() = runTest {
        repository.save(spy, t0100, mapOf("SPY" to 14))
        repository.save(spy + mapOf("QQQ" to listOf(value("2026-11-23", 103.0))), t0100, mapOf("QQQ" to 14))

        assertEquals(mapOf("SPY" to 14, "QQQ" to 14), repository.getFetchedYears())
    }

    @Test
    fun `R-109 R-143 받은 때와 받은 기간의 행이 섞이지 않는다`() = runTest {
        repository.save(spy, t0100, mapOf("SPY" to 14))
        stampDao.stamps.update {
            it + mapOf(
                "market_mood_refresh_started" to 1L,
                "market_mood_refresh_finished" to 2L,
                "twelve_data_last_request" to 3L,
                "market_mood_refresh" to 4L,
            )
        }

        assertEquals(mapOf("SPY" to t0100), repository.getFetchedAt())
        assertEquals(mapOf("SPY" to 14), repository.getFetchedYears())
    }

    @Test
    fun `R-56 P-75 받은 기간을 읽다가 예외가 나면 예외 없이 빈 맵`() = runTest {
        repository.save(spy, t0100, mapOf("SPY" to 14))
        stampDao.failOnGetByPrefix = true

        assertEquals(emptyMap<String, Int>(), repository.getFetchedYears())
    }

    @Test
    fun `R-55 트랜잭션이 예외를 던지면 IOException이고 받은 기간은 적히지 않는다`() = runTest {
        runner.failure = IllegalStateException("트랜잭션 실패")
        try {
            repository.save(spy, t0100, mapOf("SPY" to 14))
            fail("IOException이 나야 한다")
        } catch (e: IOException) {
            // 기대한 대로
        }
        assertNull(stampDao.stamps.value["market_mood_fetch_years:SPY"])
        runner.failure = null
        assertEquals(emptyMap<String, Int>(), repository.getFetchedYears())
    }

    @Test
    fun `R-48 받은 기간의 행만 바뀌면 받아 둔 값의 Flow는 새 값을 내보내지 않는다`() = runTest {
        repository.save(spy, t0100, mapOf("SPY" to 14))
        val received = mutableListOf<StoredMarketData>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.observeStored().toList(received) }
        assertEquals(1, received.size)

        stampDao.upsert(SyncStampEntity("market_mood_fetch_years:SPY", 6L))
        stampDao.upsert(SyncStampEntity("market_mood_fetch_years:QQQ", 14L))

        assertEquals(1, received.size)
    }
}
