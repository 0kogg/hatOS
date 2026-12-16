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
 * Modified for hatOS: local preview persistence for Contacts state, following
 * the SystemPreferences pattern (atomic Properties writes under local-data/).
 * On device this data lives in ContactsProvider storage.
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists the contact list (name/number/favorite/type/email/address/notes). */
object ContactsPreferences {
    fun snapshot(apps: AppsState): Properties = Properties().apply {
        setProperty("contacts.count", apps.contacts.size.toString())
        apps.contacts.forEachIndexed { i, contact ->
            val p = "contact.$i."
            setProperty(p + "id", contact.id)
            setProperty(p + "name", contact.name)
            setProperty(p + "number", contact.number)
            setProperty(p + "favorite", contact.favorite.toString())
            setProperty(p + "phoneType", contact.phoneType)
            setProperty(p + "email", contact.email)
            setProperty(p + "address", contact.address)
            setProperty(p + "notes", contact.notes)
        }
    }

    fun restore(apps: AppsState, p: Properties) {
        val count = p.getProperty("contacts.count")?.toIntOrNull() ?: -1
        if (count < 0) return
        val restored = (0 until count).mapNotNull { i ->
            val prefix = "contact.$i."
            val name = p.getProperty(prefix + "name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val number = p.getProperty(prefix + "number") ?: return@mapNotNull null
            Contact(
                id = p.getProperty(prefix + "id")?.takeIf { it.isNotBlank() } ?: "restored-$i",
                name = name,
                number = number,
                favorite = p.getProperty(prefix + "favorite")?.toBooleanStrictOrNull() ?: false,
                phoneType = p.getProperty(prefix + "phoneType")?.takeIf { it.isNotBlank() } ?: "Mobile",
                email = p.getProperty(prefix + "email") ?: "",
                address = p.getProperty(prefix + "address") ?: "",
                notes = p.getProperty(prefix + "notes") ?: "",
            )
        }
        // Even an empty persisted list is authoritative (all contacts deleted).
        apps.contacts.clear()
        apps.contacts.addAll(restored)
        if (apps.selectedContact != null && apps.contactById(apps.selectedContact) == null) apps.selectedContact = null
    }

    fun load(file: File, apps: AppsState) {
        if (file.exists()) restore(apps, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora contacts preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
