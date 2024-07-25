package com.streamsets.pipeline.lib.generator.delimited;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

public abstract class DelimitedDataGenerator implements DataGenerator {
   protected final CsvHeader header;
   private final String headerKey;
   private final String valueKey;
   private boolean firstRecord;
   protected boolean closed;
   private String replaceNewLines;

   public DelimitedDataGenerator(CsvHeader header, String headerKey, String valueKey, String replaceNewLines) {
      this.headerKey = headerKey;
      this.valueKey = valueKey;
      this.header = header;
      this.firstRecord = true;
      this.replaceNewLines = replaceNewLines;
   }

   CsvHeader getHeader() {
      return this.header;
   }

   String getHeaderKey() {
      return this.headerKey;
   }

   String getValueKey() {
      return this.valueKey;
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         if (this.firstRecord) {
            if (this.getHeader() == CsvHeader.WITH_HEADER) {
               this.writeHeader(record, this.getHeaderKey());
            }

            this.firstRecord = false;
         }

         this.writeLine(record, this.getValueKey());
      }
   }

   private void writeHeader(Record record, String key) throws DataGeneratorException, IOException {
      Field field = record.get();
      if (field.getType() == Type.LIST) {
         this.writeLine(record, key);
      } else {
         if (field.getType() != Type.LIST_MAP) {
            throw new DataGeneratorException(Errors.DELIMITED_GENERATOR_00, new Object[]{record.getHeader().getSourceId(), field.getType()});
         }

         LinkedHashMap columns = field.getValueAsListMap();
         Set values = columns.keySet();
         this.printRecord(values);
      }

   }

   private void writeLine(Record record, String key) throws IOException, DataGeneratorException {
      Field field = record.get();
      if (field.getType() != Type.LIST && field.getType() != Type.LIST_MAP) {
         throw new DataGeneratorException(Errors.DELIMITED_GENERATOR_00, new Object[]{record.getHeader().getSourceId(), field.getType()});
      } else {
         List columns = field.getValueAsList();
         List values = new ArrayList(columns.size());
         boolean isListMap = field.getType() == Type.LIST_MAP;

         for(int i = 0; i < columns.size(); ++i) {
            Field column = (Field)columns.get(i);
            String value;
            if (!isListMap) {
               try {
                  value = ((Field)column.getValueAsMap().get(key)).getValueAsString();
               } catch (Exception var11) {
                  throw new DataGeneratorException(Errors.DELIMITED_GENERATOR_01, new Object[]{record.getHeader().getSourceId(), i, column.getType()});
               }
            } else {
               value = column.getValueAsString();
            }

            if (value != null) {
               if (this.replaceNewLines != null) {
                  if (value.contains("\n")) {
                     value = value.replace("\n", this.replaceNewLines);
                  }

                  if (value.contains("\r")) {
                     value = value.replace("\r", this.replaceNewLines);
                  }
               }
            } else {
               value = "";
            }

            values.add(value);
         }

         this.printRecord(values);
      }
   }

   protected abstract void printRecord(Iterable var1) throws IOException;
}
