package com.example.messaging

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.UUID

class QuickContactJsonAdapter(
    moshi: Moshi
) : JsonAdapter<QuickContact>() {

    private val options = JsonReader.Options.of(
        "id",
        "displayName",
        "spokenAlias",
        "phoneNumber",
        "emailAddress",
        "preferredChannel"
    )

    private val stringAdapter: JsonAdapter<String> =
        moshi.adapter(String::class.java)

    private val messagingChannelAdapter: JsonAdapter<MessagingChannel> =
        moshi.adapter(MessagingChannel::class.java)

    override fun toString(): String = "GeneratedJsonAdapter(QuickContact)"

    override fun fromJson(reader: JsonReader): QuickContact {
        var id: String? = null
        var displayName: String? = null
        var spokenAlias = ""
        var phoneNumber = ""
        var emailAddress = ""
        var preferredChannel = MessagingChannel.SMS

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> id = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'id' was null at ${reader.path}")
                1 -> displayName = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'displayName' was null at ${reader.path}")
                2 -> spokenAlias = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'spokenAlias' was null at ${reader.path}")
                3 -> phoneNumber = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'phoneNumber' was null at ${reader.path}")
                4 -> emailAddress = stringAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'emailAddress' was null at ${reader.path}")
                5 -> preferredChannel = messagingChannelAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'preferredChannel' was null at ${reader.path}")
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return QuickContact(
            id = id ?: UUID.randomUUID().toString(),
            displayName = displayName
                ?: throw JsonDataException("Required property 'displayName' missing at ${reader.path}"),
            spokenAlias = spokenAlias,
            phoneNumber = phoneNumber,
            emailAddress = emailAddress,
            preferredChannel = preferredChannel
        )
    }

    override fun toJson(writer: JsonWriter, value_: QuickContact?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("id")
        stringAdapter.toJson(writer, value_.id)
        writer.name("displayName")
        stringAdapter.toJson(writer, value_.displayName)
        writer.name("spokenAlias")
        stringAdapter.toJson(writer, value_.spokenAlias)
        writer.name("phoneNumber")
        stringAdapter.toJson(writer, value_.phoneNumber)
        writer.name("emailAddress")
        stringAdapter.toJson(writer, value_.emailAddress)
        writer.name("preferredChannel")
        messagingChannelAdapter.toJson(writer, value_.preferredChannel)
        writer.endObject()
    }
}

class QuickContactsEnvelopeJsonAdapter(
    moshi: Moshi
) : JsonAdapter<QuickContactsEnvelope>() {

    private val options = JsonReader.Options.of("contacts")

    private val listOfQuickContactAdapter: JsonAdapter<List<QuickContact>> =
        moshi.adapter(Types.newParameterizedType(List::class.java, QuickContact::class.java))

    override fun toString(): String = "GeneratedJsonAdapter(QuickContactsEnvelope)"

    override fun fromJson(reader: JsonReader): QuickContactsEnvelope {
        var contacts: List<QuickContact> = emptyList()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.selectName(options)) {
                0 -> contacts = listOfQuickContactAdapter.fromJson(reader)
                    ?: throw JsonDataException("Non-null value 'contacts' was null at ${reader.path}")
                else -> {
                    reader.skipName()
                    reader.skipValue()
                }
            }
        }
        reader.endObject()

        return QuickContactsEnvelope(contacts = contacts)
    }

    override fun toJson(writer: JsonWriter, value_: QuickContactsEnvelope?) {
        if (value_ == null) {
            throw NullPointerException("value_ was null! Wrap in .nullSafe() to write nullable values.")
        }
        writer.beginObject()
        writer.name("contacts")
        listOfQuickContactAdapter.toJson(writer, value_.contacts)
        writer.endObject()
    }
}
