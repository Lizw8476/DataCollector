package com.streamsets.stage.config.utils;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SequenceWriter;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.avro.AvroSchemaGenerator;
import com.streamsets.pipeline.lib.generator.avro.AvroSchemaGeneratorConfig;
import com.streamsets.pipeline.lib.generator.parquet.DestinationParquetSchemaSource;
import com.streamsets.pipeline.lib.generator.parquet.ParquetDataGenerator;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.data.fileformat.AvroFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.data.fileformat.JsonFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.ParquetFileFormatConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.GZIPOutputStream;
import org.apache.avro.Schema;
import org.apache.avro.SchemaParseException;
import org.apache.avro.generic.GenericRecord;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;
import org.apache.parquet.schema.MessageType;
import org.apache.parquet.schema.MessageTypeParser;

public class FormatSerializer {
   FormatSerializer() {
   }

   public static void serialize(List records, ByRefByteArrayOutputStream byteArrayOutputStream, DataConfigs dataConfigs, StageConfigs stageConfigs) {
      OutputStream outputStream = byteArrayOutputStream;
      if (stageConfigs.isCompressed()) {
         try {
            outputStream = new GZIPOutputStream((OutputStream)outputStream);
         } catch (IOException var6) {
            throw new StageException(DataLoadingErrors.DATA_LOADING_14, new Object[]{var6});
         }
      }

      if (dataConfigs.getFileFormat().equals(FileFormat.CSV)) {
         serializeCSV(records, (OutputStream)outputStream, dataConfigs.getCsvFileFormatConfig());
      } else if (dataConfigs.getFileFormat().equals(FileFormat.AVRO)) {
         serializeAvro(records, (OutputStream)outputStream, dataConfigs.getAvroFileFormatConfig());
      } else if (dataConfigs.getFileFormat().equals(FileFormat.PARQUET)) {
         serializeParquet(records, (OutputStream)outputStream, dataConfigs.getParquetFileFormatConfig());
      } else if (dataConfigs.getFileFormat().equals(FileFormat.JSON)) {
         serializeJson(records, (OutputStream)outputStream, dataConfigs.getJsonFileFormatConfig());
      }

   }

