package com.streamsets.datacollector.runner;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.el.RuntimeEL;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.StringEL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.lang3.StringUtils;

public class PreconditionsPredicate implements FilterRecordBatch.Predicate {
   private final List preconditions;
   private final ELVars elVars;
   private final ELEval elEval;
   private List failedPreconditions;
   private Exception exception;

   public PreconditionsPredicate(Stage.Context context, List preconditions) {
      this.preconditions = preconditions;
      this.failedPreconditions = new ArrayList();
      this.elVars = context.createELVars();
      this.elEval = context.createELEval("stageRecordPreconditions", new Class[]{RecordEL.class, StringEL.class, RuntimeEL.class});
   }

   public boolean evaluate(Record record) {
      this.exception = null;
      this.failedPreconditions.clear();
      if (this.preconditions != null && !this.preconditions.isEmpty()) {
         RecordEL.setRecordInContext(this.elVars, record);
         Iterator var2 = this.preconditions.iterator();

         while(var2.hasNext()) {
            String precondition = (String)var2.next();

            try {
               if (!(Boolean)this.elEval.eval(this.elVars, precondition, Boolean.class)) {
                  this.failedPreconditions.add(precondition);
               }
            } catch (ELEvalException var5) {
               this.exception = var5;
               this.failedPreconditions.add(precondition);
            }
         }
      }

      return this.failedPreconditions.isEmpty();
   }

   public ErrorMessage getRejectedMessage() {
      Preconditions.checkState(!this.failedPreconditions.isEmpty(), "Called for record that passed all preconditions");
      String failures = StringUtils.join(this.failedPreconditions, ",");
      return this.exception == null ? new ErrorMessage(ContainerError.CONTAINER_0051, new Object[]{failures, ","}) : new ErrorMessage(ContainerError.CONTAINER_0052, new Object[]{failures, this.exception});
   }
}
