package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainingDao {
    @Query("SELECT * FROM set_logs")
    fun observeAllSetLogs(): Flow<List<SetLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLog(entry: SetLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLogs(entries: List<SetLogEntity>)

    @Query("SELECT * FROM custom_exercises ORDER BY day ASC, orderIndex ASC")
    fun observeAllCustomExercises(): Flow<List<CustomExerciseEntity>>

    @Query("DELETE FROM custom_exercises WHERE day = :day")
    suspend fun deleteCustomExercisesForDay(day: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomExercises(entries: List<CustomExerciseEntity>)

    @Transaction
    suspend fun replaceCustomExercisesForDay(day: Int, entries: List<CustomExerciseEntity>) {
        deleteCustomExercisesForDay(day)
        if (entries.isNotEmpty()) {
            insertCustomExercises(entries)
        }
    }

    @Query("SELECT * FROM weight_entries ORDER BY date DESC, id DESC")
    fun observeWeightEntries(): Flow<List<WeightEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightEntry(entry: WeightEntryEntity)

    @Query("DELETE FROM weight_entries WHERE id = :id")
    suspend fun deleteWeightEntry(id: Long)

    @Query("SELECT * FROM benchmark_entries ORDER BY date DESC, id DESC")
    fun observeBenchmarks(): Flow<List<BenchmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBenchmark(entry: BenchmarkEntity)

    @Query("DELETE FROM benchmark_entries WHERE id = :id")
    suspend fun deleteBenchmark(id: Long)
}