   private static void serializeCSV(List records, OutputStream outputStream, CsvFileFormatConfig config) {
      Writer writer = new OutputStreamWriter(outputStream);
      writer = new BufferedWriter(writer);

      try {
         CSVPrinter csvPrinter = new CSVPrinter(writer, getCSVFormat(config));

         try {
            Iterator var5 = records.iterator();

            while(var5.hasNext()) {
               Record record = (Record)var5.next();
               List row = (List)record.get().getValueAsMap().values().stream().map((f) -> {
                  return f.getValue() == null ? null : f.getValue().toString();
               }).collect(Collectors.toList());
               csvPrinter.printRecord(row);
            }
         } catch (Throwable var9) {
            try {
               csvPrinter.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }

            throw var9;
         }

         csvPrinter.close();
      } catch (IOException var10) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_01, new Object[]{var10});
      }
   }

   public static CSVFormat getCSVFormat(CsvFileFormatConfig config) {
      CSVFormat csvFormat;
      switch (config.getQuotingMode()) {
         case QUOTED:
            csvFormat = CSVFormat.newFormat(config.getColumnSeparator()).withRecordSeparator('\n').withTrim(config.isTrimSpaces()).withQuote(config.getQuoteChar()).withQuoteMode(QuoteMode.MINIMAL);
            break;
         case ESCAPED:
            csvFormat = CSVFormat.newFormat(config.getColumnSeparator()).withRecordSeparator('\n').withTrim(config.isTrimSpaces()).withEscape(config.getEscapeChar()).withQuoteMode(QuoteMode.NONE);
            break;
         case BOTH:
            csvFormat = CSVFormat.newFormat(config.getColumnSeparator()).withRecordSeparator('\n').withTrim(config.isTrimSpaces()).withQuote(config.getQuoteChar()).withEscape(config.getEscapeChar()).withQuoteMode(QuoteMode.MINIMAL);
            break;
         default:
            throw new IllegalStateException("Unexpected value: " + config.getQuotingMode());
      }

      return csvFormat;
   }

   private static void serializeAvro(List records, OutputStream outputStream, AvroFileFormatConfig config) {
      AvroTypeUtilInterface avroTypeUtilInterface = AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion());

      Schema schema;
      try {
         String stringSchema = null;
         switch (config.getAvroSchemaSource()) {
            case INLINE:
               stringSchema = config.getAvroSchema();
               break;
            case HEADER:
               stringSchema = AvroTypeUtilInterface.getAvroSchemaFromHeader((Record)records.get(0), "avroSchema");
               break;
            case INFER:
               AvroSchemaGeneratorConfig generatorConfig = new AvroSchemaGeneratorConfig("StreamSets", "Doc", "Namespace", config.isAvroNullableFieldsConfig(), config.isAvroExpandTypes(), config.getPrecisionAttribute(), config.getDefaultPrecision(), config.getScaleAttribute(), config.getDefaultScale(), config.isAvroDefaultNullableConfig(), AvroSchemaGenerator.initDefaultValues(config.getAvroDefaultTypes()));
               stringSchema = AvroSchemaGenerator.generate((Record)records.get(0), generatorConfig);
         }

         schema = AvroTypeUtilInterface.parseSchema(stringSchema);
      } catch (SchemaParseException | StageException var8) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_15, new Object[]{var8});
      }

      List listOfAvroRecords = new ArrayList();

      try {
         Iterator var10 = records.iterator();

         while(var10.hasNext()) {
            Record record = (Record)var10.next();
            listOfAvroRecords.add((GenericRecord)avroTypeUtilInterface.sdcRecordToAvro(record, schema, avroTypeUtilInterface.getDefaultValuesFromSchema(schema, new HashSet())));
         }

         outputStream.write(AvroTypeUtilInterface.serializeAvroFile(schema, listOfAvroRecords));
      } catch (StageException | IOException var9) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_16, new Object[]{var9});
      }
   }

   private static void serializeParquet(List records, OutputStream outputStream, ParquetFileFormatConfig config) {
      MessageType parquetSchema = null;
      if (config.getDestinationParquetSchemaSource().equals(DestinationParquetSchemaSource.INLINE)) {
         parquetSchema = MessageTypeParser.parseMessageType(config.getSchemaSubject());
      }

      try {
         DataGenerator dataGenerator = new ParquetDataGenerator(config.getDestinationParquetSchemaSource(), parquetSchema, new HashMap(), null, "", config.isNullableFields(), 0, outputStream, config.buildOptional());

         try {
            Iterator var5 = records.iterator();

            while(var5.hasNext()) {
               Record record = (Record)var5.next();
               dataGenerator.write(record);
            }
         } catch (Throwable var8) {
            try {
               dataGenerator.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         dataGenerator.close();
      } catch (StageException | IOException var9) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_42, new Object[]{var9});
      }
   }

   private static void serializeJson(List records, OutputStream outputStream, JsonFileFormatConfig config) {
      ObjectMapper jsonMapper = new ObjectMapper();
      if (!config.isStripNulls()) {
         jsonMapper.setSerializationInclusion(Include.NON_NULL);
      }

      if (config.isStripOuterArray()) {
         jsonMapper.configure(SerializationFeature.WRAP_ROOT_VALUE, false);
      }

      try {
         SequenceWriter seq = jsonMapper.writer().withRootValueSeparator("\n").writeValues(outputStream);

         try {
            Iterator var5 = records.iterator();

            while(var5.hasNext()) {
               Record record = (Record)var5.next();
               seq.write(serializeJsonField(record.get()));
            }
         } catch (Throwable var8) {
            if (seq != null) {
               try {
                  seq.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (seq != null) {
            seq.close();
         }

      } catch (IOException var9) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_01, new Object[]{var9});
      }
   }

   private static Object serializeJsonField(Field field) {
      Field.Type type = field.getType();
      Object serializedJson;
      if (type.equals(Type.LIST)) {
         List innerList = new ArrayList();
         field.getValueAsList().forEach((f) -> {
            innerList.add(serializeJsonField(f));
         });
         serializedJson = innerList;
      } else if (!type.equals(Type.MAP) && !type.equals(Type.LIST_MAP)) {
         serializedJson = field.getValue();
      } else {
         Map innerMap = new HashMap();
         Iterator var4 = field.getValueAsMap().entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            innerMap.put((String)entry.getKey(), serializeJsonField((Field)entry.getValue()));
         }

         serializedJson = innerMap;
      }

      return serializedJson;
   }
}
