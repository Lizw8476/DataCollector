package org.apache.parquet.avro;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.Date;
import java.time.LocalDate;
import java.time.temporal.JulianFields;
import java.util.Calendar;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import org.apache.avro.Conversion;
import org.apache.avro.LogicalType;
import org.apache.avro.Schema;
import org.apache.avro.Schema.Type;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericFixed;
import org.apache.avro.generic.IndexedRecord;
import org.apache.avro.util.Utf8;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.util.ReflectionUtils;
import org.apache.parquet.Preconditions;
import org.apache.parquet.hadoop.api.WriteSupport;
import org.apache.parquet.io.api.Binary;
import org.apache.parquet.io.api.RecordConsumer;
import org.apache.parquet.schema.GroupType;
import org.apache.parquet.schema.MessageType;
import org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName;
import org.apache.parquet.schema.Type.Repetition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroWriteSupportInt96Avro18 extends WriteSupport {
   private static final Logger LOG = LoggerFactory.getLogger(AvroWriteSupportInt96Avro18.class);
   public static final String AVRO_DATA_SUPPLIER = "parquet.avro.write.data.supplier";
   static final String AVRO_SCHEMA = "parquet.avro.schema";
   private static final Schema MAP_KEY_SCHEMA;
   public static final String WRITE_OLD_LIST_STRUCTURE = "parquet.avro.write-old-list-structure";
   static final boolean WRITE_OLD_LIST_STRUCTURE_DEFAULT = true;
   private static final String MAP_REPEATED_NAME = "key_value";
   private static final String MAP_KEY_NAME = "key";
   private static final String MAP_VALUE_NAME = "value";
   private static final String LIST_REPEATED_NAME = "list";
   private static final String OLD_LIST_REPEATED_NAME = "array";
   static final String LIST_ELEMENT_NAME = "element";
   private RecordConsumer recordConsumer;
   private MessageType rootSchema;
   private Schema rootAvroSchema;
   private LogicalType rootLogicalType;
   private Conversion rootConversion;
   private GenericData model;
   private ListWriter listWriter;
   private String timeZoneId;

   public static void setAvroDataSupplier(Configuration configuration, Class suppClass) {
      configuration.set("parquet.avro.write.data.supplier", suppClass.getName());
   }

   /** @deprecated */
   @Deprecated
   public AvroWriteSupportInt96Avro18(MessageType schema, Schema avroSchema) {
      this(schema, avroSchema, null);
   }

   public AvroWriteSupportInt96Avro18(MessageType schema, Schema avroSchema, GenericData model) {
      this(schema, avroSchema, model, null);
   }

   public AvroWriteSupportInt96Avro18(MessageType schema, Schema avroSchema, GenericData model, String timeZoneId) {
      this.rootSchema = schema;
      this.rootAvroSchema = avroSchema;
      this.rootLogicalType = this.rootAvroSchema.getLogicalType();
      this.model = model;
      this.timeZoneId = timeZoneId;
   }

   public String getName() {
      return "avro";
   }

   public static void setSchema(Configuration configuration, Schema schema) {
      configuration.set("parquet.avro.schema", schema.toString());
   }

   public WriteSupport.WriteContext init(Configuration configuration) {
      if (this.rootAvroSchema == null) {
         this.rootAvroSchema = (new Schema.Parser()).parse(configuration.get("parquet.avro.schema"));
         this.rootSchema = (new AvroSchemaConverter()).convert(this.rootAvroSchema);
      }

      if (this.model == null) {
         this.model = getDataModel(configuration);
      }

      boolean writeOldListStructure = configuration.getBoolean("parquet.avro.write-old-list-structure", true);
      if (writeOldListStructure) {
         this.listWriter = new TwoLevelListWriter();
      } else {
         this.listWriter = new ThreeLevelListWriter();
      }

      Map extraMetaData = new HashMap();
      extraMetaData.put("parquet.avro.schema", this.rootAvroSchema.toString());
      return new WriteSupport.WriteContext(this.rootSchema, extraMetaData);
   }

   public void prepareForWrite(RecordConsumer recordConsumer) {
      this.recordConsumer = recordConsumer;
   }

   public void write(IndexedRecord record) {
      this.write((Object)record);
   }

   public void write(Object record) {
      if (this.rootLogicalType != null) {
         Conversion conversion = this.model.getConversionByClass(record.getClass(), this.rootLogicalType);
         this.recordConsumer.startMessage();
         this.writeRecordFields(this.rootSchema, this.rootAvroSchema, this.convert(this.rootAvroSchema, this.rootLogicalType, conversion, record));
         this.recordConsumer.endMessage();
      } else {
         this.recordConsumer.startMessage();
         this.writeRecordFields(this.rootSchema, this.rootAvroSchema, record);
         this.recordConsumer.endMessage();
      }

   }

   private void writeRecord(GroupType schema, Schema avroSchema, Object record) {
      this.recordConsumer.startGroup();
      this.writeRecordFields(schema, avroSchema, record);
      this.recordConsumer.endGroup();
   }

   private void writeRecordFields(GroupType schema, Schema avroSchema, Object record) {
      List fields = schema.getFields();
      List avroFields = avroSchema.getFields();
      int index = 0;

      for(int avroIndex = 0; avroIndex < avroFields.size(); ++avroIndex) {
         Schema.Field avroField = (Schema.Field)avroFields.get(avroIndex);
         if (!avroField.schema().getType().equals(Type.NULL)) {
            org.apache.parquet.schema.Type fieldType = (org.apache.parquet.schema.Type)fields.get(index);
            Object value = this.model.getField(record, avroField.name(), avroIndex);
            if (value != null) {
               this.recordConsumer.startField(fieldType.getName(), index);
               this.writeValue(fieldType, avroField.schema(), value);
               this.recordConsumer.endField(fieldType.getName(), index);
            } else if (fieldType.isRepetition(Repetition.REQUIRED)) {
               throw new RuntimeException("Null-value for required field: " + avroField.name());
            }

            ++index;
         }
      }

   }

   private void writeMap(GroupType schema, Schema avroSchema, Map map) {
      GroupType innerGroup = schema.getType(0).asGroupType();
      org.apache.parquet.schema.Type keyType = innerGroup.getType(0);
      org.apache.parquet.schema.Type valueType = innerGroup.getType(1);
      this.recordConsumer.startGroup();
      if (map.size() > 0) {
         this.recordConsumer.startField("key_value", 0);

         for(Iterator var7 = map.entrySet().iterator(); var7.hasNext(); this.recordConsumer.endGroup()) {
            Map.Entry entry = (Map.Entry)var7.next();
            this.recordConsumer.startGroup();
            this.recordConsumer.startField("key", 0);
            this.writeValue(keyType, MAP_KEY_SCHEMA, entry.getKey());
            this.recordConsumer.endField("key", 0);
            Object value = entry.getValue();
            if (value != null) {
               this.recordConsumer.startField("value", 1);
               this.writeValue(valueType, avroSchema.getValueType(), value);
               this.recordConsumer.endField("value", 1);
            } else if (!valueType.isRepetition(Repetition.OPTIONAL)) {
               throw new RuntimeException("Null map value for " + avroSchema.getName());
            }
         }

         this.recordConsumer.endField("key_value", 0);
      }

      this.recordConsumer.endGroup();
   }

   private void writeUnion(GroupType parquetSchema, Schema avroSchema, Object value) {
      this.recordConsumer.startGroup();
      int avroIndex = this.model.resolveUnion(avroSchema, value);
      GroupType parquetGroup = parquetSchema.asGroupType();
      int parquetIndex = avroIndex;

      for(int i = 0; i < avroIndex; ++i) {
         if (((Schema)avroSchema.getTypes().get(i)).getType().equals(Type.NULL)) {
            --parquetIndex;
         }
      }

      String memberName = "member" + parquetIndex;
      this.recordConsumer.startField(memberName, parquetIndex);
      this.writeValue(parquetGroup.getType(parquetIndex), (Schema)avroSchema.getTypes().get(avroIndex), value);
      this.recordConsumer.endField(memberName, parquetIndex);
      this.recordConsumer.endGroup();
   }

   private void writeValue(org.apache.parquet.schema.Type type, Schema avroSchema, Object value) {
      Schema nonNullAvroSchema = AvroSchemaConverter.getNonNull(avroSchema);
      LogicalType logicalType = nonNullAvroSchema.getLogicalType();
      if (logicalType != null) {
         Conversion conversion = this.model.getConversionByClass(value.getClass(), logicalType);
         this.writeValueWithoutConversion(type, nonNullAvroSchema, this.convert(nonNullAvroSchema, logicalType, conversion, value));
      } else {
         this.writeValueWithoutConversion(type, nonNullAvroSchema, value);
      }

   }

   private Object convert(Schema schema, LogicalType logicalType, Conversion conversion, Object datum) {
      if (conversion == null) {
         return datum;
      } else {
         Class fromClass = conversion.getConvertedType();
         switch (schema.getType()) {
            case RECORD:
               return conversion.toRecord(fromClass.cast(datum), schema, logicalType);
            case ENUM:
               return conversion.toEnumSymbol(fromClass.cast(datum), schema, logicalType);
            case ARRAY:
               return conversion.toArray(fromClass.cast(datum), schema, logicalType);
            case MAP:
               return conversion.toMap(fromClass.cast(datum), schema, logicalType);
            case FIXED:
               return conversion.toFixed(fromClass.cast(datum), schema, logicalType);
            case STRING:
               return conversion.toCharSequence(fromClass.cast(datum), schema, logicalType);
            case BYTES:
               return conversion.toBytes(fromClass.cast(datum), schema, logicalType);
            case INT:
               return conversion.toInt(fromClass.cast(datum), schema, logicalType);
            case LONG:
               return conversion.toLong(fromClass.cast(datum), schema, logicalType);
            case FLOAT:
               return conversion.toFloat(fromClass.cast(datum), schema, logicalType);
            case DOUBLE:
               return conversion.toDouble(fromClass.cast(datum), schema, logicalType);
            case BOOLEAN:
               return conversion.toBoolean(fromClass.cast(datum), schema, logicalType);
            default:
               return datum;
         }
      }
   }

   private void writeValueWithoutConversion(org.apache.parquet.schema.Type type, Schema avroSchema, Object value) {
      switch (avroSchema.getType()) {
         case RECORD:
            this.writeRecord(type.asGroupType(), avroSchema, value);
            break;
         case ENUM:
            this.recordConsumer.addBinary(Binary.fromString(value.toString()));
            break;
         case ARRAY:
            this.listWriter.writeList(type.asGroupType(), avroSchema, value);
            break;
         case MAP:
            this.writeMap(type.asGroupType(), avroSchema, (Map)value);
            break;
         case FIXED:
            this.recordConsumer.addBinary(Binary.fromReusedByteArray(((GenericFixed)value).bytes()));
            break;
         case STRING:
            this.recordConsumer.addBinary(this.fromAvroString(value));
            break;
         case BYTES:
            if (value instanceof byte[]) {
               this.recordConsumer.addBinary(Binary.fromReusedByteArray((byte[])value));
            } else {
               this.recordConsumer.addBinary(Binary.fromReusedByteBuffer((ByteBuffer)value));
            }
            break;
         case INT:
            if (value instanceof Character) {
               this.recordConsumer.addInteger((Character)value);
            } else {
               this.recordConsumer.addInteger(((Number)value).intValue());
            }
            break;
         case LONG:
            if (type.asPrimitiveType().getPrimitiveTypeName().equals(PrimitiveTypeName.INT96)) {
               long NANOS_PER_HOUR = TimeUnit.HOURS.toNanos(1L);
               long NANOS_PER_MINUTE = TimeUnit.MINUTES.toNanos(1L);
               long NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1L);
               long NANOS_PER_MILLISECOND = TimeUnit.MILLISECONDS.toNanos(1L);
               long timestamp = ((Number)value).longValue();
               Calendar calendar;
               if (this.timeZoneId != null && !this.timeZoneId.isEmpty()) {
                  calendar = Calendar.getInstance(TimeZone.getTimeZone(this.timeZoneId));
               } else {
                  calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
               }

               calendar.setTime(new Date(timestamp));
               LocalDate dt = LocalDate.of(calendar.get(1), calendar.get(2) + 1, calendar.get(5));
               int julianDays = (int)JulianFields.JULIAN_DAY.getFrom(dt);
               long nanos = (long)calendar.get(11) * NANOS_PER_HOUR + (long)calendar.get(12) * NANOS_PER_MINUTE + (long)calendar.get(13) * NANOS_PER_SECOND + (long)calendar.get(14) * NANOS_PER_MILLISECOND;
               byte[] timestampBuffer = new byte[12];
               ByteBuffer buf = ByteBuffer.wrap(timestampBuffer);
               buf.order(ByteOrder.LITTLE_ENDIAN).putLong(nanos).putInt(julianDays);
               Binary timestampBinary = Binary.fromReusedByteArray(timestampBuffer);
               this.recordConsumer.addBinary(timestampBinary);
            } else {
               this.recordConsumer.addLong(((Number)value).longValue());
            }
            break;
         case FLOAT:
            this.recordConsumer.addFloat(((Number)value).floatValue());
            break;
         case DOUBLE:
            this.recordConsumer.addDouble(((Number)value).doubleValue());
            break;
         case BOOLEAN:
            this.recordConsumer.addBoolean((Boolean)value);
            break;
         case UNION:
            this.writeUnion(type.asGroupType(), avroSchema, value);
      }

   }

   private Binary fromAvroString(Object value) {
      if (value instanceof Utf8) {
         Utf8 utf8 = (Utf8)value;
         return Binary.fromReusedByteArray(utf8.getBytes(), 0, utf8.getByteLength());
      } else {
         return Binary.fromCharSequence((CharSequence)value);
      }
   }

   private static GenericData getDataModel(Configuration conf) {
      Class suppClass = conf.getClass("parquet.avro.write.data.supplier", SpecificDataSupplier.class, AvroDataSupplier.class);
      return ((AvroDataSupplier)ReflectionUtils.newInstance(suppClass, conf)).get();
   }

   static {
      MAP_KEY_SCHEMA = Schema.create(Type.STRING);
   }

   private class TwoLevelListWriter extends ListWriter {
      private TwoLevelListWriter() {
         super(null);
      }

      public void writeCollection(GroupType schema, Schema avroSchema, Collection array) {
         if (array.size() > 0) {
            AvroWriteSupportInt96Avro18.this.recordConsumer.startField("array", 0);

            try {
               Iterator var4 = array.iterator();

               while(var4.hasNext()) {
                  Object eltx = var4.next();
                  AvroWriteSupportInt96Avro18.this.writeValue(schema.getType(0), avroSchema.getElementType(), eltx);
               }
            } catch (NullPointerException var8) {
               int i = 0;

               for(Iterator var6 = array.iterator(); var6.hasNext(); ++i) {
                  Object elt = var6.next();
                  if (elt == null) {
                     throw new NullPointerException("Array contains a null element at " + i + "\nSet parquet.avro.write-old-list-structure=false to turn on support for arrays with null elements.");
                  }
               }

               throw var8;
            }

            AvroWriteSupportInt96Avro18.this.recordConsumer.endField("array", 0);
         }

      }

      protected void writeObjectArray(GroupType type, Schema schema, Object[] array) {
         if (array.length > 0) {
            AvroWriteSupportInt96Avro18.this.recordConsumer.startField("array", 0);

            int i;
            try {
               Object[] var4 = array;
               i = array.length;

               for(int var6 = 0; var6 < i; ++var6) {
                  Object element = var4[var6];
                  AvroWriteSupportInt96Avro18.this.writeValue(type.getType(0), schema.getElementType(), element);
               }
            } catch (NullPointerException var8) {
               for(i = 0; i < array.length; ++i) {
                  if (array[i] == null) {
                     throw new NullPointerException("Array contains a null element at " + i + "\nSet parquet.avro.write-old-list-structure=false to turn on support for arrays with null elements.");
                  }
               }

               throw var8;
            }

            AvroWriteSupportInt96Avro18.this.recordConsumer.endField("array", 0);
         }

      }

      protected void startArray() {
         AvroWriteSupportInt96Avro18.this.recordConsumer.startField("array", 0);
      }

      protected void endArray() {
         AvroWriteSupportInt96Avro18.this.recordConsumer.endField("array", 0);
      }

      // $FF: synthetic method
      TwoLevelListWriter(Object x1) {
         this();
      }
   }

   private abstract class ListWriter {
      private ListWriter() {
      }

      protected abstract void writeCollection(GroupType var1, Schema var2, Collection var3);

      protected abstract void writeObjectArray(GroupType var1, Schema var2, Object[] var3);

      protected abstract void startArray();

      protected abstract void endArray();

      public void writeList(GroupType schema, Schema avroSchema, Object value) {
         AvroWriteSupportInt96Avro18.this.recordConsumer.startGroup();
         if (value instanceof Collection) {
            this.writeCollection(schema, avroSchema, (Collection)value);
         } else {
            Class arrayClass = value.getClass();
            Preconditions.checkArgument(arrayClass.isArray(), "Cannot write unless collection or array: " + arrayClass.getName());
            this.writeJavaArray(schema, avroSchema, arrayClass, value);
         }

         AvroWriteSupportInt96Avro18.this.recordConsumer.endGroup();
      }

      public void writeJavaArray(GroupType schema, Schema avroSchema, Class arrayClass, Object value) {
         Class elementClass = arrayClass.getComponentType();
         if (!elementClass.isPrimitive()) {
            this.writeObjectArray(schema, avroSchema, (Object[])value);
         } else {
            switch (avroSchema.getElementType().getType()) {
               case INT:
                  if (elementClass == Byte.TYPE) {
                     this.writeByteArray((byte[])value);
                  } else if (elementClass == Character.TYPE) {
                     this.writeCharArray((char[])value);
                  } else if (elementClass == Short.TYPE) {
                     this.writeShortArray((short[])value);
                  } else {
                     if (elementClass != Integer.TYPE) {
                        throw new IllegalArgumentException("Cannot write as an int array: " + arrayClass.getName());
                     }

                     this.writeIntArray((int[])value);
                  }
                  break;
               case LONG:
                  Preconditions.checkArgument(elementClass == Long.TYPE, "Cannot write as long array: " + arrayClass.getName());
                  this.writeLongArray((long[])value);
                  break;
               case FLOAT:
                  Preconditions.checkArgument(elementClass == Float.TYPE, "Cannot write as float array: " + arrayClass.getName());
                  this.writeFloatArray((float[])value);
                  break;
               case DOUBLE:
                  Preconditions.checkArgument(elementClass == Double.TYPE, "Cannot write as double array: " + arrayClass.getName());
                  this.writeDoubleArray((double[])value);
                  break;
               case BOOLEAN:
                  Preconditions.checkArgument(elementClass == Boolean.TYPE, "Cannot write as boolean array: " + arrayClass.getName());
                  this.writeBooleanArray((boolean[])value);
                  break;
               default:
                  throw new IllegalArgumentException("Cannot write " + avroSchema.getElementType() + " array: " + arrayClass.getName());
            }

         }
      }

      protected void writeBooleanArray(boolean[] array) {
         if (array.length > 0) {
            this.startArray();
            boolean[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               boolean element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addBoolean(element);
            }

            this.endArray();
         }

      }

      protected void writeByteArray(byte[] array) {
         if (array.length > 0) {
            this.startArray();
            byte[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               byte element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addInteger(element);
            }

            this.endArray();
         }

      }

      protected void writeShortArray(short[] array) {
         if (array.length > 0) {
            this.startArray();
            short[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               short element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addInteger(element);
            }

            this.endArray();
         }

      }

      protected void writeCharArray(char[] array) {
         if (array.length > 0) {
            this.startArray();
            char[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               char element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addInteger(element);
            }

            this.endArray();
         }

      }

      protected void writeIntArray(int[] array) {
         if (array.length > 0) {
            this.startArray();
            int[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               int element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addInteger(element);
            }

            this.endArray();
         }

      }

      protected void writeLongArray(long[] array) {
         if (array.length > 0) {
            this.startArray();
            long[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               long element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addLong(element);
            }

            this.endArray();
         }

      }

      protected void writeFloatArray(float[] array) {
         if (array.length > 0) {
            this.startArray();
            float[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               float element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addFloat(element);
            }

            this.endArray();
         }

      }

      protected void writeDoubleArray(double[] array) {
         if (array.length > 0) {
            this.startArray();
            double[] var2 = array;
            int var3 = array.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               double element = var2[var4];
               AvroWriteSupportInt96Avro18.this.recordConsumer.addDouble(element);
            }

            this.endArray();
         }

      }

      // $FF: synthetic method
      ListWriter(Object x1) {
         this();
      }
   }

   private class ThreeLevelListWriter extends ListWriter {
      private ThreeLevelListWriter() {
         super(null);
      }

      protected void writeCollection(GroupType type, Schema schema, Collection collection) {
         if (collection.size() > 0) {
            AvroWriteSupportInt96Avro18.this.recordConsumer.startField("list", 0);
            GroupType repeatedType = type.getType(0).asGroupType();
            org.apache.parquet.schema.Type elementType = repeatedType.getType(0);

            for(Iterator var6 = collection.iterator(); var6.hasNext(); AvroWriteSupportInt96Avro18.this.recordConsumer.endGroup()) {
               Object element = var6.next();
               AvroWriteSupportInt96Avro18.this.recordConsumer.startGroup();
               if (element != null) {
                  AvroWriteSupportInt96Avro18.this.recordConsumer.startField("element", 0);
                  AvroWriteSupportInt96Avro18.this.writeValue(elementType, schema.getElementType(), element);
                  AvroWriteSupportInt96Avro18.this.recordConsumer.endField("element", 0);
               } else if (!elementType.isRepetition(Repetition.OPTIONAL)) {
                  throw new RuntimeException("Null list element for " + schema.getName());
               }
            }

            AvroWriteSupportInt96Avro18.this.recordConsumer.endField("list", 0);
         }

      }

      protected void writeObjectArray(GroupType type, Schema schema, Object[] array) {
         if (array.length > 0) {
            AvroWriteSupportInt96Avro18.this.recordConsumer.startField("list", 0);
            GroupType repeatedType = type.getType(0).asGroupType();
            org.apache.parquet.schema.Type elementType = repeatedType.getType(0);
            Object[] var6 = array;
            int var7 = array.length;

            for(int var8 = 0; var8 < var7; ++var8) {
               Object element = var6[var8];
               AvroWriteSupportInt96Avro18.this.recordConsumer.startGroup();
               if (element != null) {
                  AvroWriteSupportInt96Avro18.this.recordConsumer.startField("element", 0);
                  AvroWriteSupportInt96Avro18.this.writeValue(elementType, schema.getElementType(), element);
                  AvroWriteSupportInt96Avro18.this.recordConsumer.endField("element", 0);
               } else if (!elementType.isRepetition(Repetition.OPTIONAL)) {
                  throw new RuntimeException("Null list element for " + schema.getName());
               }

               AvroWriteSupportInt96Avro18.this.recordConsumer.endGroup();
            }

            AvroWriteSupportInt96Avro18.this.recordConsumer.endField("list", 0);
         }

      }

      protected void startArray() {
         AvroWriteSupportInt96Avro18.this.recordConsumer.startField("list", 0);
         AvroWriteSupportInt96Avro18.this.recordConsumer.startGroup();
         AvroWriteSupportInt96Avro18.this.recordConsumer.startField("element", 0);
      }

      protected void endArray() {
         AvroWriteSupportInt96Avro18.this.recordConsumer.endField("element", 0);
         AvroWriteSupportInt96Avro18.this.recordConsumer.endGroup();
         AvroWriteSupportInt96Avro18.this.recordConsumer.endField("list", 0);
      }

      // $FF: synthetic method
      ThreeLevelListWriter(Object x1) {
         this();
      }
   }
}
