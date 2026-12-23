package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Immutable
@Entity(
    tableName = "set_logs",
    primaryKeys = ["week", "day", "exerciseName", "setIndex"]
)
data class SetLogEntity(
    val week: Int,
    val day: Int,
    val exerciseName: String,
    val setIndex: Int,
    val weight: String = "",
    val reps: String = "",
    val done: Boolean = false,
    val rir: String = ""
)

@Immutable
@Entity(
    tableName = "custom_exercises",
    primaryKeys = ["day", "orderIndex"]
)
data class CustomExerciseEntity(
    val day: Int,
    val orderIndex: Int,
    val type: String,
    val name: String,
    val sets: Int,
    val reps: String,
    val rest: Int,
    val mins: Int,
    val note: String
)

@Immutable
@Entity(tableName = "weight_entries")
data class WeightEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val kg: String
)

@Immutable
@Entity(tableName = "benchmark_entries")
data class BenchmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val waist: String,
    val pullUps: String,
    val pushUps: String,
    val plank: String
)

@Database(
    entities = [
        SetLogEntity::class,
        CustomExerciseEntity::class,
        WeightEntryEntity::class,
        BenchmarkEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TrainingDatabase : RoomDatabase() {
    abstract fun trainingDao(): TrainingDao

    companion object {
        @Volatile
        private var INSTANCE: TrainingDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE set_logs ADD COLUMN rir TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): TrainingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrainingDatabase::class.java,
                    "training_schedule.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
