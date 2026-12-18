package com.quickgit.shared.log

/** Platform-agnostic logging used by shared-data (APIs, etc.). */
interface SharedLog {
    fun d(tag: String, message: String) {}
    fun i(tag: String, message: String)
    fun w(tag: String, message: String)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

object SharedLogHub {
    @Volatile
    var impl: SharedLog = object : SharedLog {
        override fun d(tag: String, message: String) = println("D/$tag: $message")
        override fun i(tag: String, message: String) = println("I/$tag: $message")
        override fun w(tag: String, message: String) = println("W/$tag: $message")
        override fun e(tag: String, message: String, throwable: Throwable?) {
            println("E/$tag: $message")
            throwable?.printStackTrace()
        }
    }

    fun d(tag: String, message: String) = impl.d(tag, message)
    fun i(tag: String, message: String) = impl.i(tag, message)
    fun w(tag: String, message: String) = impl.w(tag, message)
    fun e(tag: String, message: String, throwable: Throwable? = null) = impl.e(tag, message, throwable)
}
