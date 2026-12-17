package io.github.mashirojkb.pickupcode.localapi

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.Instant

const val LOCAL_API_PORT = 18765
const val LOCAL_API_VERSION = 1
const val LOCAL_API_MAX_BODY_BYTES = 1024 * 1024

data class LocalApiRequest(
    val method: String,
    val path: String,
    val query: Map<String, String> = emptyMap(),
    val headers: Map<String, String> = emptyMap(),
    val body: String = ""
)

data class LocalApiResponse(
    val status: Int,
    val body: String,
    val contentType: String = "application/json; charset=utf-8"
)

enum class MutationStatus {
    OK,
    NOT_FOUND,
    CONFLICT,
    INVALID
}

data class MutationResult(
    val status: MutationStatus,
    val item: PickupItemEntity? = null,
    val message: String? = null
)

data class LocalApiSnapshot(
    val items: List<PickupItemEntity>,
    val stationRules: List<StationRule>,
    val smsPermissionGranted: Boolean
)

interface PickupLocalDataSource {
    suspend fun snapshot(): LocalApiSnapshot
    suspend fun sync(): Int
    suspend fun ingestMessage(rawText: String): Int
    suspend fun addPickup(code: String, stationNumber: Int, productName: String): MutationResult
    suspend fun updatePickup(
        id: Long,
        code: String?,
        stationNumber: Int?,
        productName: String?
    ): MutationResult
    suspend fun setPicked(id: Long, picked: Boolean): MutationResult
    suspend fun deletePickup(id: Long): MutationResult
    suspend fun clearHistory(): Int
}

private class LocalApiHttpException(
    val status: Int,
    override val message: String
) : RuntimeException(message)

private data class ToolCallResult(
    val text: String,
    val isError: Boolean = false
)

private class UnknownToolException(message: String) : IllegalArgumentException(message)

