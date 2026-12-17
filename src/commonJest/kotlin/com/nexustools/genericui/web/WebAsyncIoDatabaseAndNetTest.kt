package com.nexustools.genericui.web

import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.exception.RawSocketUnsupportedException
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.image.ImageLoader
import com.nexustools.genericui.image.PixelFormat
import com.nexustools.genericui.image.cache.ImageCacheManager
import com.nexustools.genericui.image.codec.LibPngCodec
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.util.CacheDirectory
import com.nexustools.genericui.util.ConfigDirectory
import com.nexustools.genericui.util.Database
import com.nexustools.genericui.util.db.DatabaseColumnSpec
import com.nexustools.genericui.util.db.DatabaseColumnType
import com.nexustools.genericui.util.db.DatabaseFilter
import com.nexustools.genericui.util.db.DatabaseQuery
import com.nexustools.genericui.util.db.DatabaseRecord
import com.nexustools.genericui.util.db.DatabaseSortDirection
import com.nexustools.genericui.util.db.DatabaseTableSchema
import com.nexustools.knode.buffer.KNodeBuffer
import com.nexustools.knode.buffer.KNodeBufferEncoding
import com.nexustools.knode.io.KNodeReadable
import com.nexustools.knode.io.KNodeWritable
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite
import com.nexustools.knode.loop.KNodeEventLoop
import com.nexustools.knode.socketio.common.SioPacketType
import com.nexustools.knode.socketio.common.SioParser

