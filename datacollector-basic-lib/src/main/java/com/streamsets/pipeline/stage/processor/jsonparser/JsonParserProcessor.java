package com.streamsets.pipeline.stage.processor.jsonparser;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.api.impl.TypeSupportConversionException;
import com.streamsets.pipeline.lib.parser.json.JsonCharDataParser;
import java.io.IOException;
import java.io.StringReader;

public class JsonParserProcessor extends SingleLaneRecordProcessor {
   private final String fieldPathToParse;
   private final boolean removeCtrlChars;
   private final String parsedFieldPath;

   public JsonParserProcessor(String fieldPathToParse, boolean removeCtrlChars, String parsedFieldPath) {
      this.fieldPathToParse = fieldPathToParse;
      this.removeCtrlChars = removeCtrlChars;
      this.parsedFieldPath = parsedFieldPath;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Field field = record.get(this.fieldPathToParse);
      if (field == null) {
         throw new OnRecordErrorException(Errors.JSONP_00, new Object[]{record.getHeader().getSourceId(), this.fieldPathToParse});
      } else {
         String value = null;

         try {
            value = field.getValueAsString();
         } catch (TypeSupportConversionException var9) {
            throw new OnRecordErrorException(record, var9.errorCode, var9.params);
         }

         if (value == null) {
            throw new OnRecordErrorException(Errors.JSONP_01, new Object[]{record.getHeader().getSourceId(), this.fieldPathToParse});
         } else {
            try {
               OverrunReader reader = new OverrunReader(new StringReader(value), -1, false, this.removeCtrlChars);

               try {
                  JsonCharDataParser parser = new JsonCharDataParser(this.getContext(), "", reader, 0L, Mode.MULTIPLE_OBJECTS, -1);
                  Field parsed = parser.parseAsField();
                  if (parsed != null) {
                     record.set(this.parsedFieldPath, parsed);
                  }
               } catch (Throwable var10) {
                  try {
                     reader.close();
                  } catch (Throwable var8) {
                     var10.addSuppressed(var8);
                  }

                  throw var10;
               }

               reader.close();
            } catch (IOException var11) {
               throw new OnRecordErrorException(Errors.JSONP_03, new Object[]{record.getHeader().getSourceId(), this.fieldPathToParse, var11.toString(), var11});
            }

            batchMaker.addRecord(record);
         }
      }
   }
}
