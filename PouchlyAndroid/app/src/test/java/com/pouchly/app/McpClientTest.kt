package com.pouchly.app

import com.pouchly.app.core.util.AppError
import com.pouchly.app.data.remote.mcp.McpClient
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class McpClientTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = McpClient(OkHttpClient(), json)

    @Test
    fun parseInitializeResponse_extractsProtocolVersionAndServerName() {
        val raw = """
            {
              "jsonrpc": "2.0",
              "id": 1,
              "result": {
                "protocolVersion": "2024-11-05",
                "capabilities": { "tools": {} },
                "serverInfo": { "name": "Demo MCP Server", "version": "1.2.0" }
              }
            }
        """.trimIndent()
        val (proto, serverName) = client.parseInitializeResponse(raw, expectedId = 1)
        assertEquals("2024-11-05", proto)
        assertEquals("Demo MCP Server", serverName)
    }

    @Test(expected = AppError.Network::class)
    fun parseInitializeResponse_throwsOnMalformedJson() {
        client.parseInitializeResponse("not valid json")
    }

    @Test(expected = AppError.Network::class)
    fun parseInitializeResponse_throwsOnInvalidJsonRpcVersion() {
        val raw = """{"jsonrpc":"1.0","id":1,"result":{"protocolVersion":"2024-11-05"}}"""
        client.parseInitializeResponse(raw, expectedId = 1)
    }

    @Test(expected = AppError.Network::class)
    fun parseInitializeResponse_throwsOnMismatchedId() {
        val raw = """{"jsonrpc":"2.0","id":99,"result":{"protocolVersion":"2024-11-05"}}"""
        client.parseInitializeResponse(raw, expectedId = 1)
    }

    @Test(expected = AppError.Network::class)
    fun parseInitializeResponse_throwsOnJsonRpcError() {
        val raw = """{"jsonrpc":"2.0","id":1,"error":{"code":-32600,"message":"Invalid Request"}}"""
        client.parseInitializeResponse(raw, expectedId = 1)
    }

    @Test
    fun parseToolsList_extractsToolsCorrectly() {
        val raw = """
            {
              "jsonrpc": "2.0",
              "id": 2,
              "result": {
                "tools": [
                  {"name": "read_file", "description": "Read a file"},
                  {"name": "search_docs", "description": "Search docs"}
                ]
              }
            }
        """.trimIndent()
        val tools = client.parseToolsList(raw, expectedId = 2)
        assertEquals(2, tools.size)
        assertEquals("read_file", tools[0].name)
        assertEquals("search_docs", tools[1].name)
    }

    @Test(expected = AppError.Network::class)
    fun parseToolsList_throwsOnMalformedResponseInsteadOfEmptyList() {
        client.parseToolsList("<html>502 Bad Gateway</html>")
    }

    @Test(expected = AppError.Network::class)
    fun parseToolsList_throwsWhenToolsArrayMissing() {
        client.parseToolsList("""{"jsonrpc":"2.0","id":2,"result":{}}""", expectedId = 2)
    }

    @Test
    fun parseToolResult_extractsTextContent() {
        val raw = """
            {
              "jsonrpc": "2.0",
              "id": 3,
              "result": {
                "content": [{"type": "text", "text": "OK 200"}]
              }
            }
        """.trimIndent()
        assertEquals("OK 200", client.parseToolResult(raw, expectedId = 3))
    }

    @Test
    fun sessionCacheKey_isolatesDifferentCredentials() {
        val k1 = client.sessionCacheKey("https://mcp.example.com", "Bearer token-a")
        val k2 = client.sessionCacheKey("https://mcp.example.com", "Bearer token-b")
        assertNotEquals(k1, k2)
    }

    @Test
    fun extractLastSseData_returnsLastEventPayload() {
        val sse = "event: message\ndata: {\"a\":1}\n\nevent: message\ndata: {\"a\":2}\n"
        assertEquals("{\"a\":2}", client.extractLastSseData(sse))
    }

    @Test
    fun buildInitializePayload_containsProtocolVersionAndClientInfo() {
        val payload = client.buildInitializePayload(1)
        assertTrue(payload.contains("\"method\":\"initialize\""))
        assertTrue(payload.contains("\"protocolVersion\":\"2024-11-05\""))
        assertTrue(payload.contains("\"Pouchly Android\""))
    }
}
