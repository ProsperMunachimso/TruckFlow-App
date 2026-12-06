package com.griffith.truckflowapp.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// This class represents a registered user in the Room database.
// Each user has one role which determines the dashboard they can access.
// I use a unique email index to prevent duplicate registrations.
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class User(

    // Uniquely identifies each registered user.
    @PrimaryKey val id: String,

    // Stores the email used during login.
    val email: String,

    val name: String,

    // Stores the hashed password instead of the original password.
    val passwordHash: String,

    // Stores the random salt used during password hashing and verification.
    val salt: String,

    // Determines whether the user is a client, truck owner or labourer.
    val role: UserRole
)