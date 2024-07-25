package com.streamsets.pipeline.lib.datawarehouse.sql.table.splitter;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.TableDefStore;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datawarehouse.TableConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class TableSplitter {
   private ELEval tableEval;
   private ELEval schemaEval;
   private Target.Context context;
   private TableConfig tableConfig;
   private TableDefStore tableDefStore;
   private ErrorRecordHandler errorRecordHandler;

   public static Builder builder() {
      return new Builder();
   }

   private TableSplitter(Target.Context context, TableConfig tableConfig, TableDefStore tableDefStore, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.tableConfig = tableConfig;
      this.schemaEval = context.createELEval("schema");
      this.tableEval = context.createELEval("destinationTable");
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

         try {
            String schemaName = (String)this.schemaEval.eval(elVars, this.tableConfig.getSchema(), String.class);
            String tableName = (String)this.tableEval.eval(elVars, this.tableConfig.getDestinationTable(), String.class);
            if (TableUtils.isTableNameValid(tableName) && TableUtils.isTableNameValid(schemaName)) {
               String tableReference = SqlSchemaUtils.getTableReference(schemaName, tableName, this.tableConfig.isCaseInsensitive());
               TableDef tableDef = this.tableDefStore.get(tableReference);
               if (!this.tableConfig.isAutoCreateTable() && !tableDef.exists()) {
                  this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_44, new Object[]{tableReference}));
               } else {
                  List recordsForTableDef = (List)subBatches.computeIfAbsent(tableDef, (key) -> {
                     return new ArrayList(records.size());
                  });
                  recordsForTableDef.add(record);
               }
            } else {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_45, new Object[]{this.tableConfig.getDestinationTable()}));
            }
         } catch (ELEvalException var11) {
            this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_46, new Object[]{this.tableConfig.getDestinationTable()}));
         } catch (StageException var12) {
            this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_47, new Object[]{this.tableConfig.getDestinationTable()}));
         }
      }

      return subBatches;
   }

   // $FF: synthetic method
   TableSplitter(Target.Context x0, TableConfig x1, TableDefStore x2, ErrorRecordHandler x3, Object x4) {
      this(x0, x1, x2, x3);
   }

   public static class Builder {
      private Target.Context context;
      private TableConfig tableConfig;
      private TableDefStore tableDefStore;
      private ErrorRecordHandler errorRecordHandler;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setTableConfigs(TableConfig tableConfig) {
         this.tableConfig = tableConfig;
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

      public TableSplitter build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.tableConfig != null, "tableConfigBean conf cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "tableDefStore cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "errorRecordHandler cannot be NULL");
         return new TableSplitter(this.context, this.tableConfig, this.tableDefStore, this.errorRecordHandler);
      }
   }
}
