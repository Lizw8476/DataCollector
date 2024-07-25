package com.streamsets.pipeline.stage.processor.parser;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.IntStream;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataParserProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(DataParserProcessor.class);
   private final DataParserConfig configs;

   public DataParserProcessor(DataParserConfig configs) {
      this.configs = configs;
   }

   protected List init() {
      List issues = super.init();
      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Field field = record.get(this.configs.fieldPathToParse);
      if (field == null) {
         throw new OnRecordErrorException(record, Errors.DATAPARSER_05, new Object[]{this.configs.fieldPathToParse, record.getHeader().getSourceId()});
      } else {
         try {
            String parserId = String.format("%s_%s_%s", ((Processor.Context)this.getContext()).getStageInfo().getInstanceName(), record.getHeader().getSourceId(), this.configs.fieldPathToParse);
            List<Record> parsedRecords;
            DataParser parser;
            switch (field.getType()) {
               case STRING:
                  parser = ((DataFormatParserService)((Processor.Context)this.getContext()).getService(DataFormatParserService.class)).getParser(parserId, field.getValueAsString());

                  try {
                     parsedRecords = parser.parseAll();
                  } catch (Throwable var17) {
                     if (parser != null) {
                        try {
                           parser.close();
                        } catch (Throwable var13) {
                           var17.addSuppressed(var13);
                        }
                     }

                     throw var17;
                  }

                  if (parser != null) {
                     parser.close();
                  }
                  break;
               case BYTE_ARRAY:
                  parser = ((DataFormatParserService)((Processor.Context)this.getContext()).getService(DataFormatParserService.class)).getParser(parserId, field.getValueAsByteArray());

                  try {
                     parsedRecords = parser.parseAll();
                  } catch (Throwable var16) {
                     if (parser != null) {
                        try {
                           parser.close();
                        } catch (Throwable var12) {
                           var16.addSuppressed(var12);
                        }
                     }

                     throw var16;
                  }

                  if (parser != null) {
                     parser.close();
                  }
                  break;
               case FILE_REF:
                  try {
                     InputStream inputStream = (InputStream)field.getValueAsFileRef().createInputStream(this.getContext(), InputStream.class);
                     byte[] fieldData = IOUtils.toByteArray(inputStream);
                     parser = ((DataFormatParserService)((Processor.Context)this.getContext()).getService(DataFormatParserService.class)).getParser(parserId, fieldData);

                     try {
                        parsedRecords = parser.parseAll();
                     } catch (Throwable var14) {
                        if (parser != null) {
                           try {
                              parser.close();
                           } catch (Throwable var11) {
                              var14.addSuppressed(var11);
                           }
                        }

                        throw var14;
                     }

                     if (parser != null) {
                        parser.close();
                     }
                     break;
                  } catch (IOException var15) {
                     throw new OnRecordErrorException(record, Errors.DATAPARSER_04, new Object[]{this.configs.fieldPathToParse, record.getHeader().getSourceId(), var15.getMessage(), var15});
                  }
               default:
                  throw new OnRecordErrorException(record, Errors.DATAPARSER_02, new Object[]{this.configs.fieldPathToParse, field.getType().name()});
            }

            if (parsedRecords != null && !parsedRecords.isEmpty()) {
               switch (this.configs.multipleValuesBehavior) {
                  case FIRST_ONLY:
                     Record first = (Record)parsedRecords.get(0);
                     record.set(this.configs.parsedFieldPath, first.get());
                     batchMaker.addRecord(record);
                     break;
                  case ALL_AS_LIST:
                     List multipleFieldValues = new LinkedList();
                     parsedRecords.forEach((parsedRecord) -> {
                        multipleFieldValues.add(parsedRecord.get());
                     });
                     record.set(this.configs.parsedFieldPath, Field.create(multipleFieldValues));
                     batchMaker.addRecord(record);
                     break;
                  case SPLIT_INTO_MULTIPLE_RECORDS:
                     String recordIdSuffix = this.configs.fieldPathToParse.replaceFirst("^/", "").replaceAll("/", "_");
                     IntStream.range(0, parsedRecords.size()).forEach((idx) -> {
                        Record parsedRecord = (Record)parsedRecords.get(idx);
                        Record splitRecord = ((Processor.Context)this.getContext()).cloneRecord(record, String.format("%s_%d", recordIdSuffix, idx));
                        splitRecord.set(this.configs.parsedFieldPath, parsedRecord.get());
                        batchMaker.addRecord(splitRecord);
                     });
               }

            } else {
               LOG.warn("No records were parsed from field {} of record {}", this.configs.fieldPathToParse, record.getHeader().getSourceId());
               batchMaker.addRecord(record);
            }
         } catch (IOException | DataParserException var18) {
            throw new OnRecordErrorException(record, Errors.DATAPARSER_01, new Object[]{this.configs.fieldPathToParse, record.getHeader().getSourceId(), var18.toString(), var18});
         }
      }
   }
}
