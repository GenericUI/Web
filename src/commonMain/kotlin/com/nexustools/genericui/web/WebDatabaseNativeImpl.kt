package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.system.DefaultDatabaseNativeImpl
import com.nexustools.genericui.util.db.DatabaseQuery
import com.nexustools.genericui.util.db.DatabaseRecord
import com.nexustools.genericui.util.db.DatabaseTableSchema
import com.nexustools.genericui.util.db.DatabaseValue
import com.nexustools.knode.buffer.KNodeBuffer
import com.nexustools.knode.io.KNodeReadable
import com.nexustools.knode.io.KNodeWritable
import com.nexustools.knode.loop.KNodeEventLoop
import com.nexustools.knode.modules.stream.KNodeStream
import com.nexustools.knode.promise.KNodePromise
import kotlinx.coroutines.CoroutineScope

/**
 * Web (`:web`, `js` + `wasmJs`) implementation of [com.nexustools.genericui.nativeimpl.system.DatabaseNativeImpl]
 * backed by browser `window.indexedDB` in a strictly isolated namespace:
 * - IndexedDB database name: `"genericui_db:<databaseName>:<sanitizedFilePath>"` (never `"genericui_user_dirs:..."`)
 * - Object store name: `"tbl:<tableName>"` (never bare `"config"` or `"cache"`)
 *
 * This dual-level isolation guarantees that [com.nexustools.genericui.util.Database] on `:web` can
 * **never** conflict with the `"config"` and `"cache"` stores used by `ConfigDirectory` and `CacheDirectory`,
 * even if an application creates a `Database` table literally named `"config"` or `"cache"`.
 */
