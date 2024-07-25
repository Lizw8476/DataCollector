package com.streamsets.pipeline.stage.processor.base64;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.lib.util.CommonError;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.lang3.tuple.Pair;

abstract class Base64BaseProcessor extends SingleLaneRecordProcessor {
   private final List fieldsToDecode;
   private ErrorRecordHandler errorRecordHandler;

   protected Base64BaseProcessor(List fieldsToDecode) {
      this.fieldsToDecode = fieldsToDecode;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         this.process((Record)records.next(), batchMaker);
      }

   }

   public void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      try {
         Iterator var3 = this.fieldsToDecode.iterator();

         while(var3.hasNext()) {
            Pair fieldToDecode = (Pair)var3.next();
            String originFieldPath = (String)fieldToDecode.getKey();
            String resultFieldPath = (String)fieldToDecode.getValue();
            Field original = record.get(originFieldPath);
            if (original != null) {
               if (original.getType() != Type.BYTE_ARRAY) {
                  throw new OnRecordErrorException(CommonError.CMN_0100, new Object[]{original.getType().toString(), original.getValue().toString(), record.toString()});
               }

               record.set(resultFieldPath, this.processField(record, original.getValueAsByteArray()));
            }
         }

         batchMaker.addRecord(record);
      } catch (OnRecordErrorException var8) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var8.getErrorCode(), var8.getParams()));
      }

   }

   protected abstract Field processField(Record var1, byte[] var2) throws OnRecordErrorException;
}
