package com.example.data.model

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

class GeminiRequestJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiRequest>() {

    private val options = JsonReader.Options.of(
        "contents",
        "systemInstruction",
        "generationConfig"
    )

    private val listOfGeminiContentAdapter: JsonAdapter<List<GeminiContent>> =
        moshi.adapter(Types.newParameterizedType(List::class.java, GeminiContent::class.java))

    private val nullableGeminiContentAdapter: JsonAdapter<GeminiContent?> =
        moshi.adapter(GeminiContent::class.java)

    private val nullableGeminiGenerationConfigAdapter: JsonAdapter<GeminiGenerationConfig?> =
        moshi.adapter(GeminiGenerationConfig::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(GeminiRequest)"

    override fun fromJson(reader: JsonReader): GeminiRequest {
        var contents: List<GeminiContent>? = null
        var systemInstruction: GeminiContent? = null
        var generationConfig: GeminiGenerationConfig? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> contents = listOfGeminiContentAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'contents' was null at ${reader.path}")
                1 -> systemInstruction = nullableGeminiContentAdapter.fromJson(reader)
                2 -> generationConfig = nullableGeminiGenerationConfigAdapter.fromJson(reader)
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiRequest(
            contents = contents
                ?: throw JsonDataException("Required property 'contents' missing at ${reader.path}"),
            systemInstruction = systemInstruction,
            generationConfig = generationConfig
        )
    }

    override fun toJson(writer: JsonWriter, value_: GeminiRequest?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("contents")
        listOfGeminiContentAdapter.toJson(writer, value_.contents)
        writer.name("systemInstruction")
        nullableGeminiContentAdapter.toJson(writer, value_.systemInstruction)
        writer.name("generationConfig")
        nullableGeminiGenerationConfigAdapter.toJson(writer, value_.generationConfig)
        writer.endObject()
    }
}

class GeminiContentJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiContent>() {

    private val options = JsonReader.Options.of("role", "parts")

    private val nullableStringAdapter: JsonAdapter<String?> =
        moshi.adapter(String::class.java)

    private val listOfGeminiPartAdapter: JsonAdapter<List<GeminiPart>> =
        moshi.adapter(Types.newParameterizedType(List::class.java, GeminiPart::class.java))

    override fun toString(): String = "GeneratedJsonAdapter(GeminiContent)"

    override fun fromJson(reader: JsonReader): GeminiContent {
        var role: String? = null
        var parts: List<GeminiPart>? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> role = nullableStringAdapter.fromJson(reader)
                1 -> parts = listOfGeminiPartAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'parts' was null at ${reader.path}")
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiContent(
            role = role,
            parts = parts
                ?: throw JsonDataException("Required property 'parts' missing at ${reader.path}")
        )
    }

    override fun toJson(writer: JsonWriter, value_: GeminiContent?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("role")
        nullableStringAdapter.toJson(writer, value_.role)
        writer.name("parts")
        listOfGeminiPartAdapter.toJson(writer, value_.parts)
        writer.endObject()
    }
}

class GeminiPartJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiPart>() {

    private val options = JsonReader.Options.of("text", "thought")

    private val nullableStringAdapter: JsonAdapter<String?> =
        moshi.adapter(String::class.java)

    private val nullableBooleanAdapter: JsonAdapter<Boolean?> =
        moshi.adapter(Boolean::class.javaObjectType)

    override fun toString(): String = "GeneratedJsonAdapter(GeminiPart)"

    override fun fromJson(reader: JsonReader): GeminiPart {
        var text: String? = null
        var thought: Boolean? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> text = nullableStringAdapter.fromJson(reader)
                1 -> thought = nullableBooleanAdapter.fromJson(reader)
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiPart(text = text, thought = thought)
    }

    override fun toJson(writer: JsonWriter, value_: GeminiPart?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("text")
        nullableStringAdapter.toJson(writer, value_.text)
        writer.name("thought")
        nullableBooleanAdapter.toJson(writer, value_.thought)
        writer.endObject()
    }
}

class GeminiThinkingConfigJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiThinkingConfig>() {

    private val options = JsonReader.Options.of("thinkingLevel")

    private val stringAdapter: JsonAdapter<String> =
        moshi.adapter(String::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(GeminiThinkingConfig)"

    override fun fromJson(reader: JsonReader): GeminiThinkingConfig {
        var thinkingLevel = "low"

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> thinkingLevel = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'thinkingLevel' was null at ${reader.path}")
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiThinkingConfig(thinkingLevel = thinkingLevel)
    }

    override fun toJson(writer: JsonWriter, value_: GeminiThinkingConfig?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("thinkingLevel")
        stringAdapter.toJson(writer, value_.thinkingLevel)
        writer.endObject()
    }
}

class GeminiGenerationConfigJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiGenerationConfig>() {

    private val options = JsonReader.Options.of(
        "temperature",
        "topP",
        "topK",
        "maxOutputTokens",
        "thinkingConfig"
    )

    private val nullableFloatAdapter: JsonAdapter<Float?> =
        moshi.adapter(Float::class.javaObjectType)

