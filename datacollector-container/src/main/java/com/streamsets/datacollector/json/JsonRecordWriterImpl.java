package com.streamsets.datacollector.json;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.JsonRecordWriter;
import com.streamsets.pipeline.api.ext.json.Mode;
import java.io.IOException;
import java.io.Writer;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class JsonRecordWriterImpl implements JsonRecordWriter {
   private static final String EOL = System.getProperty("line.separator");
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   private static final JsonFactory JSON_FACTORY;
   private final JsonGenerator generator;
   private final boolean isArray;
   private boolean closed;

   public JsonRecordWriterImpl(Writer writer, Mode mode) throws IOException {
      this.isArray = mode == Mode.ARRAY_OBJECTS;
      this.generator = JSON_FACTORY.createGenerator(writer);
      if (this.isArray) {
         this.generator.writeStartArray();
      }

   }

   public void write(Record record) throws IOException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         this.writeFieldToJsonObject(record.get());
      }
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         this.generator.flush();
      }
   }

   public void close() throws IOException {
      this.closed = true;
      if (this.isArray) {
         this.generator.writeEndArray();
      }

      this.generator.close();
   }

   private void writeFieldToJsonObject(Field field) throws IOException {
      if (field != null && field.getValue() != null) {
         switch (field.getType()) {
            case FILE_REF:
               throw new IOException("Cannot serialize FileRef fields.");
            case MAP:
            case LIST_MAP:
               this.generator.writeStartObject();
               Map map = field.getValueAsMap();
               Iterator var6 = map.entrySet().iterator();

               while(var6.hasNext()) {
                  Map.Entry fieldEntry = (Map.Entry)var6.next();
                  this.generator.writeFieldName((String)fieldEntry.getKey());
                  this.writeFieldToJsonObject((Field)fieldEntry.getValue());
               }

               this.generator.writeEndObject();
               break;
            case LIST:
               this.generator.writeStartArray();
               List list = field.getValueAsList();
               Iterator var4 = list.iterator();

               while(var4.hasNext()) {
                  Field f = (Field)var4.next();
                  this.writeFieldToJsonObject(f);
               }

               this.generator.writeEndArray();
               break;
            case BOOLEAN:
               this.generator.writeBoolean(field.getValueAsBoolean());
               break;
            case CHAR:
               this.generator.writeString(String.valueOf(field.getValueAsChar()));
               break;
            case BYTE:
               this.generator.writeBinary(new byte[]{field.getValueAsByte()});
               break;
            case SHORT:
               this.generator.writeNumber(field.getValueAsShort());
               break;
            case INTEGER:
               this.generator.writeNumber(field.getValueAsInteger());
               break;
            case LONG:
               this.generator.writeNumber(field.getValueAsLong());
               break;
            case FLOAT:
               this.generator.writeNumber(field.getValueAsFloat());
               break;
            case DOUBLE:
               this.generator.writeNumber(field.getValueAsDouble());
               break;
            case DATE:
               this.generator.writeNumber(field.getValueAsDate().getTime());
               break;
            case DATETIME:
               this.generator.writeNumber(field.getValueAsDatetime().getTime());
               break;
            case TIME:
               this.generator.writeNumber(field.getValueAsTime().getTime());
               break;
            case DECIMAL:
               this.generator.writeNumber(field.getValueAsDecimal());
               break;
            case STRING:
               this.generator.writeString(field.getValueAsString());
               break;
            case BYTE_ARRAY:
               this.generator.writeBinary(field.getValueAsByteArray());
               break;
            case ZONED_DATETIME:
               this.generator.writeString(field.getValueAsString());
               break;
            default:
               throw new IllegalStateException(String.format("Unrecognized field type (%s) in field: %s", field.getType().name(), field.toString()));
         }

      } else {
         this.generator.writeNull();
      }
   }

   static {
      JSON_FACTORY = OBJECT_MAPPER.getFactory();
      OBJECT_MAPPER.disable(SerializationFeature.FLUSH_AFTER_WRITE_VALUE);
      JSON_FACTORY.setRootValueSeparator(EOL);
   }
}
