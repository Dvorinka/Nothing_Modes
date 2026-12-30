package com.tdvorak.nothingmodes.capabilities.controllers

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.HttpMethod
import com.tdvorak.nothingmodes.engine.model.IntentExtra
import com.tdvorak.nothingmodes.engine.model.IntentExtraType
import com.tdvorak.nothingmodes.engine.model.IntentTarget
import com.tdvorak.nothingmodes.engine.model.SpeechStream
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.FireContext
import com.tdvorak.nothingmodes.engine.runtime.InMemoryVariableStore
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowTextToSpeech
import java.net.ServerSocket
import java.util.Locale
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Issue122ActionTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val fire = FireContext("test", "execution", AutomationId("test"), 0, 0)

    private fun executor(): RealActionExecutor = RealActionExecutor.create(app)

    @Test
    fun `SpeakText reuses one engine across rapid calls and applies language and stream`() =
        runTest {
            val exec = executor()
            val first =
                async(start = CoroutineStart.UNDISPATCHED) {
                    exec.execute(Action.SpeakText("first"), fire)
                }
            val instance = ShadowTextToSpeech.getLastTextToSpeechInstance()
            val speech = shadowOf(instance)
            speech.onInitListener.onInit(TextToSpeech.SUCCESS)
            testScheduler.runCurrent()
            assertEquals("first", speech.lastSpokenText)
            speech.utteranceProgressListener.onDone("first")
            assertEquals(ActionResult.Success, first.await())
            assertFalse("healthy engine stays bound for the next fire", speech.isShutdown)

            ShadowTextToSpeech.addLanguageAvailability(Locale.US)
            val second =
                async(start = CoroutineStart.UNDISPATCHED) {
                    exec.execute(
                        Action.SpeakText(
                            text = "second",
                            language = "en-US",
                            stream = SpeechStream.ALARM,
                        ),
                        fire,
                    )
                }
            testScheduler.runCurrent()
            assertEquals("second", speech.lastSpokenText)
            assertEquals(Locale.US, speech.currentLanguage)
            speech.utteranceProgressListener.onDone("second")
            assertEquals(ActionResult.Success, second.await())
            assertTrue(ShadowTextToSpeech.getLastTextToSpeechInstance() === instance)
        }

    @Test
    fun `SpeakText rejects unavailable language and releases the engine`() =
        runTest {
            val exec = executor()
            val result =
                async(start = CoroutineStart.UNDISPATCHED) {
                    exec.execute(Action.SpeakText("bonjour", language = "zz-ZZ"), fire)
                }
            val speech = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
            speech.onInitListener.onInit(TextToSpeech.SUCCESS)
            testScheduler.runCurrent()
            val outcome = result.await()
            assertTrue(outcome is ActionResult.Failure)
            assertTrue(speech.isShutdown)
        }

    @Test
    fun `SendBroadcast sends complete intent with component data extras and flags`() =
        runTest {
            val action =
                Action.SendBroadcast(
                    action = "com.example.TEST",
                    target = IntentTarget.BROADCAST,
                    packageName = "com.example.target",
                    className = "com.example.target.Receiver",
                    data = "https://example.com/item/1?x=2",
                    mimeType = "text/plain",
                    categories = listOf("android.intent.category.DEFAULT", "com.example.CATEGORY"),
                    extras =
                        listOf(
                            IntentExtra("text", "hello", IntentExtraType.STRING),
                            IntentExtra("count", "3", IntentExtraType.INT),
                            IntentExtra("big", "9000000000", IntentExtraType.LONG),
                            IntentExtra("ratio", "1.5", IntentExtraType.DOUBLE),
                            IntentExtra("ok", "true", IntentExtraType.BOOLEAN),
                        ),
                    flags = 0x10000000,
                )
            assertEquals(ActionResult.Success, executor().execute(action, fire))
            val intent = shadowOf(app).broadcastIntents.last()
            assertEquals("com.example.TEST", intent.action)
            assertEquals("com.example.target", intent.component?.packageName)
            assertEquals("com.example.target.Receiver", intent.component?.className)
            assertEquals("https://example.com/item/1?x=2", intent.dataString)
            assertEquals("text/plain", intent.type)
            assertTrue(intent.categories.orEmpty().containsAll(action.categories))
            assertEquals("hello", intent.getStringExtra("text"))
            assertEquals(3, intent.getIntExtra("count", -1))
            assertEquals(9_000_000_000L, intent.getLongExtra("big", -1))
            assertEquals(1.5, intent.getDoubleExtra("ratio", 0.0), 0.0001)
            assertTrue(intent.getBooleanExtra("ok", false))
            assertTrue(intent.flags and 0x10000000 != 0)
        }

    @Test
    fun `SendBroadcast can target an explicit activity`() =
        runTest {
            val action =
                Action.SendBroadcast(
                    action = "com.example.OPEN",
                    target = IntentTarget.ACTIVITY,
                    packageName = "com.example",
                    className = "com.example.MainActivity",
                )
            assertEquals(ActionResult.Success, executor().execute(action, fire))
            val started = shadowOf(app).nextStartedActivity
            assertEquals("com.example.OPEN", started.action)
            assertEquals("com.example", started.component?.packageName)
            assertEquals("com.example.MainActivity", started.component?.className)
            assertTrue(started.flags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        }

    @Test
    fun `HttpRequest captures response body and status into variables`() =
        runTest {
            val server = ServerSocket(0)
            val body = """{"ok":true}"""
            val bytes = body.toByteArray()
            val worker =
                thread(start = true) {
                    server.accept().use { client ->
                        val reader = client.getInputStream().bufferedReader()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val response =
                            "HTTP/1.1 201 Created\r\n" +
                                "Content-Type: application/json\r\n" +
                                "Content-Length: ${bytes.size}\r\n" +
                                "Connection: close\r\n\r\n"
                        client.getOutputStream().apply {
                            write(response.toByteArray())
                            write(bytes)
                            flush()
                        }
                    }
                }
            val store = InMemoryVariableStore()
            val exec = RealActionExecutor.create(app, variableStore = store)
            val result =
                exec.execute(
                    Action.HttpRequest(
                        method = HttpMethod.GET,
                        url = "http://127.0.0.1:${server.localPort}/test",
                        responseVariable = "resp",
                        statusVariable = "status",
                    ),
                    fire,
                )
            worker.join(5_000)
            server.close()
            assertEquals(ActionResult.Success, result)
            assertEquals(body, store.get("resp"))
            assertEquals("201", store.get("status"))
        }

    @Test
    fun `JsonExtract copies a nested field between variables`() =
        runTest {
            val store = InMemoryVariableStore()
            val exec = RealActionExecutor.create(app, variableStore = store)
            store.set("response", """{"choices":[{"message":{"content":"Hello"}}]}""")
            val result =
                exec.execute(
                    Action.JsonExtract(
                        sourceVariable = "response",
                        path = "choices[0].message.content",
                        targetVariable = "reply",
                    ),
                    fire,
                )
            assertEquals(ActionResult.Success, result)
            assertEquals("Hello", store.get("reply"))
            assertTrue(
                exec.execute(Action.JsonExtract("response", "missing.path", "nope"), fire) is ActionResult.Failure,
            )
        }

    @Test
    fun `SendBroadcast rejects invalid typed extras before sending`() =
        runTest {
            val before = shadowOf(app).broadcastIntents.size
            val action =
                Action.SendBroadcast(
                    action = "com.example.BAD",
                    extras = listOf(IntentExtra("count", "not-a-number", IntentExtraType.INT)),
                )
            val result = executor().execute(action, fire)
            assertTrue(result is ActionResult.Failure)
            assertEquals(before, shadowOf(app).broadcastIntents.size)
        }
}