@JestSuite
val webAsyncIoDatabaseAndNetSuite: JestSuiteNode = jestSuite("WebAsyncIoDatabaseAndNetTest") {
    beforeEach {

        WebBrowserDomBridge.localStorageClear()
        WebBrowserDomBridge.idbUserDirResetAll()
        WebBrowserDomBridge.idbDatabaseResetAll()
        GenericUI.applicationName = "WebAsyncStudioApp"
        GenericUI.activeFactory = WebNativeFactory()

    }

    afterEach {

        WebBrowserDomBridge.localStorageClear()
        WebBrowserDomBridge.idbUserDirResetAll()
        WebBrowserDomBridge.idbDatabaseResetAll()

    }


    it("testConfigAndCacheDirectoriesUseDirectIndexedDbWithoutDatabaseOrConflict") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory

        val configImpl = factory.createConfigDirectory("WebAsyncStudioApp", "") as WebUserDirectoryNativeImpl
        val cacheImpl = factory.createCacheDirectory("WebAsyncStudioApp", "") as WebUserDirectoryNativeImpl

        expect(configImpl.usesFileSystemBasePath).toBe(false)
        expect(cacheImpl.usesFileSystemBasePath).toBe(false)
        expect(configImpl.indexedDbDatabaseName).toEqual("genericui_user_dirs:WebAsyncStudioApp")
        expect(cacheImpl.indexedDbDatabaseName).toEqual("genericui_user_dirs:WebAsyncStudioApp")
        expect(configImpl.storageTableName).toEqual("config")
        expect(cacheImpl.storageTableName).toEqual("cache")

        val configDir = ConfigDirectory(appName = "WebAsyncStudioApp", factory = factory)
        val cacheDir = CacheDirectory(appName = "WebAsyncStudioApp", factory = factory)

        expect(configDir.write("workspace.json", KNodeBuffer.from("{\"layout\":\"docked\"}"))).toBe(true)
        expect(cacheDir.write("preview.bin", KNodeBuffer.wrap(byteArrayOf(10, 20, 30, 40)))).toBe(true)

        val cfgWriter: KNodeWritable = configDir.openWritable("recent_files.txt", append = false)
        cfgWriter.write("scene1.gui\n")
        cfgWriter.write("scene2.gui")
        cfgWriter.end().await()
        val cfgReader: KNodeReadable? = configDir.openReadable("recent_files.txt")
        expect(cfgReader).toBeNotNull(); if (cfgReader == null) throw AssertionError("Expected cfgReader to be non-null")
        expect(cfgReader.readAll().await().toString(KNodeBufferEncoding.UTF8)).toEqual("scene1.gui\nscene2.gui")

        expect(WebBrowserDomBridge.idbUserDirDatabaseNames().contains("genericui_user_dirs:WebAsyncStudioApp")).toBe(true)
        expect(WebBrowserDomBridge.idbDatabaseNames().isEmpty()).toBe(true)

        val db = Database(databaseName = "WebAsyncStudioApp", factory = factory)
        val dbImpl = db.nativeImpl as WebDatabaseNativeImpl
        expect(dbImpl.indexedDbName.startsWith("genericui_db:")).toBe(true)
        expect(dbImpl.indexedDbName.startsWith("genericui_user_dirs:")).toBe(false)
        expect(dbImpl.indexedDbName).not.toEqual(configImpl.indexedDbDatabaseName)
        expect(dbImpl.resolveObjectStoreName("config")).toEqual("tbl:config")
        expect(dbImpl.resolveObjectStoreName("cache")).toEqual("tbl:cache")

        expect(db.writeText("config", "workspace.json", "DATABASE_CONFIG_VALUE")).toBe(true)
        expect(db.writeBytes("cache", "preview.bin", byteArrayOf(99, 98, 97))).toBe(true)

        val rawDbStores = WebBrowserDomBridge.idbDatabaseObjectStoreNames(dbImpl.indexedDbName)
        expect(rawDbStores.contains("tbl:config")).toBe(true)
        expect(rawDbStores.contains("tbl:cache")).toBe(true)
        expect(rawDbStores.contains("config")).toBe(false)
        expect(rawDbStores.contains("cache")).toBe(false)

        expect(configDir.read("workspace.json")?.toString(KNodeBufferEncoding.UTF8)).toEqual("{\"layout\":\"docked\"}")
        expect(cacheDir.read("preview.bin")?.toByteArray()).toEqual(byteArrayOf(10, 20, 30, 40))
        expect(db.readText("config", "workspace.json")).toEqual("DATABASE_CONFIG_VALUE")
        expect(db.readBytes("cache", "preview.bin")).toEqual(byteArrayOf(99, 98, 97))

        db.clearTable("config")
        db.clearTable("cache")
        expect(configDir.read("workspace.json")?.toString(KNodeBufferEncoding.UTF8)).toEqual("{\"layout\":\"docked\"}")
        expect(cacheDir.read("preview.bin")?.toByteArray()).toEqual(byteArrayOf(10, 20, 30, 40))

        db.dispose()
        dbImpl.dispose()
        configDir.dispose()
        cacheDir.dispose()
        configImpl.dispose()
        cacheImpl.dispose()

    }


    it("testWebDatabaseStructuredQueriesAndStreams") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory

        val db = Database(databaseName = "StudioAssetsDb", version = 2, factory = factory)
        val schema = DatabaseTableSchema(
            tableName = "assets",
            primaryKeyColumn = "key",
            columns = listOf(
                DatabaseColumnSpec("key", DatabaseColumnType.STRING, primaryKey = true),
                DatabaseColumnSpec("name", DatabaseColumnType.STRING, indexed = true),
                DatabaseColumnSpec("sizeBytes", DatabaseColumnType.INT64, indexed = true),
                DatabaseColumnSpec("favorite", DatabaseColumnType.BOOLEAN)
            )
        )
        expect(db.defineTable(schema)).toBe(true)
        expect(db.putRecord(
                "assets",
                DatabaseRecord("a1")
                    .withString("name", "Brush Soft")
                    .withLong("sizeBytes", 4096L)
                    .withBoolean("favorite", true)
            )).toBe(true)
        expect(db.putRecord(
                "assets",
                DatabaseRecord("a2")
                    .withString("name", "Brush Ink")
                    .withLong("sizeBytes", 8192L)
                    .withBoolean("favorite", true)
            )).toBe(true)
        expect(db.putRecord(
                "assets",
                DatabaseRecord("a3")
                    .withString("name", "Eraser Hard")
                    .withLong("sizeBytes", 1024L)
                    .withBoolean("favorite", false)
            )).toBe(true)

        val query = DatabaseQuery.from("assets")
            .where(
                DatabaseFilter.and(
                    DatabaseFilter.startsWith("name", "Brush "),
                    DatabaseFilter.eq("favorite", true)
                )
            )
            .orderBy("sizeBytes", DatabaseSortDirection.DESCENDING)

        val results = db.query(query)
        expect(results.size).toEqual(2)
        expect(results[0].key).toEqual("a2")
        expect(results[1].key).toEqual("a1")
        expect(db.count("assets")).toEqual(3L)

        val writable: KNodeWritable = db.openWritable("blobs", "thumb_a1")
        writable.write("THUMBNAIL_PAYLOAD")
        writable.end().await()

        val readable: KNodeReadable? = db.openReadable("blobs", "thumb_a1")
        expect(readable).toBeNotNull(); if (readable == null) throw AssertionError("Expected readable to be non-null")
        expect(readable.readAll().await().toString(KNodeBufferEncoding.UTF8)).toEqual("THUMBNAIL_PAYLOAD")

        db.dispose()

    }


    it("testPreferenceStoreRemainsOnWindowLocalStorageWithGenericUiPrefixAndImageLoaderIsBrowserManaged") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory

        WebBrowserDomBridge.localStorageSetItem("browser_addon:session_id", "ext-12345")
        WebBrowserDomBridge.localStorageSetItem("analytics_sdk_flag", "enabled")

        val prefs = PreferenceStore(appName = "WebAsyncStudioApp", factory = factory)
        expect(prefs.storageLocation).toEqual("window.localStorage")
        expect(WebPreferenceStoreImpl.KEY_PREFIX).toEqual("genericui:")

        val changedEvents = ArrayList<Pair<String?, Any?>>()
        prefs.addChangeListener { _, key, newValue ->
            changedEvents.add(key to newValue)
        }

        prefs.putString("ui.theme", "dark")
        prefs.putInt("ui.zoom", 125)
        expect(prefs.getString("ui.theme")).toEqual("dark")
        expect(prefs.getInt("ui.zoom")).toEqual(125)
        expect(prefs.contains("ui.theme")).toBe(true)
        expect(prefs.contains("browser_addon:session_id")).toBe(false)

        expect(WebBrowserDomBridge.localStorageGetItem("genericui:ui.theme")).toBeNotNull()
        expect(WebBrowserDomBridge.localStorageGetItem("genericui:ui.zoom")).toBeNotNull()
        expect(WebBrowserDomBridge.localStorageGetItem("ui.theme")).toBeNull()
        expect(WebBrowserDomBridge.localStorageGetItem("ui.zoom")).toBeNull()

        expect(prefs.keys()).toEqual(setOf("ui.theme", "ui.zoom"))
        expect(WebBrowserDomBridge.idbUserDirDatabaseNames().isEmpty()).toBe(true)

        val eventCountBeforeExternal = changedEvents.size
        WebBrowserDomBridge.dispatchStorageEvent("browser_addon:session_id", "ext-99999")
        expect(changedEvents.size).toEqual(eventCountBeforeExternal)

        WebBrowserDomBridge.dispatchStorageEvent("genericui:ui.theme", "\"light\"")
        expect(changedEvents.size).toEqual(eventCountBeforeExternal + 1)
        expect(changedEvents.last().first).toEqual("ui.theme")
        expect(prefs.getString("ui.theme")).toEqual("light")

        val otherPrefs = PreferenceStore(appName = "WebAsyncStudioApp", factory = factory)
        otherPrefs.remove("ui.zoom")
        expect(prefs.contains("ui.zoom")).toBe(false)
        expect("ui.zoom" in prefs.keys()).toBe(false)
        expect(prefs.getValue("ui.zoom")).toBeNull()

        prefs.clear()
        expect(prefs.keys().isEmpty()).toBe(true)
        expect(WebBrowserDomBridge.localStorageGetItem("genericui:ui.theme")).toBeNull()
        expect(WebBrowserDomBridge.localStorageGetItem("genericui:ui.zoom")).toBeNull()
        expect(WebBrowserDomBridge.localStorageGetItem("browser_addon:session_id")).toEqual("ext-99999")
        expect(WebBrowserDomBridge.localStorageGetItem("analytics_sdk_flag")).toEqual("enabled")

        expect(ImageLoader.isWebBrowserManaged).toBe(true)
        expect(ImageCacheManager.isWebBrowserManaged).toBe(true)
        expect(ImageLoader.activeNativeCodec?.usesBrowserManagedImageLoading).toEqual(true)

        val sampleImg = ImageBuffer(4, 4, PixelFormat.RGBA_8888).fill(RgbaColor(10, 120, 240, 1f))
        val encodedPng = LibPngCodec.encode(sampleImg)

        ImageCacheManager.putInCache("https://cdn.example.com/sprite.png", encodedPng, sampleImg)
        expect(ImageLoader.isCached("https://cdn.example.com/sprite.png")).toBe(false)
        expect(ImageCacheManager.cachedFileCount).toEqual(0)
        expect(ImageLoader.cachedDiskByteSize).toEqual(0L)
        expect(ImageLoader.cacheDirectory.listFiles().isEmpty()).toBe(true)

        val rawRes = ResourceID(
            id = ResourceType.RAW.buildNumericId(42),
            type = ResourceType.RAW,
            name = "preload_config",
            relativePath = "raw/preload_config.json"
        )
        WebResourceResolverImpl.registerPreloadedResource(rawRes, "{\"preloaded\":true}", "application/json")
        val resolver = factory.createResourceResolver() as WebResourceResolverImpl
        val streamById = resolver.openResourceStream(rawRes)
        expect(streamById).toBeNotNull(); if (streamById == null) throw AssertionError("Expected streamById to be non-null")
        expect(streamById is KNodeReadable).toBe(true)
        val payload = streamById.readAll().await()
        expect(payload.toString(KNodeBufferEncoding.UTF8)).toEqual("{\"preloaded\":true}")
        streamById.close().await()

        prefs.dispose()

    }


    it("testWebKNodeRuntimeConfigurationAndSocketIoContract") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.configureKNodeRuntime(KNodeEventLoop())

        val unsupported = RawSocketUnsupportedException(protocol = "UDP", backendName = "web")
        expect(unsupported.protocol).toEqual("UDP")

        val evt = SioParser.encodeEvent("workspace:hello", listOf("web-client"))
        val decoded = SioParser.decode(evt.textFrame)
        expect(decoded.type).toEqual(SioPacketType.EVENT)
        expect(decoded.eventName()).toEqual("workspace:hello")
        expect(decoded.eventArgs()).toEqual(listOf("web-client"))

    }
}
