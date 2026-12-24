package com.example.data.local

import androidx.room.TypeConverter

enum class TaskCategory(val label: String) {
    STUDY("Study"),
    CONTENT("Content"),
    HEALTH("Health"),
    MINDSET("Mindset")
}

enum class TimeBlockCategory(val label: String) {
    SCHOOL("School"),
    STUDY("Study"),
    CONTENT("Content"),
    REST("Rest"),
    SLEEP("Sleep")
}

enum class HabitCategory(val label: String) {
    STUDY("Study"),
    HEALTH("Health"),
    CREATIVITY("Creativity"),
    MINDSET("Mindset"),
    DIGITAL_DETOX("Digital Detox")
}

enum class StudyExamTrack(val label: String) {
    NCERT_CLASS_9("Class 9 NCERT"),
    JEE_FOUNDATION("JEE Foundation"),
    SCHOOL_EXAM("School Exam"),
    REELS_RESEARCH("Content Prep")
}

enum class StudyPlanStatus(val label: String) {
    PLANNED("Planned"),
    IN_PROGRESS("In Progress"),
    NEEDS_REVISION("Needs Revision"),
    MASTERED("Mastered")
}

enum class SyncState {
    LOCAL_ONLY,
    PENDING_UPLOAD,
    SYNCED
}

class LifeControlConverters {
    @TypeConverter
    fun fromStudyExamTrack(value: StudyExamTrack): String = value.name

    @TypeConverter
    fun toStudyExamTrack(value: String): StudyExamTrack =
        runCatching { StudyExamTrack.valueOf(value) }.getOrDefault(StudyExamTrack.NCERT_CLASS_9)

    @TypeConverter
    fun fromStudyPlanStatus(value: StudyPlanStatus): String = value.name

    @TypeConverter
    fun toStudyPlanStatus(value: String): StudyPlanStatus =
        runCatching { StudyPlanStatus.valueOf(value) }.getOrDefault(StudyPlanStatus.PLANNED)

    @TypeConverter
    fun fromSyncState(value: SyncState): String = value.name

    @TypeConverter
    fun toSyncState(value: String): SyncState =
        runCatching { SyncState.valueOf(value) }.getOrDefault(SyncState.LOCAL_ONLY)
}