class PickupLocalApiController(
    private val dataSource: PickupLocalDataSource,
    private val appVersion: String,
    private val port: Int = LOCAL_API_PORT
) {
    suspend fun handle(request: LocalApiRequest): LocalApiResponse {
        return try {
            enforceRequestSafety(request)
            val method = request.method.uppercase()
            val path = normalizePath(request.path)
            when {
                path == "/mcp" -> handleMcp(request, method)
                path == "/api/health" -> handleHealth(method)
                path == "/api/pickups" -> handlePickups(request, method)
                path == "/api/sync" -> handleSync(method)
                path == "/api/messages" -> handleMessages(request, method)
                path == "/api/history/clear" -> handleClearHistory(request, method)
                else -> handlePickupRoute(request, method, path)
            }
        } catch (error: LocalApiHttpException) {
            errorResponse(error.status, error.message)
        } catch (error: JSONException) {
            errorResponse(400, "invalid JSON: ${error.message ?: "parse error"}")
        } catch (error: Throwable) {
            errorResponse(500, error.message ?: "internal error")
        }
    }

    private fun enforceRequestSafety(request: LocalApiRequest) {
        val headers = request.headers.keys.associate { it.lowercase() to request.headers.getValue(it) }
        if (headers.containsKey("origin")) {
            throw LocalApiHttpException(403, "browser origins are not allowed")
        }
        val host = headers["host"]?.trim()?.lowercase()
        if (!host.isNullOrEmpty()) {
            val allowedHosts = setOf(
                "127.0.0.1",
                "127.0.0.1:$port",
                "localhost",
                "localhost:$port"
            )
            if (host !in allowedHosts) {
                throw LocalApiHttpException(403, "host not allowed")
            }
        }
        if (request.body.toByteArray(Charsets.UTF_8).size > LOCAL_API_MAX_BODY_BYTES) {
            throw LocalApiHttpException(413, "request body is too large")
        }
    }

    private suspend fun handleHealth(method: String): LocalApiResponse {
        if (method != "GET") return methodNotAllowed("GET")
        val snapshot = dataSource.snapshot()
        val pending = snapshot.items.count { !it.isPickedUp }
        val picked = snapshot.items.size - pending
        val body = JSONObject()
            .put("ok", true)
            .put("app", "pickup-code")
            .put("version", appVersion)
            .put("apiVersion", LOCAL_API_VERSION)
            .put("localApi", true)
            .put("port", port)
            .put("smsPermissionGranted", snapshot.smsPermissionGranted)
            .put("pendingCount", pending)
            .put("pickedCount", picked)
        return jsonResponse(200, body)
    }

    private suspend fun handlePickups(request: LocalApiRequest, method: String): LocalApiResponse {
        return when (method) {
            "GET" -> {
                val snapshot = dataSource.snapshot()
                val status = request.query["status"]?.lowercase() ?: "all"
                if (status !in setOf("all", "pending", "picked")) {
                    throw LocalApiHttpException(400, "status must be one of: all, pending, picked")
                }
                val stationNumber = parseOptionalQueryInt(request.query, "stationNumber")
                val filtered = snapshot.items.filter { item ->
                    val statusMatches = when (status) {
                        "pending" -> !item.isPickedUp
                        "picked" -> item.isPickedUp
                        else -> true
                    }
                    statusMatches && (stationNumber == null || item.stationNumber == stationNumber)
                }
                jsonResponse(200, itemsJson(filtered, snapshot.stationRules, detailed = false))
            }
            "POST" -> {
                val body = parseJsonObject(request)
                val code = requireString(body, "code").trim()
                if (code.isEmpty()) throw LocalApiHttpException(400, "code must not be empty")
                val stationNumber = optionalInt(body, "stationNumber") ?: 0
                validateStationNumber(stationNumber, dataSource.snapshot().stationRules, allowUnclassified = true)
                val productName = optionalString(body, "productName") ?: optionalString(body, "remark") ?: ""
                val mutation = dataSource.addPickup(code, stationNumber, productName)
                mutationResponse(mutation, "已添加取件码：${mutation.item?.code ?: code.uppercase()}")
            }
            else -> methodNotAllowed("GET, POST")
        }
    }

    private suspend fun handleSync(method: String): LocalApiResponse {
        if (method != "POST") return methodNotAllowed("POST")
        val changed = dataSource.sync()
        val snapshot = dataSource.snapshot()
        val pending = snapshot.items.count { !it.isPickedUp }
        val message = when {
            !snapshot.smsPermissionGranted ->
                "未授予短信读取权限，无法扫描短信；仍可使用手动接口管理取件码"
            changed > 0 -> "同步完成，新增或更新 $changed 条取件码"
            else -> "同步完成，没有新的取件码"
        }
        val body = JSONObject()
            .put("ok", true)
            .put("changed", changed)
            .put("smsPermissionGranted", snapshot.smsPermissionGranted)
            .put("pendingCount", pending)
            .put("pickedCount", snapshot.items.size - pending)
            .put("message", message)
        return jsonResponse(200, body)
    }

    private suspend fun handleMessages(request: LocalApiRequest, method: String): LocalApiResponse {
        if (method != "POST") return methodNotAllowed("POST")
        val body = parseJsonObject(request)
        val rawText = requireString(body, "rawText").trim()
        if (rawText.isEmpty()) throw LocalApiHttpException(400, "rawText must not be empty")
        val affected = dataSource.ingestMessage(rawText)
        val message = if (affected > 0) {
            "已从消息中解析并写入 $affected 条取件码"
        } else {
            "未识别到新的取件码（可能是营销短信、已取件或重复短信）"
        }
        return jsonResponse(
            200,
            JSONObject().put("ok", true).put("affected", affected).put("message", message)
        )
    }

    private suspend fun handleClearHistory(
        request: LocalApiRequest,
        method: String
    ): LocalApiResponse {
        if (method != "POST") return methodNotAllowed("POST")
        val body = parseJsonObject(request)
        if (!requireBoolean(body, "confirm")) {
            throw LocalApiHttpException(400, "confirm must be true to clear picked history")
        }
        val deleted = dataSource.clearHistory()
        return jsonResponse(200, JSONObject().put("ok", true).put("deleted", deleted))
    }

    private suspend fun handlePickupRoute(
        request: LocalApiRequest,
        method: String,
        path: String
    ): LocalApiResponse {
        val itemMatch = Regex("^/api/pickups/(\\d+)$").matchEntire(path)
        if (itemMatch != null) {
            val id = parseId(itemMatch.groupValues[1])
            return when (method) {
                "GET" -> {
                    val snapshot = dataSource.snapshot()
                    val item = snapshot.items.firstOrNull { it.id == id }
                        ?: throw LocalApiHttpException(404, "pickup not found: $id")
                    jsonResponse(200, recordJson(item, snapshot.stationRules, detailed = true))
                }
                "POST" -> {
                    val body = parseJsonObject(request)
                    val code = if (body.has("code")) requireString(body, "code").trim() else null
                    if (code != null && code.isEmpty()) {
                        throw LocalApiHttpException(400, "code must not be empty")
                    }
                    val stationNumber = optionalInt(body, "stationNumber")
                    if (stationNumber != null) {
                        validateStationNumber(
                            stationNumber,
                            dataSource.snapshot().stationRules,
                            allowUnclassified = true
                        )
                    }
                    val productName = when {
                        body.has("productName") -> stringValue(body, "productName")
                        body.has("remark") -> stringValue(body, "remark")
                        else -> null
                    }
                    if (code == null && stationNumber == null && productName == null) {
                        throw LocalApiHttpException(
                            400,
                            "provide at least one of: code, stationNumber, productName"
                        )
                    }
                    mutationResponse(
                        dataSource.updatePickup(id, code, stationNumber, productName),
                        "已更新取件码记录"
                    )
                }
                else -> methodNotAllowed("GET, POST")
            }
        }

        val actionMatch = Regex("^/api/pickups/(\\d+)/(picked|remark|station|delete)$").matchEntire(path)
        if (actionMatch != null) {
            if (method != "POST") return methodNotAllowed("POST")
            val id = parseId(actionMatch.groupValues[1])
            val action = actionMatch.groupValues[2]
            return when (action) {
                "picked" -> {
                    val body = parseJsonObject(request)
                    val picked = requireBoolean(body, "picked")
                    mutationResponse(
                        dataSource.setPicked(id, picked),
                        if (picked) "已标记为已取" else "已恢复为待取"
                    )
                }
                "remark" -> {
                    val body = parseJsonObject(request)
                    if (!body.has("remark")) throw LocalApiHttpException(400, "remark is required")
                    val remark = stringValue(body, "remark")
                    mutationResponse(dataSource.updatePickup(id, null, null, remark), "已更新商品备注")
                }
                "station" -> {
                    val body = parseJsonObject(request)
                    val stationNumber = requireInt(body, "stationNumber")
                    validateStationNumber(
                        stationNumber,
                        dataSource.snapshot().stationRules,
                        allowUnclassified = true
                    )
                    mutationResponse(
                        dataSource.updatePickup(id, null, stationNumber, null),
                        "已移动快递房"
                    )
                }
                "delete" -> mutationResponse(dataSource.deletePickup(id), "已删除取件码")
                else -> errorResponse(404, "not found")
            }
        }

        return errorResponse(404, "not found")
    }

    private suspend fun mutationResponse(result: MutationResult, successMessage: String): LocalApiResponse {
        return when (result.status) {
            MutationStatus.OK -> {
                val snapshot = dataSource.snapshot()
                val body = JSONObject()
                    .put("ok", true)
                    .put("message", result.message ?: successMessage)
                if (result.item != null) {
                    body.put("item", recordJson(result.item, snapshot.stationRules, detailed = true))
                }
                jsonResponse(200, body)
            }
            MutationStatus.NOT_FOUND ->
                errorResponse(404, result.message ?: "pickup not found")
            MutationStatus.CONFLICT ->
                errorResponse(409, result.message ?: "pickup already exists in this station")
            MutationStatus.INVALID ->
                errorResponse(400, result.message ?: "invalid request")
        }
    }

    private fun itemsJson(
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        detailed: Boolean
    ): JSONArray {
        val order = stationRules.associate { it.stationNumber to it }
        val sorted = items.sortedWith(
            compareBy<PickupItemEntity> { item ->
                order[item.stationNumber]?.let { stationRules.indexOf(it) } ?: Int.MAX_VALUE
            }.thenBy { item -> item.stationNumber }.thenComparator { first, second ->
                PickupItemEntity.compareCodesNaturally(first.code, second.code)
            }.thenByDescending { it.createdAt }
        )
        return JSONArray().apply {
            sorted.forEach { put(recordJson(it, stationRules, detailed)) }
        }
    }

    private fun recordJson(
        item: PickupItemEntity,
        stationRules: List<StationRule>,
        detailed: Boolean
    ): JSONObject {
        val rule = stationRules.firstOrNull { it.stationNumber == item.stationNumber }
        val stationName = when {
            item.stationNumber <= 0 -> "待分类快递房"
            rule != null -> rule.displayName
            else -> "${item.stationNumber}号快递房"
        }
        val obj = JSONObject()
            .put("id", item.id)
            .put("code", item.code)
            .put("stationNumber", item.stationNumber)
            .put("stationName", stationName)
            .put("stationBadgeNumber", rule?.badgeNumber ?: JSONObject.NULL)
            .put("productName", item.productName)
            .put("source", item.source)
            .put("isPickedUp", item.isPickedUp)
            .put("status", if (item.isPickedUp) "picked" else "pending")
            .put("createdAt", item.createdAt)
            .put("createdAtIso", Instant.ofEpochMilli(item.createdAt).toString())
            .put("updatedAt", item.updatedAt)
            .put("updatedAtIso", Instant.ofEpochMilli(item.updatedAt).toString())
            .put("pickedUpAt", item.pickedUpAt ?: JSONObject.NULL)
        if (detailed) {
            obj.put("isCustomRemark", item.isCustomRemark)
                .put("rawMessage", item.rawMessage)
                .put("senderOrPackage", item.senderOrPackage)
                .put("expressCompany", item.expressCompany)
        }
        return obj
    }

    private suspend fun handleMcp(request: LocalApiRequest, method: String): LocalApiResponse {
        if (method != "POST") return methodNotAllowed("POST")
        val rawBody = request.body.trim()
        if (rawBody.isEmpty()) {
            return mcpRawResponse(400, mcpError(null, -32700, "Parse error: empty body"))
        }
        val message = try {
            JSONObject(rawBody)
        } catch (_: JSONException) {
            return mcpRawResponse(400, mcpError(null, -32700, "Parse error"))
        }
        val id = if (message.has("id")) message.opt("id") else null
        val rpcMethod = message.opt("method") as? String
        if (rpcMethod.isNullOrBlank()) {
            return mcpRawResponse(200, mcpError(id, -32600, "Invalid Request"))
        }
        if (!message.has("id") || rpcMethod.startsWith("notifications/")) {
            return LocalApiResponse(status = 202, body = "")
        }
        val params = message.optJSONObject("params") ?: JSONObject()
        return try {
            val result = when (rpcMethod) {
                "initialize" -> initializeResult(params)
                "ping" -> JSONObject()
                "tools/list" -> JSONObject().put("tools", mcpTools())
                "tools/call" -> callMcpTool(params)
                else -> return mcpRawResponse(200, mcpError(id, -32601, "Method not found: $rpcMethod"))
            }
            mcpRawResponse(200, mcpResult(id, result))
        } catch (error: LocalApiHttpException) {
            mcpRawResponse(200, mcpError(id, -32602, error.message))
        } catch (error: Throwable) {
            mcpRawResponse(200, mcpError(id, -32603, error.message ?: "internal error"))
        }
    }

    private fun initializeResult(params: JSONObject): JSONObject {
        val requested = params.optString("protocolVersion")
        val protocolVersion = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(requested)) {
            requested
        } else {
            "2025-06-18"
        }
        return JSONObject()
            .put("protocolVersion", protocolVersion)
            .put(
                "capabilities",
                JSONObject().put("tools", JSONObject().put("listChanged", false))
            )
            .put(
                "serverInfo",
                JSONObject().put("name", "pickup-code-local").put("version", appVersion)
            )
            .put(
                "instructions",
                "管理本机取件码。数据仅存于手机本地；写操作会直接修改 App 内的取件码、备注、快递房和已取状态。"
            )
    }

    private suspend fun callMcpTool(params: JSONObject): JSONObject {
        val name = params.opt("name") as? String
            ?: throw LocalApiHttpException(400, "params.name is required")
        val args = params.optJSONObject("arguments") ?: JSONObject()
        val outcome = try {
            when (name) {
                "summarize" -> ToolCallResult(summarizeText(args.optInt("maxChars", 2000)))
                "list_pickups" -> ToolCallResult(toolListPickups(args), false)
                "get_pickup" -> ToolCallResult(toolGetPickup(args), false)
                "sync" -> ToolCallResult(toolSync(), false)
                "ingest_message" -> ToolCallResult(toolIngestMessage(args), false)
                "add_pickup" -> ToolCallResult(toolAddPickup(args), false)
                "update_pickup" -> ToolCallResult(toolUpdatePickup(args), false)
                "set_picked" -> ToolCallResult(toolSetPicked(args), false)
                "delete_pickup" -> ToolCallResult(toolDeletePickup(args), false)
                "clear_history" -> ToolCallResult(toolClearHistory(args), false)
                else -> throw UnknownToolException("tool not found: $name")
            }
        } catch (error: UnknownToolException) {
            throw LocalApiHttpException(400, error.message ?: "tool not found: $name")
        } catch (error: Throwable) {
            ToolCallResult(error.message ?: "tool call failed", isError = true)
        }
        val content = JSONArray().put(
            JSONObject().put("type", "text").put("text", outcome.text)
        )
        return JSONObject().put("content", content).put("isError", outcome.isError)
    }

    private suspend fun summarizeText(maxChars: Int): String {
        val snapshot = dataSource.snapshot()
        val pending = snapshot.items.filter { !it.isPickedUp }
        val pickedCount = snapshot.items.size - pending.size
        if (pending.isEmpty()) {
            return "当前没有待取快递，历史已取 $pickedCount 件。"
        }
        val orderMap = snapshot.stationRules.mapIndexed { index, rule -> rule.stationNumber to index }.toMap()
        val grouped = pending.groupBy { it.stationNumber }.toList().sortedWith(
            compareBy<Pair<Int, List<PickupItemEntity>>> { (station, _) ->
                orderMap[station] ?: Int.MAX_VALUE
            }.thenBy { (station, _) -> station }
        )
        val text = buildString {
            append("待取 ${pending.size} 件，分布在 ${grouped.size} 个快递房；历史已取 $pickedCount 件。\n")
            grouped.forEach { (stationNumber, rawItems) ->
                val rule = snapshot.stationRules.firstOrNull { it.stationNumber == stationNumber }
                val stationName = when {
                    stationNumber <= 0 -> "待分类快递房"
                    rule != null -> rule.displayName
                    else -> "${stationNumber}号快递房"
                }
                val items = rawItems.sortedWith(PickupItemEntity.NaturalCodeComparator)
                append("- $stationName：")
                append(
                    items.joinToString("、") { item ->
                        if (item.productName.isNotBlank()) "${item.code}（${item.productName}）" else item.code
                    }
                )
                append("\n")
            }
        }.trim()
        return text.take(maxChars.coerceAtLeast(100))
    }

    private suspend fun toolListPickups(args: JSONObject): String {
        val snapshot = dataSource.snapshot()
        val status = optionalString(args, "status")?.lowercase() ?: "pending"
        if (status !in setOf("all", "pending", "picked")) {
            throw IllegalArgumentException("status must be one of: all, pending, picked")
        }
        val station = optionalInt(args, "stationNumber")
        val filtered = snapshot.items.filter { item ->
            val matchesStatus = when (status) {
                "pending" -> !item.isPickedUp
                "picked" -> item.isPickedUp
                else -> true
            }
            matchesStatus && (station == null || item.stationNumber == station)
        }
        return JSONObject()
            .put("count", filtered.size)
            .put("items", itemsJson(filtered, snapshot.stationRules, detailed = false))
            .toString(2)
    }

    private suspend fun toolGetPickup(args: JSONObject): String {
        val id = requireInt(args, "id").toLong()
        val snapshot = dataSource.snapshot()
        val item = snapshot.items.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("pickup not found: $id")
        return recordJson(item, snapshot.stationRules, detailed = true).toString(2)
    }

    private suspend fun toolSync(): String {
        val changed = dataSource.sync()
        val snapshot = dataSource.snapshot()
        val pending = snapshot.items.count { !it.isPickedUp }
        val message = when {
            !snapshot.smsPermissionGranted -> "未授予短信读取权限，无法扫描短信"
            changed > 0 -> "同步完成，新增或更新 $changed 条取件码"
            else -> "同步完成，没有新的取件码"
        }
        return JSONObject()
            .put("changed", changed)
            .put("smsPermissionGranted", snapshot.smsPermissionGranted)
            .put("pendingCount", pending)
            .put("pickedCount", snapshot.items.size - pending)
            .put("message", message)
            .toString(2)
    }

    private suspend fun toolIngestMessage(args: JSONObject): String {
        val rawText = requireString(args, "rawText").trim()
        if (rawText.isEmpty()) throw IllegalArgumentException("rawText must not be empty")
        val affected = dataSource.ingestMessage(rawText)
        val message = if (affected > 0) "已解析并写入 $affected 条取件码" else "未识别到新的取件码"
        return JSONObject().put("affected", affected).put("message", message).toString(2)
    }

    private suspend fun toolAddPickup(args: JSONObject): String {
        val code = requireString(args, "code").trim()
        if (code.isEmpty()) throw IllegalArgumentException("code must not be empty")
        val stationNumber = optionalInt(args, "stationNumber") ?: 0
        validateStationNumber(stationNumber, dataSource.snapshot().stationRules, true)
        val productName = optionalString(args, "productName") ?: optionalString(args, "remark") ?: ""
        val result = dataSource.addPickup(code, stationNumber, productName)
        return mutationToolText(result)
    }

    private suspend fun toolUpdatePickup(args: JSONObject): String {
        val id = requireInt(args, "id").toLong()
        val code = if (args.has("code")) requireString(args, "code").trim() else null
        if (code != null && code.isEmpty()) throw IllegalArgumentException("code must not be empty")
        val stationNumber = optionalInt(args, "stationNumber")
        if (stationNumber != null) {
            validateStationNumber(stationNumber, dataSource.snapshot().stationRules, true)
        }
        val productName = when {
            args.has("productName") -> stringValue(args, "productName")
            args.has("remark") -> stringValue(args, "remark")
            else -> null
        }
        if (code == null && stationNumber == null && productName == null) {
            throw IllegalArgumentException("provide at least one of: code, stationNumber, productName")
        }
        return mutationToolText(dataSource.updatePickup(id, code, stationNumber, productName))
    }

    private suspend fun toolSetPicked(args: JSONObject): String {
        val id = requireInt(args, "id").toLong()
        val picked = requireBoolean(args, "picked")
        return mutationToolText(dataSource.setPicked(id, picked))
    }

    private suspend fun toolDeletePickup(args: JSONObject): String {
        val id = requireInt(args, "id").toLong()
        return mutationToolText(dataSource.deletePickup(id))
    }

    private suspend fun toolClearHistory(args: JSONObject): String {
        if (!args.optBoolean("confirm", false)) {
            throw IllegalArgumentException("confirm must be true to clear picked history")
        }
        val deleted = dataSource.clearHistory()
        return JSONObject().put("ok", true).put("deleted", deleted).toString(2)
    }

    private suspend fun mutationToolText(result: MutationResult): String {
        if (result.status != MutationStatus.OK) {
            throw IllegalArgumentException(result.message ?: "operation failed")
        }
        val snapshot = dataSource.snapshot()
        val body = JSONObject().put("ok", true).put("message", result.message ?: "ok")
        if (result.item != null) {
            body.put("item", recordJson(result.item, snapshot.stationRules, detailed = true))
        }
        return body.toString(2)
    }

    private fun mcpTools(): JSONArray {
        fun tool(
            name: String,
            description: String,
            properties: JSONObject,
            required: List<String> = emptyList()
        ): JSONObject = JSONObject()
            .put("name", name)
            .put("description", description)
            .put(
                "inputSchema",
                JSONObject()
                    .put("type", "object")
                    .put("properties", properties)
                    .put("required", JSONArray(required))
            )

        fun intProperty(description: String) =
            JSONObject().put("type", "integer").put("description", description)

        fun stringProperty(description: String) =
            JSONObject().put("type", "string").put("description", description)

        return JSONArray()
            .put(
                tool(
                    "summarize",
                    "汇总当前待取件码、快递房、商品备注和历史已取数量，返回简洁中文文本",
                    JSONObject().put("maxChars", intProperty("返回文本最大长度，默认 2000"))
                )
            )
            .put(
                tool(
                    "list_pickups",
                    "返回取件码的结构化 JSON 列表；默认只返回待取件",
                    JSONObject()
                        .put(
                            "status",
                            JSONObject()
                                .put("type", "string")
                                .put("enum", JSONArray(listOf("pending", "picked", "all")))
                                .put("description", "筛选状态，默认 pending")
                        )
                        .put("stationNumber", intProperty("可选，仅返回指定快递房编号（0 表示待分类）"))
                )
            )
            .put(
                tool(
                    "get_pickup",
                    "获取单条取件码的完整信息，包括原始短信内容",
                    JSONObject().put("id", intProperty("取件码记录 ID")),
                    listOf("id")
                )
            )
            .put(
                tool(
                    "sync",
                    "重新扫描手机最近 7 天短信并同步新取件码（需要短信读取权限）",
                    JSONObject()
                )
            )
            .put(
                tool(
                    "ingest_message",
                    "把一段包含取件码的短信或通知文本交给识别引擎解析并入库",
                    JSONObject().put("rawText", stringProperty("包含取件码的原始文本")),
                    listOf("rawText")
                )
            )
            .put(
                tool(
                    "add_pickup",
                    "手动新增一条取件码；同快递房同码会合并备注",
                    JSONObject()
                        .put("code", stringProperty("取件码"))
                        .put("stationNumber", intProperty("快递房编号，0 表示待分类，默认为 0"))
                        .put("productName", stringProperty("可选商品备注")),
                    listOf("code")
                )
            )
            .put(
                tool(
                    "update_pickup",
                    "修改取件码、快递房或商品备注中的任意一项或多项",
                    JSONObject()
                        .put("id", intProperty("取件码记录 ID"))
                        .put("code", stringProperty("可选，新取件码"))
                        .put("stationNumber", intProperty("可选，新快递房编号，0 表示待分类"))
                        .put("productName", stringProperty("可选，新商品备注；空字符串表示清空")),
                    listOf("id")
                )
            )
            .put(
                tool(
                    "set_picked",
                    "将取件码标记为已取（移入历史）或恢复为待取",
                    JSONObject()
                        .put("id", intProperty("取件码记录 ID"))
                        .put("picked", JSONObject().put("type", "boolean").put("description", "true 标为已取，false 恢复待取")),
                    listOf("id", "picked")
                )
            )
            .put(
                tool(
                    "delete_pickup",
                    "永久删除一条取件码记录（含历史记录）",
                    JSONObject().put("id", intProperty("取件码记录 ID")),
                    listOf("id")
                )
            )
            .put(
                tool(
                    "clear_history",
                    "清空全部已取历史包裹，必须显式传入 confirm=true",
                    JSONObject().put(
                        "confirm",
                        JSONObject().put("type", "boolean").put("description", "必须为 true 才会清空")
                    ),
                    listOf("confirm")
                )
            )
    }

    private fun parseJsonObject(request: LocalApiRequest): JSONObject {
        if (request.body.isBlank()) throw LocalApiHttpException(400, "request body must be a JSON object")
        val contentType = request.headers.entries
            .firstOrNull { it.key.equals("content-type", ignoreCase = true) }
            ?.value
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase()
        if (contentType != "application/json") {
            throw LocalApiHttpException(415, "Content-Type must be application/json")
        }
        return try {
            JSONObject(request.body)
        } catch (_: JSONException) {
            throw LocalApiHttpException(400, "request body must be a valid JSON object")
        }
    }

    private fun validateStationNumber(
        stationNumber: Int,
        stationRules: List<StationRule>,
        allowUnclassified: Boolean
    ) {
        if (stationNumber == 0 && allowUnclassified) return
        if (stationNumber !in 1..100) {
            throw LocalApiHttpException(400, "stationNumber must be between 0 and 100")
        }
        if (stationRules.none { it.stationNumber == stationNumber }) {
            throw LocalApiHttpException(400, "stationNumber not configured: $stationNumber")
        }
    }

    private fun parseOptionalQueryInt(query: Map<String, String>, key: String): Int? {
        val raw = query[key] ?: return null
        return raw.toIntOrNull() ?: throw LocalApiHttpException(400, "$key must be an integer")
    }

    private fun parseId(raw: String): Long {
        return raw.toLongOrNull()?.takeIf { it > 0 }
            ?: throw LocalApiHttpException(400, "invalid pickup id")
    }

    private fun requireString(obj: JSONObject, key: String): String {
        return stringValue(obj, key)
    }

    private fun stringValue(obj: JSONObject, key: String): String {
        val value = obj.opt(key) as? String
            ?: throw LocalApiHttpException(400, "$key must be a string")
        return value
    }

    private fun optionalString(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return requireString(obj, key)
    }

    private fun requireInt(obj: JSONObject, key: String): Int {
        val value = obj.opt(key)
        return when (value) {
            is Int -> value
            is Long -> value.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()
            else -> null
        } ?: throw LocalApiHttpException(400, "$key must be an integer")
    }

    private fun optionalInt(obj: JSONObject, key: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return requireInt(obj, key)
    }

    private fun requireBoolean(obj: JSONObject, key: String): Boolean {
        return obj.opt(key) as? Boolean
            ?: throw LocalApiHttpException(400, "$key must be a boolean")
    }

    private fun normalizePath(path: String): String {
        if (path.isEmpty() || path == "/") return "/"
        return path.trimEnd('/').ifEmpty { "/" }
    }

    private fun methodNotAllowed(allowed: String): LocalApiResponse {
        val body = JSONObject()
            .put("ok", false)
            .put("error", "method not allowed")
            .toString()
        return LocalApiResponse(
            status = 405,
            body = body,
            contentType = "application/json; charset=utf-8"
        )
    }

    private fun errorResponse(status: Int, message: String): LocalApiResponse {
        return LocalApiResponse(
            status = status,
            body = JSONObject().put("ok", false).put("error", message).toString()
        )
    }

    private fun jsonResponse(status: Int, body: JSONObject): LocalApiResponse =
        LocalApiResponse(status = status, body = body.toString())

    private fun jsonResponse(status: Int, body: JSONArray): LocalApiResponse =
        LocalApiResponse(status = status, body = body.toString())

    private fun mcpRawResponse(status: Int, body: JSONObject): LocalApiResponse =
        LocalApiResponse(status = status, body = body.toString())

    private fun mcpResult(id: Any?, result: JSONObject): JSONObject =
        JSONObject().put("jsonrpc", "2.0").put("id", id ?: JSONObject.NULL).put("result", result)

    private fun mcpError(id: Any?, code: Int, message: String): JSONObject =
        JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", id ?: JSONObject.NULL)
            .put("error", JSONObject().put("code", code).put("message", message))
}
