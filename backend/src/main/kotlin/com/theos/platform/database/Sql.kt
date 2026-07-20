package com.theos.platform.database

import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet

inline fun <T> Connection.queryOne(sql: String, bind: PreparedStatement.() -> Unit = {}, map: ResultSet.() -> T): T? =
    prepareStatement(sql).use { statement ->
        statement.bind()
        statement.executeQuery().use { result -> if (result.next()) result.map() else null }
    }

inline fun <T> Connection.queryList(sql: String, bind: PreparedStatement.() -> Unit = {}, map: ResultSet.() -> T): List<T> =
    prepareStatement(sql).use { statement ->
        statement.bind()
        statement.executeQuery().use { result ->
            buildList { while (result.next()) add(result.map()) }
        }
    }

fun Connection.execute(sql: String, bind: PreparedStatement.() -> Unit = {}): Int =
    prepareStatement(sql).use { statement -> statement.bind(); statement.executeUpdate() }
