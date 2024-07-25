package com.streamsets.datacollector.runner;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RequiredFieldsPredicate implements FilterRecordBatch.Predicate {
   private final List requiredFields;
   private final List missingFields;

   public RequiredFieldsPredicate(List requiredFields) {
      this.requiredFields = requiredFields;
      this.missingFields = new ArrayList();
   }

   public boolean evaluate(Record record) {
      boolean eval = true;
      if (this.requiredFields != null && !this.requiredFields.isEmpty()) {
         this.missingFields.clear();
         Iterator var3 = this.requiredFields.iterator();

         while(var3.hasNext()) {
            String field = (String)var3.next();
            if (!record.has(field)) {
               this.missingFields.add(field);
            }
         }

         eval = this.missingFields.isEmpty();
      }

      return eval;
   }

   public ErrorMessage getRejectedMessage() {
      Preconditions.checkState(!this.missingFields.isEmpty(), "Called for record that passed the predicate check");
      return new ErrorMessage(ContainerError.CONTAINER_0050, new Object[]{this.missingFields});
   }
}
