package io.github.mashirojkb.pickupcode.localapi

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL

class PickupLocalApiControllerTest {

    private val rules = listOf(
        StationRule(stationNumber = 1, displayName = "1号快递房", keywords = listOf("1号房"), badgeNumber = 1),
        StationRule(stationNumber = 3, displayName = "3号快递房", keywords = listOf("3号房"), badgeNumber = 3)
    )

    private fun sampleItem(
        id: Long,
        code: String,
        station: Int = 1,
        remark: String = "",
        picked: Boolean = false
    ) = PickupItemEntity(
        id = id,
        code = code,
        stationNumber = station,
        stationRawName = "",
        productName = remark,
        isCustomRemark = remark.isNotEmpty(),
        rawMessage = "取件码 $code",
        source = PickupItemEntity.SOURCE_SMS,
        senderOrPackage = "10690000",
        isPickedUp = picked,
        pickedUpAt = if (picked) 2_000L + id else null,
        createdAt = 1_000L + id,
        updatedAt = 1_500L + id
    )

    private fun controller(dataSource: FakeDataSource) =
        PickupLocalApiController(dataSource = dataSource, appVersion = "3.8.0-test")

    private fun request(
        method: String,
        path: String,
        query: Map<String, String> = emptyMap(),
        body: String = "",
        headers: Map<String, String> = emptyMap()
    ): LocalApiRequest {
        val merged = linkedMapOf("Host" to "127.0.0.1:$LOCAL_API_PORT")
        if (body.isNotEmpty()) merged["Content-Type"] = "application/json"
        merged.putAll(headers)
        return LocalApiRequest(
            method = method,
            path = path,
            query = query,
            headers = merged,
            body = body
        )
    }

    @Test
    fun `health reports counts and rejects browser origins and non loopback hosts`() = runBlocking {
        val source = FakeDataSource(
            listOf(
                sampleItem(1, "1-2-3045"),
                sampleItem(2, "3-1-1001", station = 3, remark = "洗衣液"),
                sampleItem(3, "1-2-3046", picked = true)
            ),
            rules
        )
        val api = controller(source)

        val health = api.handle(request("GET", "/api/health"))
        assertEquals(200, health.status)
        val json = JSONObject(health.body)
        assertEquals(true, json.getBoolean("ok"))
        assertEquals("pickup-code", json.getString("app"))
        assertEquals(2, json.getInt("pendingCount"))
        assertEquals(1, json.getInt("pickedCount"))
        assertEquals(true, json.getBoolean("smsPermissionGranted"))

        val browser = api.handle(request("GET", "/api/health", headers = mapOf("Origin" to "https://example.com")))
        assertEquals(403, browser.status)

        val remoteHost = api.handle(request("GET", "/api/health", headers = mapOf("Host" to "192.168.1.2:$LOCAL_API_PORT")))
        assertEquals(403, remoteHost.status)
    }

    @Test
    fun `list filters by status and station and detail exposes raw message`() = runBlocking {
        val source = FakeDataSource(
            listOf(
                sampleItem(1, "1-2-3045"),
                sampleItem(2, "3-1-1001", station = 3, remark = "洗衣液"),
                sampleItem(3, "1-2-3046", picked = true)
            ),
            rules
        )
        val api = controller(source)

        val all = JSONArray(api.handle(request("GET", "/api/pickups")).body)
        assertEquals(3, all.length())

        val pendingAtThree = JSONArray(
            api.handle(request("GET", "/api/pickups", query = mapOf("status" to "pending", "stationNumber" to "3"))).body
        )
        assertEquals(1, pendingAtThree.length())
        assertEquals("3号快递房", pendingAtThree.getJSONObject(0).getString("stationName"))
        assertEquals("洗衣液", pendingAtThree.getJSONObject(0).getString("productName"))
        assertFalse(pendingAtThree.getJSONObject(0).has("rawMessage"))

        val picked = JSONArray(api.handle(request("GET", "/api/pickups", query = mapOf("status" to "picked"))).body)
        assertEquals(1, picked.length())
        assertEquals("1-2-3046", picked.getJSONObject(0).getString("code"))

        val detail = api.handle(request("GET", "/api/pickups/2"))
        assertEquals(200, detail.status)
        assertEquals("取件码 3-1-1001", JSONObject(detail.body).getString("rawMessage"))

        val missing = api.handle(request("GET", "/api/pickups/99"))
        assertEquals(404, missing.status)
    }

