package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.jdbc.multithread.TableRuntimeContext;
import java.util.Calendar;
import java.util.Date;

public final class TableJdbcELEvalContext {
   private final ELVars elVars;
   private final Stage.Context context;

   public TableJdbcELEvalContext(Stage.Context context, ELVars elVars) {
      this.context = context;
      this.elVars = elVars;
   }

   public void setCalendar(Calendar calendar) {
      TimeEL.setCalendarInContext(this.elVars, calendar);
   }

   public void setTime(Date date) {
      TimeNowEL.setTimeNowInContext(this.elVars, date);
   }

   public void setTableContext(TableRuntimeContext tableContext) {
      OffsetColumnEL.setTableInContext(this.elVars, tableContext);
   }

   public String evaluateAsString(String name, String expression) throws ELEvalException {
      return (String)this.createELEval(name).eval(this.elVars, expression, String.class);
   }

   private ELEval createELEval(String name) {
      return this.context.createELEval(name);
   }
}