internal class WebDatabaseNativeImpl(
    databaseName: String = "GenericUI",
    filePath: String = "$databaseName.db",
    version: Int = 1
) : DefaultDatabaseNativeImpl(databaseName, filePath, version) {

    /**
     * Strictly isolated browser IndexedDB database name (`"genericui_db:<databaseName>:<sanitizedFilePath>"`).
     */
    val indexedDbName: String = buildIsolatedIndexedDbName(databaseName, filePath)

    init {
        if (!WebBrowserDomBridge.hasIndexedDb) {
            WebBrowserDomBridge.idbDatabaseOpen(indexedDbName, version)
        }
    }

    /**
     * Resolves the prefixed IndexedDB object store name (`"tbl:<tableName>"`) for [table],
     * guaranteeing it never collides with bare `"config"` or `"cache"` stores.
     */
    fun resolveObjectStoreName(table: String): String =
        "tbl:${normalizeTableName(table)}"

    override suspend fun defineTable(schema: DatabaseTableSchema): Boolean {
        if (isDisposed) return false
        val norm = normalizeTableName(schema.tableName)
        if (WebBrowserDomBridge.hasIndexedDb) {
            schemas[norm] = schema
            val storeName = resolveObjectStoreName(norm)
            val ok = WebBrowserDomBridge.browserIdbDatabaseEnsureTable(
                indexedDbName = indexedDbName,
                storeName = storeName,
                version = version
            )
            if (ok) {
                WebBrowserDomBridge.recordIsolatedDbStoreMetadata(indexedDbName, storeName)
            }
            return ok
        }
        super.defineTable(schema)
        return WebBrowserDomBridge.idbDatabaseDefineTable(indexedDbName, schema)
    }

    override suspend fun putRecord(table: String, record: DatabaseRecord): Boolean {
        if (isDisposed) return false
        val norm = normalizeTableName(table)
        val enrichedValues = LinkedHashMap(record.values)
        if (!enrichedValues.containsKey("key")) {
            enrichedValues["key"] = DatabaseValue.of(record.key)
        }
        if (!enrichedValues.containsKey("updatedAt")) {
            enrichedValues["updatedAt"] = DatabaseValue.of(WebBrowserDomBridge.currentEpochMillis())
        }
        val enrichedRecord = DatabaseRecord(key = record.key, values = enrichedValues)
        if (WebBrowserDomBridge.hasIndexedDb) {
            val storeName = resolveObjectStoreName(norm)
            val ok = WebBrowserDomBridge.browserIdbDatabasePutRecord(
                indexedDbName = indexedDbName,
                storeName = storeName,
                key = enrichedRecord.key,
                encodedRecord = encodeDatabaseRecordBytes(enrichedRecord)
            )
            if (ok) {
                WebBrowserDomBridge.recordIsolatedDbStoreMetadata(indexedDbName, storeName)
            }
            return ok
        }
        super.putRecord(norm, enrichedRecord)
        return WebBrowserDomBridge.idbDatabasePutRecord(indexedDbName, norm, enrichedRecord)
    }

    override suspend fun getRecord(table: String, key: String): DatabaseRecord? {
        if (isDisposed) return null
        val norm = normalizeTableName(table)
        if (WebBrowserDomBridge.hasIndexedDb) {
            val raw = WebBrowserDomBridge.browserIdbDatabaseGetRecord(
                indexedDbName = indexedDbName,
                storeName = resolveObjectStoreName(norm),
                key = key
            ) ?: return null
            return decodeDatabaseRecordBytes(raw)
        }
        return WebBrowserDomBridge.idbDatabaseGetRecord(indexedDbName, norm, key)
    }

    override suspend fun query(query: DatabaseQuery): List<DatabaseRecord> {
        if (isDisposed) return emptyList()
        val norm = normalizeTableName(query.table)
        val records = if (WebBrowserDomBridge.hasIndexedDb) {
            WebBrowserDomBridge.browserIdbDatabaseGetAllRecords(
                indexedDbName = indexedDbName,
                storeName = resolveObjectStoreName(norm)
            ).map { decodeDatabaseRecordBytes(it) }
        } else {
            WebBrowserDomBridge.idbDatabaseGetAllRecords(indexedDbName, norm)
        }
        return query.applyToRecords(records)
    }

    override suspend fun count(query: DatabaseQuery): Long {
        if (isDisposed) return 0L
        val norm = normalizeTableName(query.table)
        val records = if (WebBrowserDomBridge.hasIndexedDb) {
            WebBrowserDomBridge.browserIdbDatabaseGetAllRecords(
                indexedDbName = indexedDbName,
                storeName = resolveObjectStoreName(norm)
            ).map { decodeDatabaseRecordBytes(it) }
        } else {
            WebBrowserDomBridge.idbDatabaseGetAllRecords(indexedDbName, norm)
        }
        val activeFilter = query.filter ?: return records.size.toLong()
        return records.count { activeFilter.matches(it) }.toLong()
    }

    override suspend fun deleteWhere(query: DatabaseQuery): Int {
        if (isDisposed) return 0
        val norm = normalizeTableName(query.table)
        val activeFilter = query.filter
        if (WebBrowserDomBridge.hasIndexedDb) {
            val storeName = resolveObjectStoreName(norm)
            if (activeFilter == null) {
                return WebBrowserDomBridge.browserIdbDatabaseClearTable(indexedDbName, storeName)
            }
            val records = WebBrowserDomBridge.browserIdbDatabaseGetAllRecords(indexedDbName, storeName)
                .map { decodeDatabaseRecordBytes(it) }
            val matchingKeys = records.filter { activeFilter.matches(it) }.map { it.key }
            var removed = 0
            for (k in matchingKeys) {
                if (WebBrowserDomBridge.browserIdbDatabaseDeleteRecord(indexedDbName, storeName, k)) {
                    removed++
                }
            }
            return removed
        }
        if (activeFilter == null) {
            super.clearTable(norm)
            return WebBrowserDomBridge.idbDatabaseClearTable(indexedDbName, norm)
        }
        val records = WebBrowserDomBridge.idbDatabaseGetAllRecords(indexedDbName, norm)
        val matchingKeys = records.filter { activeFilter.matches(it) }.map { it.key }
        var removed = 0
        for (k in matchingKeys) {
            super.delete(norm, k)
            if (WebBrowserDomBridge.idbDatabaseDeleteRecord(indexedDbName, norm, k)) {
                removed++
            }
        }
        return removed
    }

    override suspend fun read(table: String, key: String): KNodeBuffer? =
        getRecord(table, key)?.getBuffer("value")

    override suspend fun write(
        table: String,
        key: String,
        buffer: KNodeBuffer,
        append: Boolean
    ): Boolean {
        if (isDisposed) return false
        val existingRecord = getRecord(table, key)
        val payload = if (append) {
            val existing = existingRecord?.getBuffer("value")?.toByteArray() ?: ByteArray(0)
            val incoming = buffer.toByteArray()
            KNodeBuffer.wrap(if (existing.isEmpty()) incoming else existing + incoming)
        } else {
            KNodeBuffer.from(buffer)
        }
        val nextValues = LinkedHashMap<String, DatabaseValue>()
        if (existingRecord != null) {
            nextValues.putAll(existingRecord.values)
        }
        nextValues["key"] = DatabaseValue.of(key)
        nextValues["value"] = DatabaseValue.of(payload)
        nextValues["updatedAt"] = DatabaseValue.of(WebBrowserDomBridge.currentEpochMillis())
        return putRecord(table, DatabaseRecord(key = key, values = nextValues))
    }

    override suspend fun openReadable(table: String, key: String): KNodeReadable? {
        val buf = read(table, key) ?: return null
        return KNodeStream.readableFromBuffer(buf)
    }

    override suspend fun openWritable(
        table: String,
        key: String,
        append: Boolean
    ): KNodeWritable {
        val loop = KNodeEventLoop.current()
        return KNodeStream.createMemoryWritable { committed ->
            KNodePromise.async(CoroutineScope(loop.callbackDispatcher), loop) {
                write(table, key, committed, append = append)
            }
        }
    }

    override suspend fun exists(table: String, key: String): Boolean {
        if (isDisposed) return false
        return getRecord(table, key) != null
    }

    override suspend fun byteSize(table: String, key: String): Long =
        read(table, key)?.length?.toLong() ?: 0L

    override suspend fun delete(table: String, key: String): Boolean {
        if (isDisposed) return false
        val norm = normalizeTableName(table)
        if (WebBrowserDomBridge.hasIndexedDb) {
            return WebBrowserDomBridge.browserIdbDatabaseDeleteRecord(
                indexedDbName = indexedDbName,
                storeName = resolveObjectStoreName(norm),
                key = key
            )
        }
        super.delete(norm, key)
        return WebBrowserDomBridge.idbDatabaseDeleteRecord(indexedDbName, norm, key)
    }

    override suspend fun keys(table: String, prefix: String): List<String> {
        if (isDisposed) return emptyList()
        val norm = normalizeTableName(table)
        if (WebBrowserDomBridge.hasIndexedDb) {
            return WebBrowserDomBridge.browserIdbDatabaseKeys(
                indexedDbName = indexedDbName,
                storeName = resolveObjectStoreName(norm),
                prefix = prefix
            )
        }
        return WebBrowserDomBridge.idbDatabaseKeys(indexedDbName, norm, prefix)
    }

    override suspend fun clearTable(table: String): Int {
        if (isDisposed) return 0
        val norm = normalizeTableName(table)
        if (WebBrowserDomBridge.hasIndexedDb) {
            return WebBrowserDomBridge.browserIdbDatabaseClearTable(
                indexedDbName = indexedDbName,
                storeName = resolveObjectStoreName(norm)
            )
        }
        super.clearTable(norm)
        return WebBrowserDomBridge.idbDatabaseClearTable(indexedDbName, norm)
    }

    override suspend fun dropTable(table: String): Boolean {
        if (isDisposed) return false
        val norm = normalizeTableName(table)
        if (WebBrowserDomBridge.hasIndexedDb) {
            schemas.remove(norm)
            val storeName = resolveObjectStoreName(norm)
            val ok = WebBrowserDomBridge.browserIdbDatabaseDropTable(
                indexedDbName = indexedDbName,
                storeName = storeName
            )
            if (ok) {
                WebBrowserDomBridge.removeIsolatedDbStoreMetadata(indexedDbName, storeName)
            }
            return ok
        }
        super.dropTable(norm)
        return WebBrowserDomBridge.idbDatabaseDropTable(indexedDbName, norm)
    }

    override suspend fun tables(): List<String> {
        if (isDisposed) return emptyList()
        if (WebBrowserDomBridge.hasIndexedDb) {
            return WebBrowserDomBridge.browserIdbDatabaseTables(indexedDbName)
        }
        return WebBrowserDomBridge.idbDatabaseTables(indexedDbName)
    }

    override suspend fun totalByteSize(table: String): Long {
        if (isDisposed) return 0L
        val norm = normalizeTableName(table)
        val records = if (WebBrowserDomBridge.hasIndexedDb) {
            WebBrowserDomBridge.browserIdbDatabaseGetAllRecords(
                indexedDbName = indexedDbName,
                storeName = resolveObjectStoreName(norm)
            ).map { decodeDatabaseRecordBytes(it) }
        } else {
            WebBrowserDomBridge.idbDatabaseGetAllRecords(indexedDbName, norm)
        }
        var total = 0L
        for (rec in records) {
            total += rec.getBuffer("value")?.length?.toLong() ?: 0L
        }
        return total
    }

    companion object {
        fun buildIsolatedIndexedDbName(
            databaseName: String,
            filePath: String = "$databaseName.db"
        ): String = WebBrowserDomBridge.buildIsolatedIndexedDbName(databaseName, filePath)
    }
}
