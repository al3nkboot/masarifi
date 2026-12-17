package com.midroid.masarifi.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.lang.reflect.Proxy

/**
 * room-testing is not a dependency, so the 15→16 migration is verified textually: the statements
 * MIGRATION_15_16 executes are recorded and compared with the schema Room exports from the Tag / TxnTag
 * entities (app/schemas/.../16.json): column names, primary key, foreign keys and indices.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TagsMigrationSqlTest {
    private val schemaDir = File("schemas/com.midroid.masarifi.data.AppDatabase")

    private fun database(version: Int = 16): JSONObject =
        JSONObject(File(schemaDir, "$version.json").readText()).getJSONObject("database")

    private fun entity(table: String): JSONObject {
        val entities = database().getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val e = entities.getJSONObject(i)
            if (e.getString("tableName") == table) return e
        }
        error("$table is missing from the exported schema")
    }

    private fun String.forTable(table: String) = replace("\${TABLE_NAME}", table)

    /** Room puts a space before a closing comma/paren in some createSql strings; the migration SQL does not. */
    private fun normalize(sql: String) = sql.replace(Regex("\\s+"), " ").replace(" ,", ",").replace(" )", ")").trim()

    /** Runs the migration against a recording proxy: no SQLite is opened, every executed statement is captured. */
    private fun executedSql(migration: Migration): List<String> {
        val out = mutableListOf<String>()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader, arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL") out += args!![0] as String
            null
        } as SupportSQLiteDatabase
        migration.migrate(db)
        return out
    }

    /** `name` TYPE pairs are column definitions; FK references like `transactions`(`id`) never match. */
    private fun declaredColumns(createSql: String): List<String> =
        Regex("`([A-Za-z_][A-Za-z0-9_]*)`\\s+(INTEGER|TEXT|REAL|BLOB|NUMERIC)").findAll(createSql).map { it.groupValues[1] }.toList()

    private fun schemaColumns(e: JSONObject): List<String> = e.getJSONArray("fields").let { a ->
        (0 until a.length()).map { a.getJSONObject(it).getString("columnName") }
    }

    @Test fun migrationCreatesTheExportedTables() {
        val sql = executedSql(Migrations.MIGRATION_15_16)
        val tags = entity("tags")
        val txnTags = entity("txn_tags")
        val creates = sql.filter { it.startsWith("CREATE TABLE") }
        assertEquals(2, creates.size)
        assertEquals(tags.getString("createSql").forTable("tags"), Migrations.CREATE_TAGS)
        assertEquals(normalize(txnTags.getString("createSql").forTable("txn_tags")), normalize(Migrations.CREATE_TXN_TAGS))
        assertEquals(listOf(Migrations.CREATE_TAGS, Migrations.CREATE_TXN_TAGS), creates)
        // two table statements + three indices + the tag sync triggers
        assertEquals(5 + SyncSchema.tagTriggers().size, sql.size)
    }

    @Test fun columnNamesMatchTheEntities() {
        assertEquals(schemaColumns(entity("tags")), declaredColumns(Migrations.CREATE_TAGS))
        assertEquals(schemaColumns(entity("txn_tags")), declaredColumns(Migrations.CREATE_TXN_TAGS))
        // independent of the exported JSON: the two entities' columns, in order
        assertEquals(listOf("id", "name", "color", "uuid", "updatedAt"), declaredColumns(Migrations.CREATE_TAGS))
        assertEquals(listOf("txnId", "tagId"), declaredColumns(Migrations.CREATE_TXN_TAGS))
        assertTrue(Migrations.CREATE_TAGS.contains("`name` TEXT NOT NULL"))
        assertTrue(Migrations.CREATE_TAGS.contains("`color` TEXT"))
        assertFalse(Migrations.CREATE_TAGS.contains("`color` TEXT NOT NULL"))
        assertTrue(Migrations.CREATE_TAGS.contains("`uuid` TEXT NOT NULL DEFAULT ''"))
        assertTrue(Migrations.CREATE_TAGS.contains("`updatedAt` INTEGER NOT NULL DEFAULT 0"))
    }

    @Test fun primaryKeysMatchTheEntities() {
        val tagsPk = entity("tags").getJSONObject("primaryKey")
        assertTrue(tagsPk.getBoolean("autoGenerate"))
        assertEquals(listOf("id"), (0 until tagsPk.getJSONArray("columnNames").length()).map { tagsPk.getJSONArray("columnNames").getString(it) })
        assertTrue(Migrations.CREATE_TAGS.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))

        val txnPk = entity("txn_tags").getJSONObject("primaryKey")
        assertFalse(txnPk.getBoolean("autoGenerate"))
        assertEquals(listOf("txnId", "tagId"), (0 until txnPk.getJSONArray("columnNames").length()).map { txnPk.getJSONArray("columnNames").getString(it) })
        assertTrue(Migrations.CREATE_TXN_TAGS.contains("PRIMARY KEY(`txnId`, `tagId`)"))
    }

    @Test fun foreignKeysMatchTheEntity() {
        val fks = entity("txn_tags").getJSONArray("foreignKeys")
        val expected = (0 until fks.length()).map { i ->
            val f = fks.getJSONObject(i)
            listOf(f.getString("table"), f.getJSONArray("columns").getString(0), f.getJSONArray("referencedColumns").getString(0), f.getString("onDelete"), f.getString("onUpdate"))
        }.toSet()
        val found = Regex("FOREIGN KEY\\(`(\\w+)`\\) REFERENCES `(\\w+)`\\(`(\\w+)`\\) ON UPDATE (NO ACTION|CASCADE|SET NULL|SET DEFAULT|RESTRICT) ON DELETE (NO ACTION|CASCADE|SET NULL|SET DEFAULT|RESTRICT)")
            .findAll(Migrations.CREATE_TXN_TAGS)
            .map { listOf(it.groupValues[2], it.groupValues[1], it.groupValues[3], it.groupValues[5], it.groupValues[4]) }.toSet()
        assertEquals(expected, found)
        assertEquals(
            setOf(
                listOf("transactions", "txnId", "id", "CASCADE", "NO ACTION"),
                listOf("tags", "tagId", "id", "CASCADE", "NO ACTION"),
            ),
            found,
        )
    }

    @Test fun indicesMatchTheEntities() {
        val sql = executedSql(Migrations.MIGRATION_15_16)
        val indexStmts = sql.filter { it.contains(" INDEX ") }
        val expected = listOf("tags", "txn_tags").flatMap { t ->
            val a = entity(t).getJSONArray("indices")
            (0 until a.length()).map { t to a.getJSONObject(it) }
        }
        assertEquals(expected.size, indexStmts.size)
        expected.forEach { (table, idx) ->
            val want = idx.getString("createSql").forTable(table)
            assertTrue("missing $want in $indexStmts", indexStmts.contains(want))
        }
        assertTrue(sql.any { it.contains("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name`") })
        assertTrue(sql.any { it.contains("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_uuid`") })
        assertTrue(sql.any { it.contains("CREATE INDEX IF NOT EXISTS `index_txn_tags_tagId`") })
    }
}
