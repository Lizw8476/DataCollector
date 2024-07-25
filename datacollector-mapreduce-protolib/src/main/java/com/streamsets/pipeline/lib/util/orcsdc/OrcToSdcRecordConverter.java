package com.streamsets.pipeline.lib.util.orcsdc;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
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
import org.apache.hadoop.hive.serde2.io.HiveDecimalWritable;
import org.apache.orc.OrcFile;
import org.apache.orc.Reader;
import org.apache.orc.RecordReader;
import org.apache.orc.TypeDescription;

public class OrcToSdcRecordConverter implements AutoCloseable {
   public static final int DAYS_TO_MILLIS = 86400000;
   public static final String ORC_SCHEMA_RECORD_ATTRIBUTE = "orcSchema";
   private final Reader reader;
   private final Path orcFilePath;
   private Integer rowNumber;
   private boolean fileExhausted;
   private final RecordReader rows;
   private VectorizedRowBatch readerBatch;

   public OrcToSdcRecordConverter(Path orcFilePath) throws IOException {
      Configuration readerConf = new Configuration();
      OrcFile.ReaderOptions fileReaderOptions = OrcFile.readerOptions(readerConf);
      this.orcFilePath = orcFilePath;
      this.reader = OrcFile.createReader(this.orcFilePath, fileReaderOptions);
      this.rows = this.reader.rows();
      this.readerBatch = this.reader.getSchema().createRowBatch();
   }

   public boolean populateRecord(Record record) throws IOException {
      if (this.fileExhausted) {
         throw new IllegalStateException(String.format("ORC file %s has been completely read; no more records can be produced", this.orcFilePath.toString()));
      } else if (this.rowNumber == null) {
         boolean hasNextBatch = this.rows.nextBatch(this.readerBatch);
         if (!hasNextBatch) {
            this.rowNumber = null;
            this.rows.close();
            this.fileExhausted = true;
            return false;
         } else {
            this.rowNumber = 0;
            return this.populateRecord(record);
         }
      } else if (this.rowNumber < this.readerBatch.size) {
         populateRecordFromRow(record, this.reader.getSchema(), this.readerBatch, this.rowNumber);
         Integer var2 = this.rowNumber;
         this.rowNumber = this.rowNumber + 1;
         return true;
      } else {
         this.rowNumber = null;
         return this.populateRecord(record);
      }
   }

   private static void populateRecordFromRow(Record record, TypeDescription schema, VectorizedRowBatch batch, int rowNum) {
      record.getHeader().setAttribute("orcSchema", schema.toString());
      record.set(Field.create(new LinkedHashMap()));

      for(int c = 0; c < batch.numCols; ++c) {
         populateRecordFromRow(record, "/" + (String)schema.getFieldNames().get(c), (TypeDescription)schema.getChildren().get(c), batch.cols[c], rowNum);
      }

   }

