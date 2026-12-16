/*
 * Copyright (C) 2026 hatOS contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Modified for hatOS: local preview persistence for Calculator history,
 * following the SystemPreferences pattern (atomic Properties writes).
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists Calculator history (expressions + results) across preview restarts. */
object CalculatorPreferences {
    fun snapshot(calculator: CalculatorState): Properties = Properties().apply {
        setProperty("history.count", calculator.history.size.toString())
        calculator.history.forEachIndexed { i, (expression, result) ->
            setProperty("history.$i.expression", expression)
            setProperty("history.$i.result", result)
        }
        setProperty("degrees", calculator.degrees.toString())
    }

    fun restore(calculator: CalculatorState, p: Properties) {
        val count = p.getProperty("history.count")?.toIntOrNull() ?: 0
        val entries = (0 until count).mapNotNull { i ->
            val expression = p.getProperty("history.$i.expression") ?: return@mapNotNull null
            val result = p.getProperty("history.$i.result") ?: return@mapNotNull null
            expression to result
        }
        if (entries.isNotEmpty()) calculator.restoreHistory(entries)
        p.getProperty("degrees")?.toBooleanStrictOrNull()?.let { calculator.degrees = it }
    }

    fun load(file: File, calculator: CalculatorState) {
        if (file.exists()) restore(calculator, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora calculator preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
