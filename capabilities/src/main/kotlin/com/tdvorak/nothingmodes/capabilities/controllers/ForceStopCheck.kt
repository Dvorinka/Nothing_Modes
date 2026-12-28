package com.tdvorak.nothingmodes.capabilities.controllers

internal object ForceStopCheck {
    fun allowedUid(output: String, pkg: String, user: Int): Boolean {
        val prefix = "package:$pkg uid:"
        val uid = output.lineSequence().firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)?.trim()?.toIntOrNull() ?: return false
        return uid / 100_000 == user && uid % 100_000 in 10_000..19_999
    }

    fun stopped(output: String?, user: Int): Boolean =
        output?.lineSequence()?.any {
            it.trimStart().startsWith("User $user:") && "stopped=true" in it.split(' ')
        } == true
}
