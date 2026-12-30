package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.DeviceState
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalApiRouterTest {
    private val json = Json { ignoreUnknownKeys = true }

    private val mode =
        Automation(
            id = AutomationId("mode-1"),
            name = "Test mode",
            type = AutomationType.ROUTINE,
            createdBy = CreatedBy.USER,
            status = AutomationStatus.ARMED,
            trigger = Trigger.Manual,
            actions = listOf(Action.ShowToast("hi")),
        )

    @Test
    fun `state endpoint returns live device state`() =
        runTest {
            val store = InMemoryAutomationStore().apply { save(mode) }
            val stateProvider =
                StateProvider {
                    DeviceState(
                        batteryLevel = 77,
                        isCharging = true,
                        wifiConnected = true,
                        wifiSsid = "TDvorak",
                        bluetoothConnected = false,
                        screenState = ScreenState.ON,
                        activeModeIds = setOf("a"),
                        values = mapOf("dark_mode" to "true"),
                    )
                }
            val response =
                routeLocalApiRequest(
                    LocalApiRequest("api/state", "GET", ""),
                    store,
                    stateProvider,
                    dispatchWebhook = { error("no webhook") },
                    dispatchManualRun = { error("no run") },
                )
            assertEquals(200, response.status)
            val obj = json.parseToJsonElement(response.body).jsonObject
            assertEquals("77", obj["batteryLevel"]?.jsonPrimitive?.content)
            assertEquals("TDvorak", obj["wifiSsid"]?.jsonPrimitive?.content)
            assertEquals("true", obj["isCharging"]?.jsonPrimitive?.content)
            assertEquals("a", obj["activeModeIds"]?.jsonArray?.single()?.jsonPrimitive?.content)
        }

    @Test
    fun `modes endpoint lists configured automations`() =
        runTest {
            val store = InMemoryAutomationStore().apply { save(mode) }
            val response =
                routeLocalApiRequest(
                    LocalApiRequest("api/modes", "GET", ""),
                    store,
                    StateProvider { DeviceState() },
                    dispatchWebhook = { error("no webhook") },
                    dispatchManualRun = { error("no run") },
                )
            assertEquals(200, response.status)
            val modes = json.parseToJsonElement(response.body).jsonObject["modes"]!!.jsonArray
            assertEquals("mode-1", modes.single().jsonObject["id"]?.jsonPrimitive?.content)
            assertEquals("Test mode", modes.single().jsonObject["name"]?.jsonPrimitive?.content)
        }

    @Test
    fun `run endpoint validates method state and dispatches valid id`() =
        runTest {
            val store = InMemoryAutomationStore().apply { save(mode) }
            val ran = mutableListOf<String>()
            val stateProvider = StateProvider { DeviceState() }
            suspend fun call(request: LocalApiRequest) =
                routeLocalApiRequest(request, store, stateProvider, dispatchWebhook = { error("no webhook") }, dispatchManualRun = { ran += it.value })

            assertEquals(405, call(LocalApiRequest("api/run", "GET", "")).status)
            assertEquals(400, call(LocalApiRequest("api/run", "POST", "{}")).status)
            assertEquals(404, call(LocalApiRequest("api/run", "POST", """{"id":"missing"}""")).status)
            assertEquals(200, call(LocalApiRequest("api/run", "POST", """{"id":"mode-1"}""")).status)
            assertEquals(listOf("mode-1"), ran)
            store.save(mode.copy(enabled = false))
            assertEquals(409, call(LocalApiRequest("api/run", "POST", "", query = mapOf("id" to "mode-1"))).status)
        }

    @Test
    fun `non api path dispatches webhook and unknown api path returns 404`() =
        runTest {
            val store = InMemoryAutomationStore()
            val stateProvider = StateProvider { DeviceState() }
            val webhooks = mutableListOf<LocalApiRequest>()
            val response =
                routeLocalApiRequest(
                    LocalApiRequest("hook", "POST", "{}"),
                    store,
                    stateProvider,
                    dispatchWebhook = { webhooks += it },
                    dispatchManualRun = { error("no run") },
                )
            assertEquals(200, response.status)
            assertEquals(1, webhooks.size)
            val unknown =
                routeLocalApiRequest(
                    LocalApiRequest("api/nope", "GET", ""),
                    store,
                    stateProvider,
                    dispatchWebhook = { error("no webhook") },
                    dispatchManualRun = { error("no run") },
                )
            assertEquals(404, unknown.status)
            assertTrue(unknown.body.contains("not_found"))
        }
}
