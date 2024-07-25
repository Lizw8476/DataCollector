package com.streamsets.pipeline.support.service;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.api.service.dataformats.RecoverableDataParserException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class ServicesUtil {
   public static List parseAll(Stage.Context stageContext, ToErrorContext toErrorContext, boolean produceSingleRecordPerMessage, String messageId, byte[] payload) throws StageException {
      List records = new ArrayList();

      Record record;
      try {
         DataParser parser = ((DataFormatParserService)stageContext.getService(DataFormatParserService.class)).getParser(messageId, payload);

         try {
            record = null;

            boolean recoverableExceptionHit;
            do {
               try {
                  recoverableExceptionHit = false;
                  record = parser.parse();
               } catch (RecoverableDataParserException var11) {
                  handleException(stageContext, toErrorContext, messageId, var11, var11.getUnparsedRecord());
                  recoverableExceptionHit = true;
                  continue;
               }

               if (record != null) {
                  records.add(record);
               }
            } while(record != null || recoverableExceptionHit);
         } catch (Throwable var12) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var10) {
                  var12.addSuppressed(var10);
               }
            }

            throw var12;
         }

         if (parser != null) {
            parser.close();
         }
      } catch (DataParserException | IOException var13) {
         record = stageContext.createRecord(messageId);
         record.set(Field.create(payload));
         handleException(stageContext, toErrorContext, messageId, var13, record);
         return records;
      }

      if (produceSingleRecordPerMessage) {
         List list = new ArrayList();
         Iterator var15 = records.iterator();

         while(var15.hasNext()) {
            Record record2 = (Record)var15.next();
            list.add(record2.get());
         }

         record = (Record)records.get(0);
         record.set(Field.create(list));
         records.clear();
         records.add(record);
      }

      return records;
   }

   private static void handleException(Stage.Context stageContext, ToErrorContext errorContext, String messageId, Exception ex, Record record) throws StageException {
      switch (stageContext.getOnErrorRecord()) {
         case TO_ERROR:
            errorContext.toError(record, ServiceErrors.SERVICE_ERROR_001, new Object[]{messageId, ex.toString(), ex});
         case DISCARD:
            return;
         case STOP_PIPELINE:
            if (ex instanceof StageException) {
               throw (StageException)ex;
            }

            throw new StageException(ServiceErrors.SERVICE_ERROR_001, new Object[]{messageId, ex.toString(), ex});
         default:
            throw new IllegalStateException(Utils.format("Unknown on error value '{}'", new Object[]{stageContext, ex}));
      }
   }
}
