package com.example.investtrack.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface InvestmentDao {
    @Query("SELECT * FROM investments ORDER BY maturityDateMillis IS NULL, maturityDateMillis ASC")
    fun observeAll(): Flow<List<InvestmentEntity>>

    @Insert
    suspend fun insert(investment: InvestmentEntity)

    @Query("SELECT * FROM investments WHERE maturityDateMillis IS NOT NULL AND maturityDateMillis BETWEEN :fromMillis AND :toMillis")
    suspend fun getMaturingBetween(fromMillis: Long, toMillis: Long): List<InvestmentEntity>
}

@Dao
interface CreditDao {
    @Query("SELECT * FROM credit_events ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<CreditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(event: CreditEventEntity): Long

    @Query("SELECT COUNT(*) FROM credit_events WHERE dedupKey = :dedupKey")
    suspend fun countForKey(dedupKey: String): Int
}

@Database(
    entities = [InvestmentEntity::class, CreditEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun investmentDao(): InvestmentDao
    abstract fun creditDao(): CreditDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "investtrack.db"
                ).build().also { instance = it }
            }
    }
}