   private static void populateRecordFromRow(Record record, String fieldPath, TypeDescription schema, ColumnVector columnVector, int rowNum) {
      int i;
      int length;
      int i;
      switch (schema.getCategory()) {
         case STRUCT:
            record.set(fieldPath, Field.create(new LinkedHashMap()));
            StructColumnVector structColVec = (StructColumnVector)columnVector;

            for(int c = 0; c < schema.getChildren().size(); ++c) {
               String fieldName = (String)schema.getFieldNames().get(c);
               populateRecordFromRow(record, fieldPath + "/" + fieldName, (TypeDescription)schema.getChildren().get(c), structColVec.fields[c], rowNum);
            }

            return;
         case UNION:
            UnionColumnVector unionColumnVector = (UnionColumnVector)columnVector;
            int childTypeInd = unionColumnVector.tags[rowNum];
            populateRecordFromRow(record, fieldPath, (TypeDescription)schema.getChildren().get(childTypeInd), unionColumnVector.fields[childTypeInd], rowNum);
            break;
         case INT:
            LongColumnVector intColVec = (LongColumnVector)columnVector;
            if (intColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.INTEGER, null));
            } else {
               int intVal = (int)intColVec.vector[rowNum];
               record.set(fieldPath, Field.create(intVal));
            }
            break;
         case LONG:
            LongColumnVector longColVec = (LongColumnVector)columnVector;
            if (longColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.LONG, null));
            } else {
               long longVal = longColVec.vector[rowNum];
               record.set(fieldPath, Field.create(longVal));
            }
            break;
         case MAP:
            record.set(fieldPath, Field.create(new LinkedHashMap()));
            MapColumnVector mapColVec = (MapColumnVector)columnVector;
            if (mapColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.MAP, null));
               break;
            } else {
               BytesColumnVector keyBytesColVec = (BytesColumnVector)mapColVec.keys;

               for(i = 0; i < mapColVec.childCount; ++i) {
                  String key = new String(keyBytesColVec.vector[i], keyBytesColVec.start[i], keyBytesColVec.length[i]);
                  populateRecordFromRow(record, fieldPath + "/" + key, (TypeDescription)schema.getChildren().get(1), mapColVec.values, i);
               }

               return;
            }
         case LIST:
            record.set(fieldPath, Field.create(new LinkedList()));
            ListColumnVector listColVec = (ListColumnVector)columnVector;
            if (listColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.LIST, null));
               break;
            } else {
               i = (int)listColVec.offsets[rowNum];
               length = (int)listColVec.lengths[rowNum];
               i = 0;

               for(int j = i; j < i + length; ++j) {
                  populateRecordFromRow(record, fieldPath + "[" + i + "]", (TypeDescription)schema.getChildren().get(0), listColVec.child, j);
                  ++i;
               }

               return;
            }
         case BYTE:
            LongColumnVector byteColVec = (LongColumnVector)columnVector;
            if (byteColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.BYTE, null));
            } else {
               length = (byte)((int)byteColVec.vector[rowNum]);
               record.set(fieldPath, Field.create((byte)length));
            }
            break;
         case BINARY:
            BytesColumnVector binaryColVec = (BytesColumnVector)columnVector;
            if (binaryColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.BYTE_ARRAY, null));
            } else {
               i = binaryColVec.start[rowNum];
               byte[] binaryData = Arrays.copyOfRange(binaryColVec.vector[rowNum], i, i + binaryColVec.length[rowNum]);
               record.set(fieldPath, Field.create(binaryData));
            }
            break;
         case BOOLEAN:
            LongColumnVector booleanColVec = (LongColumnVector)columnVector;
            if (booleanColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.BOOLEAN, null));
            } else {
               boolean booleanVal = booleanColVec.vector[rowNum] > 0L;
               record.set(fieldPath, Field.create(booleanVal));
            }
            break;
         case DATE:
            LongColumnVector dateColVec = (LongColumnVector)columnVector;
            if (dateColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.DATE, null));
            } else {
               long daysSinceEpoch = dateColVec.vector[rowNum];
               Date date = new Date(daysSinceEpoch * 86400000L);
               record.set(fieldPath, Field.createDate(date));
            }
            break;
         case DECIMAL:
            DecimalColumnVector decimalColumnVector = (DecimalColumnVector)columnVector;
            if (decimalColumnVector.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.DECIMAL, null));
            } else {
               HiveDecimalWritable decimalValue = decimalColumnVector.vector[rowNum];
               record.set(fieldPath, Field.create(decimalValue.getHiveDecimal().bigDecimalValue()));
            }
            break;
         case FLOAT:
            DoubleColumnVector floatColVec = (DoubleColumnVector)columnVector;
            if (floatColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.FLOAT, null));
            } else {
               float floatVal = (float)floatColVec.vector[rowNum];
               record.set(fieldPath, Field.create(floatVal));
            }
            break;
         case DOUBLE:
            DoubleColumnVector doubleColVec = (DoubleColumnVector)columnVector;
            if (doubleColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.DOUBLE, null));
            } else {
               double doubleVal = doubleColVec.vector[rowNum];
               record.set(fieldPath, Field.create(doubleVal));
            }
            break;
         case SHORT:
            LongColumnVector shortColVec = (LongColumnVector)columnVector;
            if (shortColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.SHORT, null));
            } else {
               short shortVal = (short)((int)shortColVec.vector[rowNum]);
               record.set(fieldPath, Field.create(shortVal));
            }
            break;
         case STRING:
         case VARCHAR:
         case CHAR:
            BytesColumnVector stringColVec = (BytesColumnVector)columnVector;
            if (stringColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.STRING, null));
            } else {
               String strValue = new String(stringColVec.vector[rowNum], stringColVec.start[rowNum], stringColVec.length[rowNum]);
               record.set(fieldPath, Field.create(strValue));
            }
            break;
         case TIMESTAMP:
            TimestampColumnVector tsColVec = (TimestampColumnVector)columnVector;
            if (tsColVec.isNull[rowNum]) {
               record.set(fieldPath, Field.create(Type.ZONED_DATETIME, null));
            } else {
               long millis = tsColVec.time[rowNum];
               int nanos = tsColVec.nanos[rowNum];
               LocalDateTime localDateTime = LocalDateTime.ofEpochSecond(millis / 1000L, nanos, ZoneOffset.UTC);
               record.set(fieldPath, Field.createZonedDateTime(ZonedDateTime.of(localDateTime, ZoneOffset.UTC)));
            }
      }

   }

   public void close() throws IOException {
      this.rows.close();
   }
}
