package com.streamsets.pipeline.stage.processor.logparser;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.api.service.dataformats.log.LogParserService;
import java.io.IOException;
import java.util.List;

public class LogParserProcessor extends SingleLaneRecordProcessor {
   private final String fieldPathToParse;
   private final String parsedFieldPath;

   public LogParserProcessor(String fieldPathToParse, String parsedFieldPath) {
      this.fieldPathToParse = fieldPathToParse;
      this.parsedFieldPath = parsedFieldPath;
   }

   protected List init() {
      List issues = super.init();
      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Field field = record.get(this.fieldPathToParse);
      if (field == null) {
         throw new OnRecordErrorException(Errors.LOGP_00, new Object[]{this.fieldPathToParse, record.getHeader().getSourceId()});
      } else {
         String value = field.getValueAsString();
         if (value == null) {
            throw new OnRecordErrorException(Errors.LOGP_01, new Object[]{this.fieldPathToParse, record.getHeader().getSourceId()});
         } else {
            try {
               DataParser parser = ((LogParserService)((Processor.Context)this.getContext()).getService(LogParserService.class)).getLogParser(record.getHeader().getSourceId(), value);

               try {
                  Record r = parser.parse();
                  if (r != null) {
                     Field parsed = r.get();
                     record.set(this.parsedFieldPath, parsed);
                  }
               } catch (Throwable var9) {
                  if (parser != null) {
                     try {
                        parser.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (parser != null) {
                  parser.close();
               }
            } catch (DataParserException | IOException var10) {
               throw new OnRecordErrorException(Errors.LOGP_03, new Object[]{this.fieldPathToParse, record.getHeader().getSourceId(), var10.toString(), var10});
            }

            if (!record.has(this.parsedFieldPath)) {
               throw new OnRecordErrorException(Errors.LOGP_02, new Object[]{this.parsedFieldPath, record.getHeader().getSourceId()});
            } else {
               batchMaker.addRecord(record);
            }
         }
      }
   }
}
