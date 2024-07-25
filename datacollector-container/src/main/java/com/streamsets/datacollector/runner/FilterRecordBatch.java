package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.OnRecordError;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.Errors;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

public class FilterRecordBatch implements Batch {
   private final Batch batch;
   private final Predicate[] predicates;
   private final DefaultErrorRecordHandler errorHandler;
   private List filteredRecords;

   public FilterRecordBatch(Batch batch, Predicate[] predicates, Stage.Context context) {
      this.batch = batch;
      this.predicates = predicates;
      this.errorHandler = new DefaultErrorRecordHandler((OnRecordError)Optional.ofNullable(context.getOnErrorRecord()).orElse(OnRecordError.TO_ERROR), context, (ToErrorContext)context);
   }

   public String getSourceEntity() {
      return this.batch.getSourceEntity();
   }

   public String getSourceOffset() {
      return this.batch.getSourceOffset();
   }

   public Iterator getRecords() {
      this.filterRecords();
      return this.filteredRecords.iterator();
   }

   public int getSize() {
      this.filterRecords();
      return this.filteredRecords.size();
   }

   private void filterRecords() {
      if (this.filteredRecords == null) {
         this.filteredRecords = new LinkedList();
         Iterator it = this.batch.getRecords();

         while(it.hasNext()) {
            boolean passed = true;
            ErrorMessage rejectedMessage = null;
            Record record = (Record)it.next();
            Predicate[] var5 = this.predicates;
            int var6 = var5.length;

            for(int var7 = 0; var7 < var6; ++var7) {
               Predicate predicate = var5[var7];
               passed = predicate.evaluate(record);
               if (!passed) {
                  rejectedMessage = predicate.getRejectedMessage();
                  this.errorHandler.onError(new OnRecordErrorException(record, Errors.COMMON_0001, new Object[]{rejectedMessage.toString()}));
                  break;
               }
            }

            if (passed) {
               this.filteredRecords.add(record);
            }
         }
      }

   }

   public interface Predicate {
      boolean evaluate(Record var1);

      ErrorMessage getRejectedMessage();
   }

   public interface Sink {
      void add(Record var1, ErrorMessage var2);
   }
}
