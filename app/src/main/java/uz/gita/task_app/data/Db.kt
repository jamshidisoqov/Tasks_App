package uz.gita.task_app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

enum class Repeat { None, Daily, Weekdays, Weekly, Monthly }

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    /** Epoch day of the due date, or null for "someday". */
    val dueDay: Long? = null,
    /** Minutes after midnight; null = all day. A time also schedules a reminder. */
    val dueMinute: Int? = null,
    val priority: Int = 0, // 0 none, 1 high, 2 medium, 3 low
    val listId: Long = 0,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val repeat: Repeat = Repeat.None,
    val subtasks: List<Sub> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
)

@kotlinx.serialization.Serializable
data class Sub(val text: String, val done: Boolean = false)

@Entity(tableName = "lists")
data class TaskList(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val color: Int)

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val color: Int = 0,
    val pinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus")
data class Focus(@PrimaryKey(autoGenerate = true) val id: Long = 0, val day: Long, val minutes: Int, val taskId: Long? = null)

class Converters {
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    @TypeConverter fun subsTo(v: List<Sub>): String = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(Sub.serializer()), v)
    @TypeConverter fun subsFrom(v: String): List<Sub> = runCatching { json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(Sub.serializer()), v) }.getOrDefault(emptyList())
    @TypeConverter fun repeatTo(v: Repeat) = v.name
    @TypeConverter fun repeatFrom(v: String) = runCatching { Repeat.valueOf(v) }.getOrDefault(Repeat.None)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY done, CASE WHEN dueDay IS NULL THEN 1 ELSE 0 END, dueDay, CASE WHEN dueMinute IS NULL THEN 1 ELSE 0 END, dueMinute, CASE WHEN priority = 0 THEN 9 ELSE priority END, createdAt DESC")
    fun all(): Flow<List<Task>>
    @Query("SELECT * FROM tasks WHERE id = :id") suspend fun get(id: Long): Task?
    @Query("SELECT * FROM tasks WHERE done = 0 AND dueMinute IS NOT NULL AND dueDay IS NOT NULL") suspend fun withReminders(): List<Task>
    @Insert suspend fun insert(t: Task): Long
    @Update suspend fun update(t: Task)
    @Delete suspend fun delete(t: Task)
    @Query("DELETE FROM tasks WHERE done = 1") suspend fun clearDone()
    @Query("UPDATE tasks SET listId = 0 WHERE listId = :listId") suspend fun detachList(listId: Long)
}

@Dao
interface ListDao {
    @Query("SELECT * FROM lists ORDER BY id") fun all(): Flow<List<TaskList>>
    @Insert suspend fun insert(l: TaskList): Long
    @Delete suspend fun delete(l: TaskList)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC") fun all(): Flow<List<Note>>
    @Query("SELECT * FROM notes WHERE id = :id") suspend fun get(id: Long): Note?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(n: Note): Long
    @Delete suspend fun delete(n: Note)
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus WHERE day >= :from") fun since(from: Long): Flow<List<Focus>>
    @Insert suspend fun insert(f: Focus)
}

@Database(entities = [Task::class, TaskList::class, Note::class, Focus::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class RejaDb : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun lists(): ListDao
    abstract fun notes(): NoteDao
    abstract fun focus(): FocusDao

    companion object {
        fun create(ctx: Context) = Room.databaseBuilder(ctx, RejaDb::class.java, "reja.db").build()
    }
}
