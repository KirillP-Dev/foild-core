package dev.foilcards

/** A JSON object, as Android and browsers each read it in their own way. Missing and null values are empty. */
interface Json {
    fun has(name: String): Boolean
    fun text(name: String): String
    fun flag(name: String): Boolean
    fun child(name: String): Json?
    fun children(name: String): List<Json>
    fun words(name: String): List<String>
}
