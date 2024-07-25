package com.streamsets.pipeline.lib.util.avroorc;

import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.avro.Schema;
import org.apache.avro.file.DataFileReader;
import org.apache.avro.file.FileReader;
import org.apache.avro.file.SeekableInput;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;
import org.apache.avro.mapred.FsInput;
import org.apache.avro.util.Utf8;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.hive.common.type.HiveDecimal;
import org.apache.hadoop.hive.ql.exec.vector.BytesColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.ColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.DecimalColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.DoubleColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.ListColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.LongColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.MapColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.StructColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.TimestampColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.UnionColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.VectorizedRowBatch;
import org.apache.hadoop.hive.serde2.io.DateWritable;
import org.apache.orc.OrcFile;
import org.apache.orc.TypeDescription;
import org.apache.orc.Writer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroToOrcRecordConverter {
   private static Logger LOG = LoggerFactory.getLogger(AvroToOrcRecordConverter.class);
   public static final int DEFAULT_ORC_BATCH_SIZE = 100000;
   private static final int MICROS_PER_MILLI = 1000;
   private static final int NANOS_PER_MICRO = 1000;
   private final int orcBatchSize;
   private final Properties orcWriterProperties;
   private final Configuration configuration;
   private TypeDescription orcSchema;
   private VectorizedRowBatch batch;
   private Writer writer;

   public AvroToOrcRecordConverter(int orcBatchSize, Properties orcWriterProperties, Configuration configuration) {
      this.orcBatchSize = orcBatchSize;
      this.orcWriterProperties = orcWriterProperties;
      this.configuration = configuration;
   }

   public void initializeWriter(Schema avroSchema, Path orcOutputFile) throws IOException {
      this.orcSchema = AvroToOrcSchemaConverter.getOrcSchema(avroSchema);
      this.batch = this.orcSchema.createRowBatch();
      this.writer = createOrcWriter(this.orcWriterProperties, this.configuration, orcOutputFile, this.orcSchema);
   }

   public void closeWriter() throws IOException {
      if (this.batch.size != 0) {
         this.writer.addRowBatch(this.batch);
         this.batch.reset();
      }

      this.writer.close();
      this.orcSchema = null;
      this.writer = null;
   }

   public void addAvroRecord(GenericRecord record) throws IOException {
      addAvroRecord(this.batch, record, this.orcSchema, this.orcBatchSize, this.writer);
   }

   public void convert(String avroInputFile, String orcOutputFile) throws IOException {
      this.convert(new Path(avroInputFile), new Path(orcOutputFile));
   }

   public void convert(Path avroInputFile, Path orcOutputFile) throws IOException {
      this.convert((SeekableInput)(new FsInput(avroInputFile, this.configuration)), (Path)orcOutputFile);
   }

   public void convert(SeekableInput avroInputFile, Path orcOutputFile) throws IOException {
      DatumReader reader = new GenericDatumReader();
      FileReader fileReader = DataFileReader.openReader(avroInputFile, reader);

      try {
         Schema avroSchema = fileReader.getSchema();
         this.initializeWriter(avroSchema, orcOutputFile);

         while(true) {
            if (!fileReader.hasNext()) {
               this.closeWriter();
               break;
            }

            GenericRecord record = (GenericRecord)fileReader.next();
            this.addAvroRecord(record);
         }
      } catch (Throwable var8) {
         if (fileReader != null) {
            try {
               fileReader.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (fileReader != null) {
         fileReader.close();
      }

   }

   public static Writer createOrcWriter(Properties orcWriterProperties, Configuration configuration, Path orcOutputFile, TypeDescription orcSchema) throws IOException {
      if (LOG.isDebugEnabled()) {
         LOG.debug("Creating ORC writer at: {}", orcOutputFile.toString());
      }

      return OrcFile.createWriter(orcOutputFile, OrcFile.writerOptions(orcWriterProperties, configuration).setSchema(orcSchema));
   }

   public static void addAvroRecord(VectorizedRowBatch batch, GenericRecord record, TypeDescription orcSchema, int orcBatchSize, Writer writer) throws IOException {
      for(int c = 0; c < batch.numCols; ++c) {
         ColumnVector colVector = batch.cols[c];
         String thisField = (String)orcSchema.getFieldNames().get(c);
         TypeDescription type = (TypeDescription)orcSchema.getChildren().get(c);
         Object fieldValue = record.get(thisField);
         Schema.Field avroField = record.getSchema().getField(thisField);
         addToVector(type, colVector, avroField.schema(), fieldValue, batch.size);
      }

      ++batch.size;
      if (batch.size % orcBatchSize == 0 || batch.size == batch.getMaxSize()) {
         writer.addRowBatch(batch);
         batch.reset();
         batch.size = 0;
      }

   }

   public static void addToVector(TypeDescription type, ColumnVector colVector, Schema avroSchema, Object value, int vectorPos) {
      int currentVecLength = colVector.isNull.length;
      if (vectorPos >= currentVecLength) {
         colVector.ensureSize(2 * currentVecLength, true);
      }

      if (value == null) {
         colVector.isNull[vectorPos] = true;
         colVector.noNulls = false;
      } else {
         String logicalType = avroSchema != null ? avroSchema.getProp("logicalType") : null;
         switch (type.getCategory()) {
            case BOOLEAN:
               LongColumnVector boolVec = (LongColumnVector)colVector;
               boolVec.vector[vectorPos] = (Boolean)value ? 1L : 0L;
               break;
            case BYTE:
               LongColumnVector byteColVec = (LongColumnVector)colVector;
               byteColVec.vector[vectorPos] = (long)(Byte)value;
               break;
            case SHORT:
               LongColumnVector shortColVec = (LongColumnVector)colVector;
               shortColVec.vector[vectorPos] = (long)(Short)value;
               break;
            case INT:
               LongColumnVector intColVec = (LongColumnVector)colVector;
               intColVec.vector[vectorPos] = (long)(Integer)value;
               break;
            case LONG:
               LongColumnVector longColVec = (LongColumnVector)colVector;
               longColVec.vector[vectorPos] = (Long)value;
               break;
            case FLOAT:
               DoubleColumnVector floatColVec = (DoubleColumnVector)colVector;
               floatColVec.vector[vectorPos] = (double)(Float)value;
               break;
            case DOUBLE:
               DoubleColumnVector doubleColVec = (DoubleColumnVector)colVector;
               doubleColVec.vector[vectorPos] = (Double)value;
               break;
            case VARCHAR:
            case CHAR:
            case STRING:
               BytesColumnVector bytesColVec = (BytesColumnVector)colVector;
               byte[] bytes = null;
               byte[] bytes;
               if (value instanceof String) {
                  bytes = ((String)value).getBytes(StandardCharsets.UTF_8);
               } else if (value instanceof Utf8) {
                  Utf8 utf8 = (Utf8)value;
                  bytes = utf8.getBytes();
               } else {
                  if (!(value instanceof GenericData.EnumSymbol)) {
                     throw new IllegalStateException(String.format("Unrecognized type for Avro %s field value, which has type %s, value %s", type.getCategory().getName(), value.getClass().getName(), value.toString()));
                  }

                  bytes = ((GenericData.EnumSymbol)value).toString().getBytes(StandardCharsets.UTF_8);
               }

               if (bytes == null) {
                  bytesColVec.isNull[vectorPos] = true;
                  bytesColVec.noNulls = false;
               } else {
                  bytesColVec.setRef(vectorPos, bytes, 0, bytes.length);
               }
               break;
            case DATE:
               LongColumnVector dateColVec = (LongColumnVector)colVector;
               int daysSinceEpoch;
               if ("date".equals(logicalType)) {
                  daysSinceEpoch = (Integer)value;
               } else if (value instanceof Date) {
                  daysSinceEpoch = DateWritable.dateToDays((Date)value);
               } else {
                  if (!(value instanceof java.util.Date)) {
                     throw new IllegalStateException(String.format("Unrecognized type for Avro DATE field value, which has type %s, value %s", value.getClass().getName(), value.toString()));
                  }

                  daysSinceEpoch = DateWritable.millisToDays(((java.util.Date)value).getTime());
               }

               dateColVec.vector[vectorPos] = (long)daysSinceEpoch;
               break;
            case TIMESTAMP:
               TimestampColumnVector tsColVec = (TimestampColumnVector)colVector;
               int nanos = 0;
               long time;
               long millis;
               if ("timestamp-millis".equals(logicalType)) {
                  time = (Long)value;
               } else if ("timestamp-micros".equals(logicalType)) {
                  millis = (Long)value;
                  time = millis / 1000L;
                  nanos = 1000 * (int)(millis % 1000L);
               } else if (value instanceof Timestamp) {
                  Timestamp tsValue = (Timestamp)value;
                  time = tsValue.getTime();
                  nanos = tsValue.getNanos();
               } else if (value instanceof Date) {
                  Date sqlDateValue = (Date)value;
                  time = sqlDateValue.getTime();
               } else {
                  if (!(value instanceof java.util.Date)) {
                     throw new IllegalStateException(String.format("Unrecognized type for Avro TIMESTAMP field value, which has type %s, value %s", value.getClass().getName(), value.toString()));
                  }

                  java.util.Date dateValue = (java.util.Date)value;
                  time = dateValue.getTime();
               }

               millis = time % 1000L;
               if (millis > 0L) {
                  nanos = (int)((long)nanos + 1000000L * millis);
               }

               tsColVec.time[vectorPos] = time;
               tsColVec.nanos[vectorPos] = nanos;
               break;
            case BINARY:
               BytesColumnVector binaryColVec = (BytesColumnVector)colVector;
               byte[] binaryBytes;
               if (value instanceof GenericData.Fixed) {
                  binaryBytes = ((GenericData.Fixed)value).bytes();
               } else if (value instanceof ByteBuffer) {
                  ByteBuffer byteBuffer = (ByteBuffer)value;
                  binaryBytes = new byte[byteBuffer.remaining()];
                  byteBuffer.get(binaryBytes);
               } else {
                  if (!(value instanceof byte[])) {
                     throw new IllegalStateException(String.format("Unrecognized type for Avro BINARY field value, which has type %s, value %s", value.getClass().getName(), value.toString()));
                  }

                  binaryBytes = (byte[])value;
               }

               binaryColVec.setRef(vectorPos, binaryBytes, 0, binaryBytes.length);
               break;
            case DECIMAL:
               DecimalColumnVector decimalColVec = (DecimalColumnVector)colVector;
               HiveDecimal decimalValue;
               if (value instanceof BigDecimal) {
                  BigDecimal decimal = (BigDecimal)value;
                  decimalValue = HiveDecimal.create(decimal);
               } else {
                  if (!(value instanceof ByteBuffer)) {
                     throw new IllegalStateException(String.format("Unexpected type for decimal (%s), cannot convert from Avro value", value.getClass().getCanonicalName()));
                  }

                  ByteBuffer byteBuffer = (ByteBuffer)value;
                  byte[] decimalBytes = new byte[byteBuffer.remaining()];
                  byteBuffer.get(decimalBytes);
                  int scale = type.getScale();
                  BigDecimal bigDecVal = AvroTypeUtilInterface.bigDecimalFromBytes(decimalBytes, scale);
                  decimalValue = HiveDecimal.create(bigDecVal);
                  if (decimalValue == null && decimalBytes.length > 0 && LOG.isWarnEnabled()) {
                     LOG.warn("Unexpected read null HiveDecimal from bytes (base-64 encoded): {}", Base64.getEncoder().encodeToString(decimalBytes));
                  }
               }

               if (decimalValue == null) {
                  decimalColVec.isNull[vectorPos] = true;
                  decimalColVec.noNulls = false;
               } else {
                  decimalColVec.set(vectorPos, decimalValue);
               }
               break;
            case LIST:
               List list = (List)value;
               ListColumnVector listColVec = (ListColumnVector)colVector;
               listColVec.offsets[vectorPos] = (long)listColVec.childCount;
               listColVec.lengths[vectorPos] = (long)list.size();
               TypeDescription listType = (TypeDescription)type.getChildren().get(0);
               Iterator var49 = list.iterator();

               while(var49.hasNext()) {
                  Object listItem = var49.next();
                  addToVector(listType, listColVec.child, avroSchema.getElementType(), listItem, listColVec.childCount++);
               }

               return;
            case MAP:
               Map mapValue = (Map)value;
               MapColumnVector mapColumnVector = (MapColumnVector)colVector;
               mapColumnVector.offsets[vectorPos] = (long)mapColumnVector.childCount;
               mapColumnVector.lengths[vectorPos] = (long)mapValue.size();

               for(Iterator var52 = mapValue.entrySet().iterator(); var52.hasNext(); ++mapColumnVector.childCount) {
                  Map.Entry entry = (Map.Entry)var52.next();
                  addToVector((TypeDescription)type.getChildren().get(0), mapColumnVector.keys, null, entry.getKey(), mapColumnVector.childCount);
                  addToVector((TypeDescription)type.getChildren().get(1), mapColumnVector.values, avroSchema.getValueType(), entry.getValue(), mapColumnVector.childCount);
               }

               return;
            case STRUCT:
               StructColumnVector structColVec = (StructColumnVector)colVector;
               GenericData.Record record = (GenericData.Record)value;

               for(int i = 0; i < type.getFieldNames().size(); ++i) {
                  String fieldName = (String)type.getFieldNames().get(i);
                  Object fieldValue = record.get(fieldName);
                  TypeDescription fieldType = (TypeDescription)type.getChildren().get(i);
                  addToVector(fieldType, structColVec.fields[i], avroSchema.getField(fieldName).schema(), fieldValue, vectorPos);
               }

               return;
            case UNION:
               UnionColumnVector unionColVec = (UnionColumnVector)colVector;
               List childTypes = type.getChildren();
               boolean added = addUnionValue(unionColVec, childTypes, avroSchema, value, vectorPos);
               if (!added) {
                  throw new IllegalStateException(String.format("Failed to add value %s to union with type %s", value == null ? "null" : value.toString(), type.toString()));
               }
         }

      }
   }

   public static boolean addUnionValue(UnionColumnVector unionVector, List unionChildTypes, Schema avroSchema, Object value, int vectorPos) {
      int matchIndex = -1;
      TypeDescription matchType = null;
      Object matchValue = null;

      for(int t = 0; t < unionChildTypes.size(); ++t) {
         TypeDescription childType = (TypeDescription)unionChildTypes.get(t);
         boolean matches = false;
         switch (childType.getCategory()) {
            case BOOLEAN:
               matches = value instanceof Boolean;
               break;
            case BYTE:
               matches = value instanceof Byte;
               break;
            case SHORT:
               matches = value instanceof Short;
               break;
            case INT:
               matches = value instanceof Integer;
               break;
            case LONG:
               matches = value instanceof Long;
               break;
            case FLOAT:
               matches = value instanceof Float;
               break;
            case DOUBLE:
               matches = value instanceof Double;
               break;
            case VARCHAR:
            case CHAR:
            case STRING:
               if (value instanceof String) {
                  matches = true;
                  matchValue = ((String)value).getBytes(StandardCharsets.UTF_8);
               } else if (value instanceof Utf8) {
                  matches = true;
                  matchValue = ((Utf8)value).getBytes();
               }
               break;
            case DATE:
               matches = value instanceof java.util.Date;
               break;
            case TIMESTAMP:
               matches = value instanceof Timestamp;
               break;
            case BINARY:
               matches = value instanceof byte[] || value instanceof GenericData.Fixed;
               break;
            case DECIMAL:
               matches = value instanceof BigDecimal;
               break;
            case LIST:
               matches = value instanceof List;
               break;
            case MAP:
               matches = value instanceof Map;
               break;
            case STRUCT:
               throw new UnsupportedOperationException("Cannot currently handle STRUCT within UNION");
            case UNION:
               List children = childType.getChildren();
               if (value == null) {
                  matches = children == null || children.size() == 0;
               } else {
                  matches = addUnionValue(unionVector, children, avroSchema, value, vectorPos);
               }
         }

         if (matches) {
            matchIndex = t;
            matchType = childType;
            break;
         }
      }

      if (value == null && matchValue != null) {
         value = matchValue;
      }

      if (matchIndex >= 0) {
         unionVector.tags[vectorPos] = matchIndex;
         if (value == null) {
            unionVector.isNull[vectorPos] = true;
            unionVector.noNulls = false;
         } else {
            addToVector(matchType, unionVector.fields[matchIndex], (Schema)avroSchema.getTypes().get(matchIndex), value, vectorPos);
         }

         return true;
      } else {
         return false;
      }
   }
}