    @Test
    fun `mutations add mark picked restore update move and delete records`() = runBlocking {
        val source = FakeDataSource(listOf(sampleItem(1, "1-2-3045")), rules)
        val api = controller(source)

        val added = api.handle(
            request("POST", "/api/pickups", body = JSONObject().put("code", "3-1-1001").put("stationNumber", 3).put("productName", "牛奶").toString())
        )
        assertEquals(200, added.status)
        val addedItem = JSONObject(added.body).getJSONObject("item")
        val addedId = addedItem.getLong("id")
        assertEquals("3号快递房", addedItem.getString("stationName"))

        val duplicate = api.handle(
            request("POST", "/api/pickups", body = JSONObject().put("code", "3-1-1001").put("stationNumber", 3).put("productName", "酸奶").toString())
        )
        assertEquals(200, duplicate.status)
        assertEquals("酸奶", JSONObject(duplicate.body).getJSONObject("item").getString("productName"))
        assertEquals(2, source.items.size)

        val picked = api.handle(
            request("POST", "/api/pickups/$addedId/picked", body = JSONObject().put("picked", true).toString())
        )
        assertEquals(200, picked.status)
        assertTrue(source.items.first { it.id == addedId }.isPickedUp)

        val restored = api.handle(
            request("POST", "/api/pickups/$addedId/picked", body = JSONObject().put("picked", false).toString())
        )
        assertEquals(200, restored.status)
        assertFalse(source.items.first { it.id == addedId }.isPickedUp)

        val remarked = api.handle(
            request("POST", "/api/pickups/$addedId/remark", body = JSONObject().put("remark", "两箱牛奶").toString())
        )
        assertEquals(200, remarked.status)
        assertEquals("两箱牛奶", source.items.first { it.id == addedId }.productName)

        val moved = api.handle(
            request("POST", "/api/pickups/$addedId/station", body = JSONObject().put("stationNumber", 1).toString())
        )
        assertEquals(200, moved.status)
        assertEquals(1, source.items.first { it.id == addedId }.stationNumber)

        val invalidStation = api.handle(
            request("POST", "/api/pickups/$addedId/station", body = JSONObject().put("stationNumber", 99).toString())
        )
        assertEquals(400, invalidStation.status)

        val deleted = api.handle(request("POST", "/api/pickups/$addedId/delete", body = "{}"))
        assertEquals(200, deleted.status)
        assertFalse(source.items.any { it.id == addedId })

        val deleteMissing = api.handle(request("POST", "/api/pickups/$addedId/delete", body = "{}"))
        assertEquals(404, deleteMissing.status)
    }

    @Test
    fun `sync ingest and clear history require expected payloads`() = runBlocking {
        val source = FakeDataSource(
            listOf(sampleItem(1, "1-2-3045"), sampleItem(2, "1-2-3046", picked = true)),
            rules
        )
        val api = controller(source)

        val sync = api.handle(request("POST", "/api/sync"))
        assertEquals(200, sync.status)
        assertEquals(1, JSONObject(sync.body).getInt("changed"))

        val ingested = api.handle(
            request("POST", "/api/messages", body = JSONObject().put("rawText", "凭取件码 7-1-1234 到3号房取件").toString())
        )
        assertEquals(200, ingested.status)
        assertEquals(1, JSONObject(ingested.body).getInt("affected"))

        val unconfirmed = api.handle(request("POST", "/api/history/clear", body = "{}"))
        assertEquals(400, unconfirmed.status)

        val cleared = api.handle(request("POST", "/api/history/clear", body = JSONObject().put("confirm", true).toString()))
        assertEquals(200, cleared.status)
        assertEquals(1, JSONObject(cleared.body).getInt("deleted"))
    }

