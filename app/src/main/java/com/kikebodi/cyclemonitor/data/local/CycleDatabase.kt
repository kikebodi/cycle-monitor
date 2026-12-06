package com.kikebodi.cyclemonitor.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PatientDao {
    @Transaction
    @Query("SELECT * FROM patients")
    fun observeAll(): Flow<List<PatientWithPeriods>>

    @Transaction
    @Query("SELECT * FROM patients WHERE id = :id")
    fun observe(id: Long): Flow<PatientWithPeriods?>

    @Insert
    suspend fun insert(patient: PatientEntity): Long

    @Query("UPDATE patients SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    /** Recorded dates are removed with the patient (foreign key cascade). */
    @Query("DELETE FROM patients WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PeriodStartDao {
    @Insert
    suspend fun insert(periodStart: PeriodStartEntity): Long

    @Query("UPDATE period_starts SET startDate = :date WHERE id = :id")
    suspend fun updateDate(id: Long, date: LocalDate)

    @Query("DELETE FROM period_starts WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(
    entities = [PatientEntity::class, PeriodStartEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(DateConverters::class)
abstract class CycleDatabase : RoomDatabase() {
    abstract fun patientDao(): PatientDao
    abstract fun periodStartDao(): PeriodStartDao

    companion object {
        /** Stored in the app's private storage, which Android encrypts on devices with a screen lock. */
        fun create(context: Context): CycleDatabase =
            Room.databaseBuilder(context, CycleDatabase::class.java, "cycle_monitor.db").build()
    }
}
