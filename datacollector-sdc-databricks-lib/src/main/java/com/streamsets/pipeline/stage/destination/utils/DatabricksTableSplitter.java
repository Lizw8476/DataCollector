package com.streamsets.pipeline.stage.destination.utils;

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
import com.streamsets.pipeline.stage.destination.DatabricksDeltaLakeDestinationConfig;
import com.streamsets.pipeline.stage.destination.DatabricksErrors;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatabricksTableSplitter implements TableSplitter {
   private static final Logger LOG = LoggerFactory.getLogger(DatabricksTableSplitter.class);
   private final ELEval tableEval;
   private final Target.Context context;
   private final DatabricksDeltaLakeDestinationConfig databricksDeltaLakeDestinationConfig;
   private final TableDefStore tableDefStore;
   private final ErrorRecordHandler errorRecordHandler;

   public static Builder builder() {
      return new Builder();
   }

   private DatabricksTableSplitter(Target.Context context, DatabricksDeltaLakeDestinationConfig databricksDeltaLakeDestinationConfig, TableDefStore tableDefStore, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.databricksDeltaLakeDestinationConfig = databricksDeltaLakeDestinationConfig;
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
            tableName = (String)this.tableEval.eval(elVars, this.databricksDeltaLakeDestinationConfig.getNormalizedTableName(), String.class);
            if (this.databricksDeltaLakeDestinationConfig.isUnityCatalogLocation() && !UnityCatalogUtils.isUnityCatalogValidTableName(tableName)) {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(DatabricksErrors.DELTA_LAKE_46, new Object[]{tableName}));
            } else if (EntityValidator.validate(tableName)) {
               TableDef tableDef = this.tableDefStore.get(tableName);
               if (!this.databricksDeltaLakeDestinationConfig.isTableAutoCreate() && !tableDef.exists()) {
                  this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(DatabricksErrors.DELTA_LAKE_15, new Object[]{tableName}));
               } else {
                  List recordsForTableDef = (List)subBatches.computeIfAbsent(tableDef, (key) -> {
                     return new ArrayList(records.size());
                  });
                  recordsForTableDef.add(record);
               }
            } else {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(DatabricksErrors.DELTA_LAKE_14, new Object[]{tableName}));
            }
         } catch (ELEvalException var9) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
            LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_16, var9, new Object[]{this.databricksDeltaLakeDestinationConfig.getNormalizedTableName(), errorInformation}));
            this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(DatabricksErrors.DELTA_LAKE_16, new Object[]{this.databricksDeltaLakeDestinationConfig.getNormalizedTableName(), errorInformation}));
         } catch (StageException var10) {
            this.errorRecordHandler.onError(Collections.singletonList(record), var10);
         }
      }

      return subBatches;
   }

   // $FF: synthetic method
   DatabricksTableSplitter(Target.Context x0, DatabricksDeltaLakeDestinationConfig x1, TableDefStore x2, ErrorRecordHandler x3, Object x4) {
      this(x0, x1, x2, x3);
   }

   public static class Builder {
      private Target.Context context;
      private DatabricksDeltaLakeDestinationConfig deltaLakeDestinationConfig;
      private TableDefStore tableDefStore;
      private ErrorRecordHandler errorRecordHandler;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDatabricksDeltaLakeConfigs(DatabricksDeltaLakeDestinationConfig deltaLakeDestinationConfig) {
         this.deltaLakeDestinationConfig = deltaLakeDestinationConfig;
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

      public DatabricksTableSplitter build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.deltaLakeDestinationConfig != null, "delta lake config cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "Table Definition Store cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "Error Record Handler cannot be NULL");
         return new DatabricksTableSplitter(this.context, this.deltaLakeDestinationConfig, this.tableDefStore, this.errorRecordHandler);
      }
   }
}
