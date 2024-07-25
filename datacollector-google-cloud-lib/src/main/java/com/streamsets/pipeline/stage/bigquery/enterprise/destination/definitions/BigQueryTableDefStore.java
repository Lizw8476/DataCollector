package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.google.cloud.bigquery.Field;
import com.google.cloud.bigquery.Table;
import com.google.cloud.bigquery.Field.Mode;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryApiHelper;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryTablePartition;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DriftDetector;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigQueryTableDefStore implements TableDefStore {
   private static final Logger LOG = LoggerFactory.getLogger(BigQueryTableDefStore.class);
   private final BigQueryApiHelper bigQueryApiHelper;
   private final String database;
   private final boolean upperCaseSchema;
   private final boolean isTableAutoCreate;
   private final boolean isDatasetAutoCreate;
   private final boolean driftEnabled;
   private final Map partitionsMap;

   public static Builder builder() {
      return new Builder();
   }

   public BigQueryTableDefStore(BigQueryApiHelper bigQueryApiHelper, String database, boolean isTableAutoCreate, boolean isDatasetAutoCreate, boolean driftEnabled, boolean upperCaseSchema, Map partitionsMap) {
      this.bigQueryApiHelper = bigQueryApiHelper;
      this.database = BigQueryApiHelper.getEntityName(database, upperCaseSchema);
      this.isTableAutoCreate = isTableAutoCreate;
      this.isDatasetAutoCreate = isDatasetAutoCreate;
      this.driftEnabled = driftEnabled;
      this.upperCaseSchema = upperCaseSchema;
      this.partitionsMap = partitionsMap;
   }

   public BigQueryApiHelper getBigQueryApiHelper() {
      return this.bigQueryApiHelper;
   }

   public boolean upperCaseSchema() {
      return this.upperCaseSchema;
   }

   public String getDatabase() {
      return this.database;
   }

   public String getSchema() {
      return "";
   }

   public TableDef get(String tableReference) throws StageException {
      String datasetEntity = BigQueryApiHelper.getEntityName(tableReference.split("\\.")[0], this.upperCaseSchema);
      String tableEntity = BigQueryApiHelper.getEntityName(tableReference.split("\\.")[1], this.upperCaseSchema);
      List columns = new ArrayList();
      Table table = this.getBigQueryApiHelper().getBigQueryTable(datasetEntity, tableEntity);
      if (table != null) {
         table.getDefinition().getSchema().getFields().forEach((f) -> {
            columns.add(this.generateColumnDef(f));
         });
         return (new TableDefImpl()).setPartition(this.partitionsMap.containsKey(tableReference) ? (BigQueryTablePartition)this.partitionsMap.get(tableReference) : (BigQueryTablePartition)this.partitionsMap.get("streamsets_default_partition_column_for_EL_tables")).setDatabase(this.getDatabase()).setSchema(datasetEntity).setName(tableEntity).setUpperCaseSchema(this.upperCaseSchema).setColumns(columns).setExists(!columns.isEmpty());
      } else if (this.isTableAutoCreate) {
         return (new TableDefImpl()).setPartition(this.partitionsMap.containsKey(tableReference) ? (BigQueryTablePartition)this.partitionsMap.get(tableReference) : (BigQueryTablePartition)this.partitionsMap.get("streamsets_default_partition_column_for_EL_tables")).setDatabase(this.getDatabase()).setSchema(datasetEntity).setName(tableEntity).setUpperCaseSchema(this.upperCaseSchema).setColumns(Collections.emptyList()).setExists(false);
      } else {
         throw new StageException(Errors.GOOGLE_BIGQUERY_15, new Object[]{tableEntity});
      }
   }

   private ColumnDef generateColumnDef(Field field) {
      ColumnDefImpl column = (ColumnDefImpl)(new ColumnDefImpl()).setModeAsFieldMode(field.getMode() == null ? Mode.NULLABLE : field.getMode()).setName(field.getName());
      String type = field.getType().toString();
      ColumnType columnType = BigQueryColumnType.parse(StringUtils.upperCase(type));
      if (columnType == null) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_13, new Object[]{column.getName(), type});
      } else {
         column.setType(columnType);
         column.setTypeAsString(type);
         if (field.getSubFields() != null && !field.getSubFields().isEmpty()) {
            field.getSubFields().forEach((f) -> {
               column.addNestedFields(this.generateColumnDef(f));
            });
         }

         return column;
      }
   }

   public TableDef queryDriftChanges(TableDef tableDef, DriftDetector.DriftResult result) throws StageException {
      String tableReference = tableDef.getSchema() + "." + tableDef.getName();
      String tableEntity = BigQueryApiHelper.getEntityName(tableDef.getName(), this.upperCaseSchema);
      String datasetEntity = BigQueryApiHelper.getEntityName(tableDef.getSchema(), this.upperCaseSchema);
      if (!result.getNewColumns().isEmpty()) {
         List columnDefs = result.getNewColumns();
         LOG.debug("Table '{}.{}.{}', with columns {}", new Object[]{this.getDatabase(), this.getSchema(), tableEntity, columnDefs});
         boolean isTableCreated = false;
         if (this.isTableAutoCreate && !tableDef.exists()) {
            if (this.isDatasetAutoCreate) {
               this.executeCreateDataset(datasetEntity);
            }

            isTableCreated = this.executeCreateTable(tableDef, columnDefs);
            tableDef.setExists(true);
         }

         if (!isTableCreated && this.driftEnabled) {
            List updatedColumnDefs = new ArrayList(tableDef.getColumns());
            Set<String> currentColumns = ImmutableSet.copyOf(tableDef.getColumnNames());
            Iterator var10 = columnDefs.iterator();

            while(var10.hasNext()) {
               ColumnDef columnDef = (ColumnDef)var10.next();
               String var10001 = columnDef.getName();
               Objects.requireNonNull(var10001);
               if (currentColumns.stream().noneMatch(var10001::equalsIgnoreCase)) {
                  LOG.debug("Table '{}.{}' will add {} column using BigQuery Client", new Object[]{tableDef.getSchema(), tableDef.getName(), columnDef.getName()});
                  ColumnMode currentMode = ((ColumnDefImpl)columnDef).getMode();
                  updatedColumnDefs.add(((ColumnDefImpl)columnDef).setMode(currentMode == ColumnMode.REQUIRED ? ColumnMode.NULLABLE : currentMode));
               }
            }

            this.executeAddColumns(tableDef, updatedColumnDefs);
         }
      }

      return this.get(tableReference);
   }

   private void executeCreateDataset(String datasetEntity) {
      if (this.getBigQueryApiHelper().getBigQueryDataset(datasetEntity) == null) {
         LOG.info("Creating dataset {} using BigQuery Client", datasetEntity);
         this.getBigQueryApiHelper().createBigQueryDataset(datasetEntity);
         LOG.debug("Dataset '{}' auto created", datasetEntity);
      } else {
         LOG.debug("Dataset '{}' already existed, not creating", datasetEntity);
      }

   }

   private boolean executeCreateTable(TableDef tableDef, List columnDefs) {
      boolean isTableCreated = false;
      if (this.getBigQueryApiHelper().getBigQueryTable(tableDef.getSchema(), tableDef.getName()) == null) {
         tableDef.setColumns(columnDefs);
         LOG.info("Creating table {}.{} using BigQuery Client", tableDef.getSchema(), tableDef.getName());
         this.getBigQueryApiHelper().createBigQueryTable(tableDef);
         LOG.debug("Table '{}.{}' auto created", tableDef.getSchema(), tableDef.getName());
         isTableCreated = true;
      } else {
         LOG.debug("Table '{}.{}' already existed, not creating", tableDef.getSchema(), tableDef.getName());
      }

      return isTableCreated;
   }

   private void executeAddColumns(TableDef tableDef, List updatedColumnDefs) {
      this.getBigQueryApiHelper().alterBigQueryTableSchema(tableDef, updatedColumnDefs);
   }

   public static class Builder {
      private BigQueryApiHelper bigQueryApiHelper;
      private String database;
      private boolean isTableAutoCreate;
      private boolean isDatasetAutoCreate;
      private boolean driftEnabled;
      private boolean upperCaseSchema;
      private Map partitionsMap;

      public Builder setBigQueryApiHelper(BigQueryApiHelper bigQueryApiHelper) {
         this.bigQueryApiHelper = bigQueryApiHelper;
         return this;
      }

      public Builder setDatabase(String database) {
         this.database = database;
         return this;
      }

      public Builder setTableAutoCreate(boolean tableAutoCreate) {
         this.isTableAutoCreate = tableAutoCreate;
         return this;
      }

      public Builder setDatasetAutoCreate(boolean datasetAutoCreate) {
         this.isDatasetAutoCreate = datasetAutoCreate;
         return this;
      }

      public Builder setDataDriftEnabled(boolean driftEnabled) {
         this.driftEnabled = driftEnabled;
         return this;
      }

      public Builder setUpperCaseSchema(boolean upperCaseSchema) {
         this.upperCaseSchema = upperCaseSchema;
         return this;
      }

      public Builder setPartitionConfiguration(Map partitionsMap) {
         this.partitionsMap = partitionsMap;
         return this;
      }

      public BigQueryTableDefStore build() {
         Preconditions.checkState(this.bigQueryApiHelper != null, "bigQueryApiHelper cannot be NULL");
         Preconditions.checkState(this.database != null, "database cannot be NULL");
         Preconditions.checkState(this.partitionsMap != null, "partitionsMap cannot be NULL");
         return new BigQueryTableDefStore(this.bigQueryApiHelper, this.database, this.isTableAutoCreate, this.isDatasetAutoCreate, this.driftEnabled, this.upperCaseSchema, this.partitionsMap);
      }
   }
}
