package com.streamsets.pipeline.stage.destination.snowflake.utils;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeTargetConfigs;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import com.streamsets.stage.config.utils.TableSplitter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeTableSplitter implements TableSplitter {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeTableSplitter.class);
   private final ELEval tableEval;
   private final Target.Context context;
   private final SnowflakeTargetConfigs snowflakeConfigs;
   private final TableDefStore tableDefStore;
   private final boolean isUpperCaseSchema;
   private final ErrorRecordHandler errorRecordHandler;

   public static Builder builder() {
      return new Builder();
   }

   private SnowflakeTableSplitter(Target.Context context, SnowflakeTargetConfigs snowflakeConfigs, TableDefStore tableDefStore, boolean isUpperCaseSchema, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.snowflakeConfigs = snowflakeConfigs;
      this.tableEval = context.createELEval("table");
      this.tableDefStore = tableDefStore;
      this.isUpperCaseSchema = isUpperCaseSchema;
      this.errorRecordHandler = errorRecordHandler;
   }

   public Map split(List records) throws StageException {
      Map subBatches = new HashMap();
      Iterator var3 = records.iterator();

      while(var3.hasNext()) {
         Record record = (Record)var3.next();
         ELVars elVars = this.context.createELVars();
         RecordEL.setRecordInContext(elVars, record);
         String tableName = null;

         try {
            tableName = (String)this.tableEval.eval(elVars, this.snowflakeConfigs.getTableName(), String.class);
            if (TableUtils.isTableNameValid(tableName, TableUtils.TABLE_NAME_PATTERN)) {
               tableName = SqlSchemaUtils.getEntityName(tableName, this.isUpperCaseSchema);
               TableDef tableDef = this.tableDefStore.get(tableName);
               if (!this.snowflakeConfigs.isTableAutoCreate() && !tableDef.exists()) {
                  this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.SNOWFLAKE_52, new Object[]{tableName}));
               } else {
                  List recordsForTableDef = (List)subBatches.computeIfAbsent(tableDef, (key) -> {
                     return new ArrayList(records.size());
                  });
                  recordsForTableDef.add(record);
               }
            } else {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.SNOWFLAKE_51, new Object[]{tableName}));
            }
         } catch (ELEvalException var9) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_60, var9, new Object[]{this.snowflakeConfigs.getTableName(), errorInformation}));
            this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.SNOWFLAKE_60, new Object[]{this.snowflakeConfigs.getTableName(), errorInformation}));
         } catch (StageException var10) {
            this.errorRecordHandler.onError(Collections.singletonList(record), var10);
         }
      }

      return subBatches;
   }

   // $FF: synthetic method
   SnowflakeTableSplitter(Target.Context x0, SnowflakeTargetConfigs x1, TableDefStore x2, boolean x3, ErrorRecordHandler x4, Object x5) {
      this(x0, x1, x2, x3, x4);
   }

   public static class Builder {
      private Target.Context context;
      private SnowflakeTargetConfigs snowflakeConfigs;
      private TableDefStore tableDefStore;
      private boolean isUpperCaseSchema;
      private ErrorRecordHandler errorRecordHandler;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setSnowflakeTargetConfigs(SnowflakeTargetConfigs snowflakeConfigs) {
         this.snowflakeConfigs = snowflakeConfigs;
         return this;
      }

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public Builder setIsUpperCaseSchema(boolean isUpperCaseSchema) {
         this.isUpperCaseSchema = isUpperCaseSchema;
         return this;
      }

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public SnowflakeTableSplitter build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.snowflakeConfigs != null, "snowflake config cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "Table Definition Store cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "errorRecordHandler cannot be NULL");
         return new SnowflakeTableSplitter(this.context, this.snowflakeConfigs, this.tableDefStore, this.isUpperCaseSchema, this.errorRecordHandler);
      }
   }
}
