package com.griffith.truckflowapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.griffith.truckflowapp.model.User

// This interface defines the database operations for registered users.
// I use it to retrieve and store user details during authentication.
@Dao
interface UserDao {

    // Retrieves a user by email during login or registration.
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): User?

    // Retrieves the logged-in user using their stored session ID.
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): User?

    // Stores a newly registered user in the database.
    // I use ABORT to prevent existing accounts from being overwritten.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: User)

    // Returns the total number of registered users.
    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int
}