package com.streamsets.pipeline.stage.destination.toerror;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.RecordTarget;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

public class ToErrorTarget extends RecordTarget {
   private final boolean stopPipelineOnError;
   private final String errorMessage;
   private ELVars errorMessageVars;
   private ELEval errorMessageEval;

   public ToErrorTarget(boolean stopPipelineOnError, String errorMessage) {
      this.stopPipelineOnError = stopPipelineOnError;
      this.errorMessage = errorMessage;
   }

   protected List init() {
      List issues = super.init();
      this.errorMessageVars = ((Target.Context)this.getContext()).createELVars();
      this.errorMessageEval = ((Target.Context)this.getContext()).createELEval("errorMessage");
      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();
      if (it.hasNext()) {
         while(it.hasNext()) {
            this.write((Record)it.next());
         }
      }

   }

   protected void write(Record record) {
      ((Target.Context)this.getContext()).toError(record, Errors.TOERROR_00, new Object[0]);
      if (this.stopPipelineOnError) {
         throw new OnRecordErrorException(Errors.TOERROR_01, new Object[]{this.getResolvedErrorMessage(this.errorMessage, record)});
      }
   }

   public String getResolvedErrorMessage(String errorMessage, Record record) throws ELEvalException {
      RecordEL.setRecordInContext(this.errorMessageVars, record);
      TimeEL.setCalendarInContext(this.errorMessageVars, Calendar.getInstance());
      TimeNowEL.setTimeNowInContext(this.errorMessageVars, new Date());
      return (String)this.errorMessageEval.eval(this.errorMessageVars, errorMessage, String.class);
   }
}
