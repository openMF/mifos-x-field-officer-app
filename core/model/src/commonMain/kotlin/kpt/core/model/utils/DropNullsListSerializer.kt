/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.utils

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** A list serializer that skips `null` elements when reading and writes the list unchanged. */
class DropNullsListSerializer<T : Any>(element: KSerializer<T>) : KSerializer<List<T>> {

    private val reader = ListSerializer(element.nullable)

    private val writer = ListSerializer(element)

    override val descriptor: SerialDescriptor = writer.descriptor

    override fun deserialize(decoder: Decoder): List<T> = reader.deserialize(decoder).filterNotNull()

    override fun serialize(encoder: Encoder, value: List<T>) = writer.serialize(encoder, value)
}
