package org.quanta.messages.nearby.plugins

import java.util.UUID

object CompanionAuth {
  @Volatile
  private var token: String? = null

  fun token(): String {
    return token ?: synchronized(this) {
      token ?: UUID.randomUUID().toString().also { token = it }
    }
  }

  fun reset() {
    synchronized(this) { token = null }
  }

  fun isValid(provided: String?): Boolean =
    !provided.isNullOrBlank() && provided == token()
}