    @Test
    fun `mcp speaks initialize tools list tools call and notifications`() = runBlocking {
        val source = FakeDataSource(
            listOf(sampleItem(1, "1-2-3045"), sampleItem(2, "3-1-1001", station = 3, remark = "洗衣液")),
            rules
        )
        val api = controller(source)

        val initialize = api.handle(
            request(
                "POST",
                "/mcp",
                body = JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("id", 1)
                    .put("method", "initialize")
                    .put("params", JSONObject().put("protocolVersion", "2025-06-18"))
                    .toString()
            )
        )
        assertEquals(200, initialize.status)
        val initResult = JSONObject(initialize.body).getJSONObject("result")
        assertEquals("2025-06-18", initResult.getString("protocolVersion"))
        assertEquals("pickup-code-local", initResult.getJSONObject("serverInfo").getString("name"))

        val notification = api.handle(
            request(
                "POST",
                "/mcp",
                body = JSONObject().put("jsonrpc", "2.0").put("method", "notifications/initialized").toString()
            )
        )
        assertEquals(202, notification.status)
        assertEquals("", notification.body)

        val list = api.handle(
            request("POST", "/mcp", body = JSONObject().put("jsonrpc", "2.0").put("id", 2).put("method", "tools/list").toString())
        )
        assertEquals(200, list.status)
        val names = JSONObject(list.body).getJSONObject("result").getJSONArray("tools").let { tools ->
            (0 until tools.length()).map { tools.getJSONObject(it).getString("name") }
        }
        assertTrue(names.containsAll(listOf("summarize", "list_pickups", "add_pickup", "set_picked", "sync")))

        val summarize = api.handle(
            request(
                "POST",
                "/mcp",
                body = JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("id", 3)
                    .put("method", "tools/call")
                    .put("params", JSONObject().put("name", "summarize").put("arguments", JSONObject()))
                    .toString()
            )
        )
        val summarizedText = JSONObject(summarize.body)
            .getJSONObject("result")
            .getJSONArray("content")
            .getJSONObject(0)
            .getString("text")
        assertTrue(summarizedText.contains("待取 2 件"))
        assertTrue(summarizedText.contains("3号快递房"))

        val missingTool = api.handle(
            request(
                "POST",
                "/mcp",
                body = JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("id", 4)
                    .put("method", "tools/call")
                    .put("params", JSONObject().put("name", "not_a_tool"))
                    .toString()
            )
        )
        assertEquals(-32602, JSONObject(missingTool.body).getJSONObject("error").getInt("code"))

        val executionError = api.handle(
            request(
                "POST",
                "/mcp",
                body = JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("id", 5)
                    .put("method", "tools/call")
                    .put(
                        "params",
                        JSONObject()
                            .put("name", "set_picked")
                            .put("arguments", JSONObject().put("id", 999).put("picked", true))
                    )
                    .toString()
            )
        )
        val executionJson = JSONObject(executionError.body)
        assertTrue("expected tool result, got $executionJson", executionJson.has("result"))
        val executionResult = executionJson.getJSONObject("result")
        assertTrue(executionResult.getBoolean("isError"))
        assertTrue(executionResult.getJSONArray("content").getJSONObject(0).getString("text").contains("pickup not found"))

        val parseError = api.handle(request("POST", "/mcp", body = "{invalid"))
        assertEquals(400, parseError.status)
        assertEquals(-32700, JSONObject(parseError.body).getJSONObject("error").getInt("code"))
    }

    @Test
    fun `http server handles loopback requests and JSON body end to end`() = runBlocking {
        val source = FakeDataSource(listOf(sampleItem(1, "1-2-3045")), rules)
        val port = findFreePort()
        val api = PickupLocalApiController(source, "3.8.0-test", port)
        val server = LocalHttpServer(
            bindAddress = InetAddress.getByName("127.0.0.1"),
            port = port,
            handler = api::handle
        )
        server.start()
        try {
            val healthConnection = URL("http://127.0.0.1:$port/api/health").openConnection() as HttpURLConnection
            healthConnection.requestMethod = "GET"
            assertEquals(200, healthConnection.responseCode)
            val healthBody = healthConnection.inputStream.bufferedReader().use { it.readText() }
            assertEquals(1, JSONObject(healthBody).getInt("pendingCount"))
            healthConnection.disconnect()

            val addConnection = URL("http://127.0.0.1:$port/api/pickups").openConnection() as HttpURLConnection
            addConnection.requestMethod = "POST"
            addConnection.doOutput = true
            addConnection.setRequestProperty("Content-Type", "application/json")
            addConnection.outputStream.use { output ->
                output.write(JSONObject().put("code", "3-1-1001").put("stationNumber", 3).toString().toByteArray())
            }
            assertEquals(200, addConnection.responseCode)
            val addBody = addConnection.inputStream.bufferedReader().use { it.readText() }
            assertEquals("3-1-1001", JSONObject(addBody).getJSONObject("item").getString("code"))
            addConnection.disconnect()

            val rawRequest = buildString {
                append("POST /api/pickups/1/delete HTTP/1.1\r\n")
                append("Host: 127.0.0.1:$port\r\n")
                append("Content-Type: application/json\r\n")
                append("Origin: https://example.com\r\n")
                append("Content-Length: 2\r\n")
                append("Connection: close\r\n\r\n{}")
            }
            val rawResponse = Socket("127.0.0.1", port).use { socket ->
                socket.soTimeout = 5000
                socket.getOutputStream().write(rawRequest.toByteArray())
                socket.getOutputStream().flush()
                socket.getInputStream().bufferedReader().use { it.readText() }
            }
            assertTrue(rawResponse.startsWith("HTTP/1.1 403"))
            assertTrue(source.items.any { it.id == 1L })
        } finally {
            server.stop()
        }
    }

