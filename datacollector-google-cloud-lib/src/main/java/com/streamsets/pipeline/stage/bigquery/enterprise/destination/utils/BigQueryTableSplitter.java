package com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.BigQueryConfig;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.EntityValidator;
import com.streamsets.stage.config.utils.TableSplitter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class BigQueryTableSplitter implements TableSplitter {
   private static final String TABLE_NAME_REGEX = "^(\".{1,256}\")$|^([A-Za-z_0-9][A-Za-z0-9_$]{0,255})$|^([A-Za-z_][A-Za-z0-9_$]{0,255})(\\.([A-Za-z_][A-Za-z0-9_$]{0,255})){0,2}$";
   public static final Pattern TABLE_NAME_PATTERN = Pattern.compile("^(\".{1,256}\")$|^([A-Za-z_0-9][A-Za-z0-9_$]{0,255})$|^([A-Za-z_][A-Za-z0-9_$]{0,255})(\\.([A-Za-z_][A-Za-z0-9_$]{0,255})){0,2}$");
   private final ELEval tableEval;
   private final ELEval datasetEval;
   private final Target.Context context;
   private final BigQueryConfig bigQueryConfig;
   private final TableDefStore tableDefStore;

   public static Builder builder() {
      return new Builder();
   }

   private BigQueryTableSplitter(Target.Context context, BigQueryConfig bigQueryConfig, TableDefStore tableDefStore) {
      this.context = context;
      this.bigQueryConfig = bigQueryConfig;
      this.datasetEval = context.createELEval("datasetName");
      this.tableEval = context.createELEval("tableName");
      this.tableDefStore = tableDefStore;
   }

   public Map split(List records) {
      Map subBatches = new HashMap();
      Iterator var3 = records.iterator();

      while(var3.hasNext()) {
         Record record = (Record)var3.next();
         ELVars elVars = this.context.createELVars();
         RecordEL.setRecordInContext(elVars, record);
         String tableReference = null;

         try {
            String datasetName = (String)this.datasetEval.eval(elVars, this.bigQueryConfig.getNormalizedDatasetName(), String.class);
            String tableName = (String)this.tableEval.eval(elVars, this.bigQueryConfig.getNormalizedTableName(), String.class);
            if (EntityValidator.validate(tableName, TABLE_NAME_PATTERN) && EntityValidator.validate(datasetName, TABLE_NAME_PATTERN)) {
               tableReference = datasetName + "." + tableName;
               TableDef tableDef = this.tableDefStore.get(tableReference);
               if (!this.bigQueryConfig.isTableAutoCreate() && !tableDef.exists()) {
                  this.context.toError(record, Errors.GOOGLE_BIGQUERY_15, new Object[]{tableReference});
               } else {
                  List recordsForTableDef = (List)subBatches.computeIfAbsent(tableDef, (key) -> {
                     return new ArrayList(records.size());
                  });
                  recordsForTableDef.add(record);
               }
            } else {
               this.context.toError(record, Errors.GOOGLE_BIGQUERY_14, new Object[]{tableName});
            }
         } catch (ELEvalException var11) {
            this.context.toError(record, Errors.GOOGLE_BIGQUERY_16, new Object[]{this.bigQueryConfig.getNormalizedTableReference()});
         } catch (StageException var12) {
            this.context.toError(record, Errors.GOOGLE_BIGQUERY_17, new Object[]{tableReference});
         }
      }

      return subBatches;
   }

   // $FF: synthetic method
   BigQueryTableSplitter(Target.Context x0, BigQueryConfig x1, TableDefStore x2, Object x3) {
      this(x0, x1, x2);
   }

   public static class Builder {
      private Target.Context context;
      private BigQueryConfig bigQueryConfig;
      private TableDefStore tableDefStore;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setGoogleBigQueryConfigs(BigQueryConfig bigQueryConfig) {
         this.bigQueryConfig = bigQueryConfig;
         return this;
      }

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public BigQueryTableSplitter build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.bigQueryConfig != null, "bigQueryConfig cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "tableDefStore cannot be NULL");
         return new BigQueryTableSplitter(this.context, this.bigQueryConfig, this.tableDefStore);
      }
   }
}
