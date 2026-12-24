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

    @Query("SELECT * FROM set_logs")
    suspend fun getAllSetLogs(): List<SetLogEntity>

    @Query("DELETE FROM set_logs")
    suspend fun clearSetLogs()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLog(entry: SetLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLogs(entries: List<SetLogEntity>)

    @Query("DELETE FROM set_logs WHERE done = 0 AND TRIM(weight) = '' AND TRIM(reps) = ''")
    suspend fun deleteEmptyIncompleteSetLogs(): Int

    @Query("SELECT * FROM custom_exercises ORDER BY day ASC, orderIndex ASC")
    fun observeAllCustomExercises(): Flow<List<CustomExerciseEntity>>

    @Query("SELECT * FROM custom_exercises ORDER BY day ASC, orderIndex ASC")
    suspend fun getAllCustomExercises(): List<CustomExerciseEntity>

    @Query("DELETE FROM custom_exercises")
    suspend fun clearCustomExercises()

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

    @Query("SELECT * FROM weight_entries ORDER BY date DESC, id DESC")
    suspend fun getAllWeightEntries(): List<WeightEntryEntity>

    @Query("DELETE FROM weight_entries")
    suspend fun clearWeightEntries()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightEntry(entry: WeightEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightEntries(entries: List<WeightEntryEntity>)

    @Query("DELETE FROM weight_entries WHERE id = :id")
    suspend fun deleteWeightEntry(id: Long)

    @Query("SELECT * FROM benchmark_entries ORDER BY date DESC, id DESC")
    fun observeBenchmarks(): Flow<List<BenchmarkEntity>>

    @Query("SELECT * FROM benchmark_entries ORDER BY date DESC, id DESC")
    suspend fun getAllBenchmarks(): List<BenchmarkEntity>

    @Query("DELETE FROM benchmark_entries")
    suspend fun clearBenchmarks()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBenchmark(entry: BenchmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBenchmarks(entries: List<BenchmarkEntity>)

    @Query("DELETE FROM benchmark_entries WHERE id = :id")
    suspend fun deleteBenchmark(id: Long)

    @Transaction
    suspend fun restoreAll(
        setLogs: List<SetLogEntity>,
        customExercises: List<CustomExerciseEntity>,
        weightEntries: List<WeightEntryEntity>,
        benchmarks: List<BenchmarkEntity>
    ) {
        clearSetLogs()
        clearCustomExercises()
        clearWeightEntries()
        clearBenchmarks()
        if (setLogs.isNotEmpty()) upsertSetLogs(setLogs)
        if (customExercises.isNotEmpty()) insertCustomExercises(customExercises)
        if (weightEntries.isNotEmpty()) insertWeightEntries(weightEntries)
        if (benchmarks.isNotEmpty()) insertBenchmarks(benchmarks)
    }
}
