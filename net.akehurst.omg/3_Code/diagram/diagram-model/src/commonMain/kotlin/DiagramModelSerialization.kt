/**
 * Copyright (C) 2026 Dr. David H. Akehurst (http://dr.david.h.akehurst.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */


package net.akehurst.omg.diagram

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonBuilder
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.plus
import kotlinx.serialization.modules.subclass

/**
 * The kotlinx-serialization set up of the diagram-model: the [Document], [Diagram], [Ladder], [Tree] and [Table]
 * classes are `@Serializable`, so a model made on one machine (e.g. by an agl-m2m transform on a server) can be sent
 * to another (e.g. a browser client) and used there as it is.
 *
 * Polymorphic values need a [SerializersModule]: [serializersModule] registers every [Block] kind, and the
 * diagram-model kinds that a [DiagramBlock.diagram] can hold ([Diagram], [Ladder], [Tree], [Table]).
 * Use [json] (or [default]) to get a [Json] that is set up with it. A caller with its own [Block] kinds or its own
 * diagram objects registers them in a module of its own and passes it to [json], e.g.
 * ```
 * val json = DiagramModelJson.json(SerializersModule {
 *     polymorphic(Any::class) { subclass(MyDiagram.serializer()) }
 * })
 * ```
 * Nothing in the model points to an object of the transform's source model: an element's [DiagramElement.id]
 * (and a [TextRun.ref]) is what links back to it, on either side.
 */
object DiagramModelJson {

    /** Registers the [Block] kinds and the diagram-model kinds a [DiagramBlock.diagram] can hold. */
    val serializersModule: SerializersModule = SerializersModule {
        polymorphic(Block::class) {
            subclass(Section.serializer())
            subclass(Paragraph.serializer())
            subclass(ListBlock.serializer())
            subclass(TableBlock.serializer())
            subclass(ChartBlock.serializer())
            subclass(DiagramBlock.serializer())
            subclass(TableOfContents.serializer())
            subclass(PageBreak.serializer())
        }
        polymorphic(Any::class) {
            subclass(Diagram.serializer())
            subclass(Ladder.serializer())
            subclass(Tree.serializer())
            subclass(Table.serializer())
        }
    }

    /**
     * A [Json] for the diagram-model: [serializersModule] plus [module] (the caller's own registrations), with
     * unknown keys ignored (so a client can read the output of a newer server) and default values left out.
     * [configure] may change further settings.
     */
    fun json(module: SerializersModule = EmptySerializersModule(), configure: JsonBuilder.() -> Unit = {}): Json = Json {
        serializersModule = this@DiagramModelJson.serializersModule + module
        ignoreUnknownKeys = true
        configure()
    }

    /** [json] with no extra registrations. */
    val default: Json by lazy { json() }
}

/**
 * Serialises a [DiagramBlock.diagram] polymorphically, over the subclasses of [Any] registered in the serializers
 * module (see [DiagramModelJson.serializersModule]). An object of a class that is not registered fails with an
 * error that names the class.
 */
object DiagramContentSerializer : KSerializer<Any> {
    private val delegate = PolymorphicSerializer(Any::class)
    override val descriptor: SerialDescriptor get() = delegate.descriptor

    override fun serialize(encoder: Encoder, value: Any) {
        if (null == encoder.serializersModule.getPolymorphic(Any::class, value)) {
            throw SerializationException(
                "Cannot serialise DiagramBlock.diagram: class '${value::class.simpleName}' ($value) is not registered. " +
                        "Register it with polymorphic(Any::class) { subclass(...) } in a SerializersModule passed to DiagramModelJson.json(...)."
            )
        }
        encoder.encodeSerializableValue(delegate, value)
    }

    override fun deserialize(decoder: Decoder): Any = decoder.decodeSerializableValue(delegate)
}

/**
 * Serialises a [TableRow.cell] value keeping its type, so that [Table.check], [Table.rowsSortedBy] and charts work the
 * same after a round trip. A value is written as its type name (`t`) and its text (`v`), e.g. `{"t":"Long","v":"42"}`.
 * The types are those [ColumnKind]s accept: String, Long, Int, Short, Byte, Double, Float, Boolean,
 * kotlinx.datetime.LocalDate and LocalDateTime, and kotlin.time.Instant; also Unit (no value, as an m2m expression
 * that finds nothing gives). null is written as null. Any other value fails with an error that names its class.
 * On Kotlin/JS, where Int, Short, Byte, Float and Double are all one JS number, every number other than a Long is
 * written as a Double (its value is kept).
 */
object TableCellSerializer : KSerializer<Any> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("net.akehurst.omg.diagram.TableCell") {
        element<String>("t")
        element<String>("v")
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    private fun typeAndText(value: Any): Pair<String, String> = when (value) {
        is String -> "String" to value
        is Long -> "Long" to value.toString()
        // Double before Int, Short and Byte: on Kotlin/JS all numbers but Long are one JS number, for which every
        // number type test is true, so there a number is always sent as a Double (with the same value)
        is Double -> "Double" to value.toString()
        is Float -> "Float" to value.toString()
        is Int -> "Int" to value.toString()
        is Short -> "Short" to value.toString()
        is Byte -> "Byte" to value.toString()
        is Boolean -> "Boolean" to value.toString()
        is LocalDate -> "LocalDate" to value.toString()
        is LocalDateTime -> "LocalDateTime" to value.toString()
        is kotlin.time.Instant -> "Instant" to value.toString()
        Unit -> "Unit" to ""
        else -> throw SerializationException(
            "Cannot serialise table cell value '$value': class '${value::class.simpleName}' is not a cell type " +
                    "(String, Long, Int, Short, Byte, Double, Float, Boolean, LocalDate, LocalDateTime, Instant)"
        )
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    private fun valueOf(type: String, text: String): Any = when (type) {
        "String" -> text
        "Long" -> text.toLong()
        "Int" -> text.toInt()
        "Short" -> text.toShort()
        "Byte" -> text.toByte()
        "Double" -> text.toDouble()
        "Float" -> text.toFloat()
        "Boolean" -> text.toBooleanStrict()
        "LocalDate" -> LocalDate.parse(text)
        "LocalDateTime" -> LocalDateTime.parse(text)
        "Instant" -> kotlin.time.Instant.parse(text)
        "Unit" -> Unit
        else -> throw SerializationException("Unknown table cell type '$type' (value '$text')")
    }

    override fun serialize(encoder: Encoder, value: Any) {
        val (t, v) = typeAndText(value)
        encoder.encodeStructure(descriptor) {
            encodeStringElement(descriptor, 0, t)
            encodeStringElement(descriptor, 1, v)
        }
    }

    override fun deserialize(decoder: Decoder): Any = decoder.decodeStructure(descriptor) {
        var t: String? = null
        var v: String? = null
        while (true) {
            when (val i = decodeElementIndex(descriptor)) {
                0 -> t = decodeStringElement(descriptor, 0)
                1 -> v = decodeStringElement(descriptor, 1)
                CompositeDecoder.DECODE_DONE -> break
                else -> throw SerializationException("Unexpected index $i in a table cell")
            }
        }
        valueOf(t ?: throw SerializationException("Table cell without a type ('t')"), v ?: "")
    }
}
