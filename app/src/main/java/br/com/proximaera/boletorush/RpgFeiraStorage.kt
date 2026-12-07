package br.com.proximaera.boletorush

import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** Only used by the isolated preview; write whole state, never award salary on load. */
internal class RpgFeiraStorage(directory: File) {
    private val checkpoint = AtomicFile(File(directory, "rpg_feira_v1.save"))

    private companion object { val lock = Any() }

    @Throws(IOException::class)
    fun read(): RpgFeiraCheckpoint = synchronized(lock) { readLocked() }

    private fun readLocked(): RpgFeiraCheckpoint {
        val data = try {
            checkpoint.openRead().use { it.readNBytesCompat() }
        } catch (e: FileNotFoundException) {
            if (checkpoint.baseFile.exists()) throw e
            return RpgFeiraCheckpoint()
        }
        return RpgFeiraCheckpoint.restore(data)
            ?: throw IOException("Unsupported or damaged Feira checkpoint")
    }

    private fun java.io.InputStream.readNBytesCompat(): String {
        // The record is under 64 bytes. Reject malformed large data without
        // allocating memory proportional to a damaged file.
        val bytes = ByteArray(65)
        var length = 0
        while (length < bytes.size) {
            val count = read(bytes, length, bytes.size - length)
            if (count == -1) return String(bytes, 0, length, Charsets.UTF_8)
            length += count
        }
        throw IOException("Oversized Feira checkpoint")
    }

    @Throws(IOException::class)
    fun write(value: RpgFeiraCheckpoint) = synchronized(lock) {
        val stream = checkpoint.startWrite()
        try {
            stream.write(value.serialize().toByteArray(Charsets.UTF_8))
            stream.fd.sync()
            checkpoint.finishWrite(stream)
        } catch (e: IOException) {
            checkpoint.failWrite(stream)
            throw e
        }
        // AtomicFile logs failed rename rather than surfacing it to caller.
        if (readLocked() != value) throw IOException("Feira checkpoint could not be verified")
    }
}
