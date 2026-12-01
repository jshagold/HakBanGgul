package com.hak.hakbanggul.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// 표 sync_stamps의 행. 받기의 때(시작, 끝, Twelve Data에 보낸 때), 시리즈마다 받은 때, 시리즈마다 받은 기간을 값과 같은 DB에 둔다.
// 받은 때와 받은 기간은 값과 한 트랜잭션으로 적는다.
@Entity(tableName = "sync_stamps")
data class SyncStampEntity(
    @PrimaryKey @ColumnInfo(name = "name") val name: String,
    // UTC 밀리초. 이름이 market_mood_fetch_years:로 시작하는 행은 이 칸에 받은 기간(해의 수)을 담는다.
    @ColumnInfo(name = "timestamp_millis") val timestampMillis: Long,
)
