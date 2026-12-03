package com.example.m1.admin

import com.example.m1.MetroApp
import com.example.m1.db.MetroDatabaseHelper

/**
 * User Manager backed by the local SQLite database (MetroDatabaseHelper).
 */
object UserManager {

    private val db: MetroDatabaseHelper
        get() = MetroDatabaseHelper.getInstance(MetroApp.instance)

    fun getUsers(page: Int = 1, pageSize: Int = 3, query: String = "", roleFilter: String = "ALL"): List<UserModel> {
        return db.getUsers(page, pageSize, query, roleFilter)
    }

    fun getTotalPages(pageSize: Int = 3, query: String = "", roleFilter: String = "ALL"): Int {
        return db.getTotalUserPages(pageSize, query, roleFilter)
    }

    fun addUser(user: UserModel) {
        db.insertUser(user)
    }

    fun updateUser(id: String, name: String, email: String, role: String, status: String) {
        db.updateUser(id, name, email, role, status)
    }

    fun deleteUser(id: String) {
        db.deleteUser(id)
    }
}
