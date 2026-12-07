package com.example.media

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

internal class ItunesSearchResponseJsonAdapter(
    moshi: Moshi
) : JsonAdapter<ItunesSearchResponse>() {

    private val options = JsonReader.Options.of("results")

    private val listOfItunesPodcastItemAdapter: JsonAdapter<List<ItunesPodcastItem>> =
        moshi.adapter(Types.newParameterizedType(List::class.java, ItunesPodcastItem::class.java))

    override fun toString(): String = "GeneratedJsonAdapter(ItunesSearchResponse)"

    override fun fromJson(reader: JsonReader): ItunesSearchResponse {
        var results: List<ItunesPodcastItem> = emptyList()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> results = listOfItunesPodcastItemAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'results' was null at ${reader.path}")
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return ItunesSearchResponse(results = results)
    }

    override fun toJson(writer: JsonWriter, value_: ItunesSearchResponse?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("results")
        listOfItunesPodcastItemAdapter.toJson(writer, value_.results)
        writer.endObject()
    }
}

internal class ItunesPodcastItemJsonAdapter(
    moshi: Moshi
) : JsonAdapter<ItunesPodcastItem>() {

    private val options = JsonReader.Options.of(
        "collectionId",
        "collectionName",
        "artistName",
        "primaryGenreName",
        "feedUrl"
    )

    private val longAdapter: JsonAdapter<Long> =
        moshi.adapter(Long::class.java)

    private val stringAdapter: JsonAdapter<String> =
        moshi.adapter(String::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(ItunesPodcastItem)"

    override fun fromJson(reader: JsonReader): ItunesPodcastItem {
        var collectionId = 0L
        var collectionName = ""
        var artistName = ""
        var primaryGenreName = ""
        var feedUrl = ""

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> collectionId = longAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'collectionId' was null at ${reader.path}")
                1 -> collectionName = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'collectionName' was null at ${reader.path}")
                2 -> artistName = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'artistName' was null at ${reader.path}")
                3 -> primaryGenreName = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'primaryGenreName' was null at ${reader.path}")
                4 -> feedUrl = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'feedUrl' was null at ${reader.path}")
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return ItunesPodcastItem(
            collectionId = collectionId,
            collectionName = collectionName,
            artistName = artistName,
            primaryGenreName = primaryGenreName,
            feedUrl = feedUrl
        )
    }

    override fun toJson(writer: JsonWriter, value_: ItunesPodcastItem?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("collectionId")
        longAdapter.toJson(writer, value_.collectionId)
        writer.name("collectionName")
        stringAdapter.toJson(writer, value_.collectionName)
        writer.name("artistName")
        stringAdapter.toJson(writer, value_.artistName)
        writer.name("primaryGenreName")
        stringAdapter.toJson(writer, value_.primaryGenreName)
        writer.name("feedUrl")
        stringAdapter.toJson(writer, value_.feedUrl)
        writer.endObject()
    }
}
