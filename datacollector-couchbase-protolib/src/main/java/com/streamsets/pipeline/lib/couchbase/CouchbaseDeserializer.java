package com.streamsets.pipeline.lib.couchbase;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CouchbaseDeserializer extends JsonDeserializer {
   private final boolean decimalForFloat = Boolean.parseBoolean(System.getProperty("com.couchbase.json.decimalForFloat", "false"));
   private static final String CAS_METADATA_KEY = "cas";
   private static final String EXPIRATION_METADATA_KEY = "expiration";
   private static final String FLAGS_METADATA_KEY = "flags";
   private static final String ID_METADATA_KEY = "id";
   private static final String KEYSPACE_METADATA_KEY = "keyspace";
   private static final String TYPE_METADATA_KEY = "type";

   public CouchbaseDocument deserialize(JsonParser jp, DeserializationContext ctxt) throws IOException {
      Field object = this.decodeObject(jp);
      Map objectMap = object.getValueAsMap();
      Field data = (Field)objectMap.get("DOCUMENT");
      Map meta = ((Field)objectMap.get("METADATA")).getValueAsListMap();
      return (new CouchbaseDocument.Builder()).data(data).cas(((Field)meta.get("cas")).getValueAsLong()).expiration(((Field)meta.get("expiration")).getValueAsInteger()).flags(((Field)meta.get("flags")).getValueAsInteger()).id(((Field)meta.get("id")).getValueAsString()).keyspace(((Field)meta.get("keyspace")).getValueAsString()).type(((Field)meta.get("type")).getValueAsString()).build();
   }

   private Field decodeObject(JsonParser parser) throws IOException {
      this.expectCurrentToken(parser, JsonToken.START_OBJECT);
      LinkedHashMap fields = new LinkedHashMap();

      while(true) {
         JsonToken current = parser.nextToken();
         if (current == JsonToken.END_OBJECT) {
            return Field.createListMap(fields);
         }

         this.expectCurrentToken(parser, JsonToken.FIELD_NAME);
         parser.nextToken();
         fields.put(parser.getCurrentName(), this.decodeValue(parser));
      }
   }

   private Field decodeArray(JsonParser parser) throws IOException {
      this.expectCurrentToken(parser, JsonToken.START_ARRAY);
      List fields = new ArrayList();

      while(true) {
         JsonToken current = parser.nextToken();
         if (current == JsonToken.END_ARRAY) {
            return Field.create(fields);
         }

         fields.add(this.decodeValue(parser));
      }
   }

   private Field decodeValue(JsonParser parser) throws IOException {
      JsonToken current = parser.currentToken();
      switch (current) {
         case START_OBJECT:
            return this.decodeObject(parser);
         case START_ARRAY:
            return this.decodeArray(parser);
         case VALUE_TRUE:
         case VALUE_FALSE:
            return Field.create(parser.getBooleanValue());
         case VALUE_STRING:
            return Field.create(parser.getValueAsString());
         case VALUE_NUMBER_INT:
         case VALUE_NUMBER_FLOAT:
            switch (parser.getNumberType()) {
               case INT:
                  return Field.create(parser.getNumberValue().intValue());
               case FLOAT:
                  if (this.decimalForFloat) {
                     return Field.create(parser.getDecimalValue());
                  }

                  return Field.create(parser.getNumberValue().floatValue());
               case DOUBLE:
               case BIG_DECIMAL:
                  return Field.create(parser.getNumberValue().doubleValue());
               case LONG:
               case BIG_INTEGER:
               default:
                  return Field.create(parser.getNumberValue().longValue());
            }
         case VALUE_NULL:
            return Field.create(Type.STRING, null);
         default:
            throw new IOException("Unexpected JSON token: " + current);
      }
   }

   private void expectCurrentToken(JsonParser parser, JsonToken expected) throws IOException {
      if (parser.getCurrentToken() != expected) {
         throw new IOException("Expected " + expected + " but got " + parser.currentToken());
      }
   }
}
