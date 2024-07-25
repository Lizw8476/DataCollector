package com.streamsets.pipeline.stage.teradata.destination.utils;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.teradata.destination.Errors;
import com.streamsets.pipeline.stage.teradata.destination.TeradataDestinationConfig;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.EntityValidator;
import com.streamsets.stage.config.utils.TableSplitter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class TeradataTableSplitter implements TableSplitter {
   private final ELEval tableEval;
   private final Target.Context context;
   private final TeradataDestinationConfig teradataDestinationConfig;
   private final TableDefStore tableDefStore;
   private final ErrorRecordHandler errorRecordHandler;

   public static Builder builder() {
      return new Builder();
   }

   private TeradataTableSplitter(Target.Context context, TeradataDestinationConfig teradataDestinationConfig, TableDefStore tableDefStore, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.teradataDestinationConfig = teradataDestinationConfig;
      this.tableEval = context.createELEval("table");
      this.tableDefStore = tableDefStore;
      this.errorRecordHandler = errorRecordHandler;
   }

   public Map split(List records) {
      Map subBatches = new HashMap();
      Iterator var3 = records.iterator();

      while(var3.hasNext()) {
         Record record = (Record)var3.next();
         ELVars elVars = this.context.createELVars();
         RecordEL.setRecordInContext(elVars, record);
         String tableName = null;

         try {
            tableName = (String)this.tableEval.eval(elVars, this.teradataDestinationConfig.getNormalizedTableName(), String.class);
            if (EntityValidator.validate(tableName)) {
               TableDef tableDef = this.tableDefStore.get(tableName);
               if (!this.teradataDestinationConfig.isTableAutoCreate() && !tableDef.exists()) {
                  this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.TERADATA_15, new Object[]{tableName}));
               } else {
                  List recordsForTableDef = (List)subBatches.computeIfAbsent(tableDef, (key) -> {
                     return new ArrayList(records.size());
                  });
                  recordsForTableDef.add(record);
               }
            } else {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.TERADATA_14, new Object[]{tableName}));
            }
         } catch (ELEvalException var9) {
            this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.TERADATA_16, new Object[]{this.teradataDestinationConfig.getNormalizedTableName()}));
         } catch (StageException var10) {
            this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.TERADATA_17, new Object[]{tableName}));
         }
      }

      return subBatches;
   }

   // $FF: synthetic method
   TeradataTableSplitter(Target.Context x0, TeradataDestinationConfig x1, TableDefStore x2, ErrorRecordHandler x3, Object x4) {
      this(x0, x1, x2, x3);
   }

   public static class Builder {
      private Target.Context context;
      private TeradataDestinationConfig teradataConfigs;
      private TableDefStore tableDefStore;
      private ErrorRecordHandler errorRecordHandler;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setTeradataConfigs(TeradataDestinationConfig teradataConfigs) {
         this.teradataConfigs = teradataConfigs;
         return this;
      }

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public TeradataTableSplitter build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.teradataConfigs != null, "delta lake config cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "Table Definition Store cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "Error Record Handler cannot be NULL");
         return new TeradataTableSplitter(this.context, this.teradataConfigs, this.tableDefStore, this.errorRecordHandler);
      }
   }
}
