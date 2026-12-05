package com.example.estudiogo.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Helper de SQLite para EstudioGo. Habilita llaves foráneas para respetar CASCADE y NO ACTION.
 */
class EstudioGoDbHelper(
    context: Context,
    databaseName: String = EstudioGoContract.DATABASE_NAME
) : SQLiteOpenHelper(context, databaseName, null, EstudioGoContract.DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        EstudioGoContract.ALL_CREATE_TABLES.forEach { sql ->
            db.execSQL(sql)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        EstudioGoContract.ALL_TABLES_DROP_ORDER.forEach { table ->
            db.execSQL("DROP TABLE IF EXISTS $table")
        }
        onCreate(db)
    }
}
