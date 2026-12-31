package com.tdvorak.nothingmodes.capabilities.controllers

import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.shizuku.PrivilegedShell
import com.tdvorak.nothingmodes.shizuku.ShellResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ActionShellRetryTest {
    @Test
    fun `transient job cancellation is retried once and succeeds`() =
        runTest {
            var calls = 0
            var transportFailures = 0
            val shell =
                object : PrivilegedShell {
                    override suspend fun run(
                        command: List<String>,
                        priority: Int,
                        timeoutMillis: Long,
                        maxOutputBytes: Int,
                        executionId: String?,
                    ): ShellResult {
                        calls++
                        if (calls == 1) throw CancellationException("Job was cancelled")
                        return ShellResult(0)
                    }

                    override suspend fun runToFile(
                        command: List<String>,
                        destination: File,
                        priority: Int,
                        timeoutMillis: Long,
                        maxOutputBytes: Int,
                        executionId: String?,
                    ): ShellResult = ShellResult(0)
                }

            val result =
                executeShellWithRetry(shell, listOf("settings", "put")) {
                    transportFailures++
                }

            assertEquals(ActionResult.Success, result)
            assertEquals(2, calls)
            assertEquals(0, transportFailures)
        }

    @Test
    fun `persisted cancellation is reported as failure after one retry`() =
        runTest {
            var calls = 0
            var transportFailures = 0
            val shell =
                object : PrivilegedShell {
                    override suspend fun run(
                        command: List<String>,
                        priority: Int,
                        timeoutMillis: Long,
                        maxOutputBytes: Int,
                        executionId: String?,
                    ): ShellResult {
                        calls++
                        throw CancellationException("Job was cancelled")
                    }

                    override suspend fun runToFile(
                        command: List<String>,
                        destination: File,
                        priority: Int,
                        timeoutMillis: Long,
                        maxOutputBytes: Int,
                        executionId: String?,
                    ): ShellResult = ShellResult(0)
                }

            val result =
                executeShellWithRetry(shell, listOf("settings", "put")) {
                    transportFailures++
                }

            assertTrue(result is ActionResult.Failure)
            assertEquals("Job was cancelled", (result as ActionResult.Failure).reason)
            assertEquals(2, calls)
            assertEquals(1, transportFailures)
        }
}