    private fun findFreePort(): Int {
        return ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }
    }

    private class FakeDataSource(
        initial: List<PickupItemEntity>,
        private val rules: List<StationRule>
    ) : PickupLocalDataSource {
        val items = initial.toMutableList()
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1
        var smsPermissionGranted = true
        var syncChanged = 1

        override suspend fun snapshot(): LocalApiSnapshot =
            LocalApiSnapshot(items.toList(), rules, smsPermissionGranted)

        override suspend fun sync(): Int = syncChanged

        override suspend fun ingestMessage(rawText: String): Int {
            items.add(
                PickupItemEntity(
                    id = nextId++,
                    code = "7-1-1234",
                    stationNumber = 3,
                    stationRawName = "3号房",
                    productName = "新包裹",
                    rawMessage = rawText,
                    source = PickupItemEntity.SOURCE_MANUAL,
                    senderOrPackage = "local_api",
                    createdAt = 5_000L,
                    updatedAt = 5_000L
                )
            )
            return 1
        }

        override suspend fun addPickup(code: String, stationNumber: Int, productName: String): MutationResult {
            val normalized = code.trim().uppercase()
            val existing = items.firstOrNull {
                !it.isPickedUp && it.stationNumber == stationNumber && it.code.equals(normalized, true)
            }
            if (existing != null) {
                val merged = existing.copy(productName = productName.trim(), isCustomRemark = true)
                items[items.indexOf(existing)] = merged
                return MutationResult(MutationStatus.OK, merged, "合并备注")
            }
            val item = PickupItemEntity(
                id = nextId++,
                code = normalized,
                stationNumber = stationNumber,
                productName = productName.trim(),
                rawMessage = "",
                source = PickupItemEntity.SOURCE_MANUAL,
                senderOrPackage = "local_api",
                createdAt = 6_000L,
                updatedAt = 6_000L
            )
            items.add(item)
            return MutationResult(MutationStatus.OK, item, "新增")
        }

        override suspend fun updatePickup(
            id: Long,
            code: String?,
            stationNumber: Int?,
            productName: String?
        ): MutationResult {
            val index = items.indexOfFirst { it.id == id }
            if (index < 0) return MutationResult(MutationStatus.NOT_FOUND)
            val current = items[index]
            val updated = current.copy(
                code = code?.uppercase() ?: current.code,
                stationNumber = stationNumber ?: current.stationNumber,
                productName = productName?.trim() ?: current.productName,
                isCustomRemark = if (productName != null) true else current.isCustomRemark
            )
            if (!updated.isPickedUp && items.any {
                    it.id != id && !it.isPickedUp && it.code == updated.code && it.stationNumber == updated.stationNumber
                }
            ) {
                return MutationResult(MutationStatus.CONFLICT, message = "duplicate")
            }
            items[index] = updated
            return MutationResult(MutationStatus.OK, updated)
        }

        override suspend fun setPicked(id: Long, picked: Boolean): MutationResult {
            val index = items.indexOfFirst { it.id == id }
            if (index < 0) return MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
            val updated = items[index].copy(
                isPickedUp = picked,
                pickedUpAt = if (picked) 7_000L else null
            )
            items[index] = updated
            return MutationResult(MutationStatus.OK, updated)
        }

        override suspend fun deletePickup(id: Long): MutationResult {
            val removed = items.removeAll { it.id == id }
            return if (removed) {
                MutationResult(MutationStatus.OK)
            } else {
                MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
            }
        }

        override suspend fun clearHistory(): Int {
            val before = items.size
            items.removeAll { it.isPickedUp }
            return before - items.size
        }
    }
}
