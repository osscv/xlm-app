package net.dkly.zlm.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import net.dkly.zlm.data.model.Category

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isArchived = 0 AND isSensitive = 0 ORDER BY sortOrder ASC, createdAt DESC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE isArchived = 0 AND isSensitive = 1 ORDER BY sortOrder ASC, createdAt DESC")
    fun getSensitiveCategories(): Flow<List<Category>>

    @Query("SELECT COUNT(*) FROM categories WHERE isArchived = 0 AND isSensitive = 1")
    fun getSensitiveCount(): Flow<Int>

    @Query("SELECT * FROM categories WHERE isArchived = 1 ORDER BY sortOrder ASC, createdAt DESC")
    fun getArchivedCategories(): Flow<List<Category>>

    @Query("SELECT COUNT(*) FROM categories WHERE isArchived = 1")
    fun getArchivedCount(): Flow<Int>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): Category?

    @Insert
    suspend fun insert(category: Category): Long

    @Update
    suspend fun update(category: Category)

    @Delete
    suspend fun delete(category: Category)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE categories SET isArchived = :isArchived WHERE id = :id")
    suspend fun setArchived(id: Long, isArchived: Boolean)

    @Query("UPDATE categories SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)
}
