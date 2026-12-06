package com.kikebodi.cyclemonitor.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import java.time.LocalDate

@Entity(tableName = "patients")
data class PatientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "period_starts",
    foreignKeys = [
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["patientId", "startDate"], unique = true)],
)
data class PeriodStartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long,
    val startDate: LocalDate,
)

data class PatientWithPeriods(
    @Embedded val patient: PatientEntity,
    @Relation(parentColumn = "id", entityColumn = "patientId")
    val periodStarts: List<PeriodStartEntity>,
)

/** Dates are stored as epoch days: a plain day count with no time zone to drift. */
class DateConverters {
    @TypeConverter
    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun fromEpochDay(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
}