    private val nullableIntAdapter: JsonAdapter<Int?> =
        moshi.adapter(Int::class.javaObjectType)

    private val nullableGeminiThinkingConfigAdapter: JsonAdapter<GeminiThinkingConfig?> =
        moshi.adapter(GeminiThinkingConfig::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(GeminiGenerationConfig)"

    override fun fromJson(reader: JsonReader): GeminiGenerationConfig {
        var temperature: Float? = 0.7f
        var topP: Float? = 0.95f
        var topK: Int? = 40
        var maxOutputTokens: Int? = 1000
        var thinkingConfig: GeminiThinkingConfig? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> temperature = nullableFloatAdapter.fromJson(reader)
                1 -> topP = nullableFloatAdapter.fromJson(reader)
                2 -> topK = nullableIntAdapter.fromJson(reader)
                3 -> maxOutputTokens = nullableIntAdapter.fromJson(reader)
                4 -> thinkingConfig = nullableGeminiThinkingConfigAdapter.fromJson(reader)
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiGenerationConfig(
            temperature = temperature,
            topP = topP,
            topK = topK,
            maxOutputTokens = maxOutputTokens,
            thinkingConfig = thinkingConfig
        )
    }

    override fun toJson(writer: JsonWriter, value_: GeminiGenerationConfig?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("temperature")
        nullableFloatAdapter.toJson(writer, value_.temperature)
        writer.name("topP")
        nullableFloatAdapter.toJson(writer, value_.topP)
        writer.name("topK")
        nullableIntAdapter.toJson(writer, value_.topK)
        writer.name("maxOutputTokens")
        nullableIntAdapter.toJson(writer, value_.maxOutputTokens)
        writer.name("thinkingConfig")
        nullableGeminiThinkingConfigAdapter.toJson(writer, value_.thinkingConfig)
        writer.endObject()
    }
}

class GeminiResponseJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiResponse>() {

    private val options = JsonReader.Options.of("candidates", "error")

    private val nullableListOfGeminiCandidateAdapter: JsonAdapter<List<GeminiCandidate>?> =
        moshi.adapter(Types.newParameterizedType(List::class.java, GeminiCandidate::class.java))

    private val nullableGeminiErrorAdapter: JsonAdapter<GeminiError?> =
        moshi.adapter(GeminiError::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(GeminiResponse)"

    override fun fromJson(reader: JsonReader): GeminiResponse {
        var candidates: List<GeminiCandidate>? = null
        var error: GeminiError? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> candidates = nullableListOfGeminiCandidateAdapter.fromJson(reader)
                1 -> error = nullableGeminiErrorAdapter.fromJson(reader)
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiResponse(candidates = candidates, error = error)
    }

    override fun toJson(writer: JsonWriter, value_: GeminiResponse?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("candidates")
        nullableListOfGeminiCandidateAdapter.toJson(writer, value_.candidates)
        writer.name("error")
        nullableGeminiErrorAdapter.toJson(writer, value_.error)
        writer.endObject()
    }
}

class GeminiCandidateJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiCandidate>() {

    private val options = JsonReader.Options.of("content", "finishReason")

    private val nullableGeminiContentAdapter: JsonAdapter<GeminiContent?> =
        moshi.adapter(GeminiContent::class.java)

    private val nullableStringAdapter: JsonAdapter<String?> =
        moshi.adapter(String::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(GeminiCandidate)"

    override fun fromJson(reader: JsonReader): GeminiCandidate {
        var content: GeminiContent? = null
        var finishReason: String? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> content = nullableGeminiContentAdapter.fromJson(reader)
                1 -> finishReason = nullableStringAdapter.fromJson(reader)
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiCandidate(content = content, finishReason = finishReason)
    }

    override fun toJson(writer: JsonWriter, value_: GeminiCandidate?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("content")
        nullableGeminiContentAdapter.toJson(writer, value_.content)
        writer.name("finishReason")
        nullableStringAdapter.toJson(writer, value_.finishReason)
        writer.endObject()
    }
}

class GeminiErrorJsonAdapter(
    moshi: Moshi
) : JsonAdapter<GeminiError>() {

    private val options = JsonReader.Options.of("code", "message", "status")

    private val nullableIntAdapter: JsonAdapter<Int?> =
        moshi.adapter(Int::class.javaObjectType)

    private val nullableStringAdapter: JsonAdapter<String?> =
        moshi.adapter(String::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(GeminiError)"

    override fun fromJson(reader: JsonReader): GeminiError {
        var code: Int? = null
        var message: String? = null
        var status: String? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> code = nullableIntAdapter.fromJson(reader)
                1 -> message = nullableStringAdapter.fromJson(reader)
                2 -> status = nullableStringAdapter.fromJson(reader)
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return GeminiError(code = code, message = message, status = status)
    }

    override fun toJson(writer: JsonWriter, value_: GeminiError?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("code")
        nullableIntAdapter.toJson(writer, value_.code)
        writer.name("message")
        nullableStringAdapter.toJson(writer, value_.message)
        writer.name("status")
        nullableStringAdapter.toJson(writer, value_.status)
        writer.endObject()
    }
}
