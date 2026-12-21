package com.sainath.mod

import android.content.Context
import java.io.File

object ModState {

    const val CONFIG_DIR = "/sdcard/SainathMod"
    const val CONFIG_FILE = "$CONFIG_DIR/config.txt"

    const val MIN_FLY_H = 0
    const val MAX_FLY_H = 500
    const val MIN_FLY_S = 1
    const val MAX_FLY_S = 10

    @Volatile var aimbot = false
    @Volatile var esp = false
    @Volatile var aimkill = false
    @Volatile var wallhack = false
    @Volatile var flyHeight = 100
    @Volatile var flySpeed = 3

    @Synchronized
    fun write(ctx: Context) {
        val body = buildString {
            appendLine("# Sainath Mod")
            appendLine("aimbot=${if (aimbot) 1 else 0}")
            appendLine("esp=${if (esp) 1 else 0}")
            appendLine("aimkill=${if (aimkill) 1 else 0}")
            appendLine("wallhack=${if (wallhack) 1 else 0}")
            appendLine("flyheight=$flyHeight")
            appendLine("flyspeed=$flySpeed")
        }
        runCatching {
            val dir = File(CONFIG_DIR)
            if (!dir.exists()) dir.mkdirs()
            File(CONFIG_FILE).writeText(body)
        }
    }
}
