package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableRuntimeContext;
import java.util.ArrayList;
import java.util.List;

public class OffsetColumnEL {
   public static final String OFFSET_COLUMN_EL_PREFIX = "offset";
   private static final String TABLE_CONTEXT_VAR = "tableContext";

   private static TableContext getTableInContext() {
      return (TableContext)ELEval.getVariablesInScope().getContextVariable("tableContext");
   }

   public static void setTableInContext(ELVars elVars, TableRuntimeContext tableRuntimeInContext) {
      Utils.checkNotNull(elVars, "elVars");
      elVars.addContextVariable("tableContext", tableRuntimeInContext.getSourceTableContext());
   }

   @ElFunction(
      prefix = "offset",
      name = "column",
      description = "Returns the positioned Offset Column for the current table"
   )
   public static String getOffsetColumn(@ElParam("fieldPath") int position) {
      TableContext tableContext = getTableInContext();
      Utils.checkNotNull(tableContext, "No Table in the context");
      List offsetColumns = new ArrayList(tableContext.getOffsetColumns());
      Utils.checkArgument(position >= 0 && position < offsetColumns.size(), Utils.format("Position {} not in the range of offset column list : [0, {}) for table: {}", new Object[]{position, offsetColumns.size(), tableContext.getQualifiedName()}));
      return (String)offsetColumns.get(position);
   }
}
