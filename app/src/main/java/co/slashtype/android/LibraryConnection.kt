package co.slashtype.android

/** Used on the main thread. A response belongs to the connection and refresh that asked for it. */
internal class LibraryConnection(initial: String?) {
    class Read(val key: String)
    var key = initial
        private set
    private var latest: Read? = null

    fun change(value: String?) {
        key = value
        latest = null
    }

    fun startRead(): Read? = key?.let { Read(it).also { request -> latest = request } }
    fun current(request: Read) = request === latest
}
