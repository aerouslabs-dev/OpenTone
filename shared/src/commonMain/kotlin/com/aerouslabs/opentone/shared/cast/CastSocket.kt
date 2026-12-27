package com.aerouslabs.opentone.shared.cast

interface CastSocket {
    fun read(count: Int): ByteArray
    fun write(bytes: ByteArray)
    fun close()
}

interface CastSocketOpener {
    fun open(
        host: String,
        port: Int,
        tls: Boolean,
        connectTimeoutMs: Int = 5_000,
        readTimeoutMs: Int = 35_000,
    ): CastSocket
}

internal fun CastSocket.readUpTo(count: Int): ByteArray {
    require(count >= 0)
    val bytes = ByteArray(count)
    var offset = 0
    while (offset < count) {
        val chunk = read(count - offset)
        if (chunk.isEmpty()) break
        val n = minOf(chunk.size, count - offset)
        chunk.copyInto(bytes, offset, 0, n)
        offset += n
    }
    return if (offset == count) bytes else bytes.copyOf(offset)
}

internal fun readCastFrameSize(socket: CastSocket, littleEndian: Boolean): Int? {
    val header = socket.readUpTo(4)
    if (header.isEmpty()) return null
    check(header.size == 4) { "Receiver closed during frame header" }
    return (0..3).fold(0) { acc, i ->
        acc or ((header[i].toInt() and 0xFF) shl ((if (littleEndian) i else 3 - i) * 8))
    }
}

internal fun castFrameHeader(size: Int, littleEndian: Boolean): ByteArray =
    ByteArray(4) { i -> (size ushr ((if (littleEndian) i else 3 - i) * 8)).toByte() }

internal class CastByteWriter {
    private val bytes = mutableListOf<Byte>()
    fun write(value: Int) { bytes.add(value.toByte()) }
    fun write(value: ByteArray) { value.forEach(bytes::add) }
    fun toByteArray(): ByteArray = bytes.toByteArray()
}

internal class CastByteReader(private val bytes: ByteArray) {
    private var offset = 0
    fun available(): Int = bytes.size - offset
    fun read(): Int = if (offset < bytes.size) bytes[offset++].toInt() and 0xFF else -1
    fun readUpTo(count: Int): ByteArray {
        require(count in 0..available())
        return bytes.copyOfRange(offset, offset + count).also { offset += count }
    }
}

internal const val MAX_CAST_MESSAGE_SIZE = 512 * 1024

internal data class CastWireMessage(
    val sourceId: String,
    val destinationId: String,
    val namespace: String,
    val payload: String,
    val binaryPayload: ByteArray? = null,
)

internal fun encodeCastWireMessage(message: CastWireMessage): ByteArray {
    val output = CastByteWriter()
    writeVarintField(output, 1, 0)
    writeStringField(output, 2, message.sourceId)
    writeStringField(output, 3, message.destinationId)
    writeStringField(output, 4, message.namespace)
    writeVarintField(output, 5, if (message.binaryPayload == null) 0 else 1)
    if (message.binaryPayload == null) {
        writeStringField(output, 6, message.payload)
    } else {
        writeBytesField(output, 7, message.binaryPayload)
    }
    return output.toByteArray()
}

internal fun decodeCastWireMessage(bytes: ByteArray): CastWireMessage {
    val input = CastByteReader(bytes)
    var sourceId = ""
    var destinationId = ""
    var namespace = ""
    var payloadType: ULong? = null
    var payload: String? = null
    var binaryPayload: ByteArray? = null
    while (input.available() > 0) {
        val tag = readVarint(input).toInt()
        val field = tag ushr 3
        val wireType = tag and 7
        when (wireType) {
            0 -> {
                val value = readVarint(input)
                if (field == 5) payloadType = value
            }
            2 -> {
                val length = readVarint(input).toInt().coerceIn(0, input.available())
                val chunk = input.readUpTo(length)
                when (field) {
                    2 -> sourceId = chunk.decodeToString()
                    3 -> destinationId = chunk.decodeToString()
                    4 -> namespace = chunk.decodeToString()
                    6 -> payload = chunk.decodeToString()
                    7 -> binaryPayload = chunk
                }
            }
            else -> error("Unsupported Cast wire type $wireType")
        }
    }
    return CastWireMessage(sourceId, destinationId, namespace, payload.orEmpty(), binaryPayload)
}

private fun writeVarintField(output: CastByteWriter, field: Int, value: Long) {
    writeVarint(output, (field shl 3).toLong())
    writeVarint(output, value)
}

private fun writeStringField(output: CastByteWriter, field: Int, value: String) {
    val bytes = value.encodeToByteArray()
    writeBytesField(output, field, bytes)
}

private fun writeBytesField(output: CastByteWriter, field: Int, bytes: ByteArray) {
    writeVarint(output, ((field shl 3) or 2).toLong())
    writeVarint(output, bytes.size.toLong())
    output.write(bytes)
}

private fun writeVarint(output: CastByteWriter, value: Long) {
    var current = value.toULong()
    while (current >= 0x80uL) {
        output.write(((current and 0x7FuL) or 0x80uL).toInt())
        current = current shr 7
    }
    output.write(current.toInt())
}

private fun readVarint(input: CastByteReader): ULong {
    var shift = 0
    var result = 0uL
    while (shift < 64) {
        val next = input.read()
        check(next >= 0) { "Truncated Cast varint" }
        result = result or ((next and 0x7F).toULong() shl shift)
        if ((next and 0x80) == 0) return result
        shift += 7
    }
    error("Overflow in Cast varint")
}
