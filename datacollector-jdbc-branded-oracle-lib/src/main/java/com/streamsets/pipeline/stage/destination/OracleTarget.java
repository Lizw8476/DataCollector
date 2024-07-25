package com.streamsets.pipeline.stage.destination;

import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.jdbc.DuplicateKeyAction;
import com.streamsets.pipeline.lib.jdbc.RecordReaderWriterType;
import com.streamsets.pipeline.lib.jdbc.SchemaAndTable;
import com.streamsets.pipeline.lib.operation.ChangeLogFormat;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.stage.config.OracleHikariPoolConfigBean;
import com.streamsets.pipeline.stage.destination.definitions.JdbcTableDefStore;
import com.streamsets.pipeline.stage.destination.definitions.OracleDataConfig;
import com.streamsets.pipeline.stage.destination.definitions.OracleDriftGenerator;
import com.streamsets.pipeline.stage.destination.definitions.OracleOperationType;
import com.streamsets.pipeline.stage.destination.jdbc.JdbcTarget;
import com.streamsets.stage.config.ColumnsNormalizer;
import com.streamsets.stage.config.definitions.CacheTableDefStore;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.CdcRecordConsolidator;
import com.streamsets.stage.config.utils.DriftDetector;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OracleTarget extends JdbcTarget {
   private static final Logger LOG = LoggerFactory.getLogger(OracleTarget.class);
   private DriftDetector.Builder driftDetectorBuilder;
   private ColumnsNormalizer columnsNormalizer;
   private CdcRecordConsolidator cdcRecordConsolidator;
   private final String serviceName;
   private final OracleDataConfig dataConfig;

   public OracleTarget(String schemaNameTemplate, String tableNameTemplate, List customMappings, boolean caseSensitive, boolean rollbackOnError, boolean useMultiRowOp, int maxPrepStmtParameters, ChangeLogFormat changeLogFormat, OracleOperationType defaultOperation, UnsupportedOperationAction unsupportedAction, OracleHikariPoolConfigBean hikariConfigBean, List customDataSqlStateCodes, RecordReaderWriterType recordReaderWriterType) {
      super(schemaNameTemplate, tableNameTemplate, customMappings, caseSensitive, rollbackOnError, useMultiRowOp, maxPrepStmtParameters, changeLogFormat, defaultOperation.getCode(), unsupportedAction, null, hikariConfigBean, customDataSqlStateCodes, recordReaderWriterType);
      this.serviceName = hikariConfigBean.getServiceName();
      this.dataConfig = hikariConfigBean.getDataConfig();
      this.tableAutoCreate = this.dataConfig.isTableAutoCreate();
   }

   public List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.driftDetectorBuilder = this.dataConfig.isDataDriftEnabled() ? DriftDetector.builder().setContext((Target.Context)this.getContext()).setDataConfigs(this.dataConfig).setDriftGenerator(new OracleDriftGenerator(this.errorRecordHandler)) : null;
         this.columnsNormalizer = ColumnsNormalizer.builder().setDataConfigs(this.dataConfig).build();
         this.cdcRecordConsolidator = this.dataConfig.isCdcData() ? CdcRecordConsolidator.builder().setContext((Target.Context)this.getContext()).setDataConfigs(this.dataConfig).build() : null;
      }

      if (issues.isEmpty()) {
         issues.addAll(this.dataConfig.getPKInformation(this.getContext(), this.dataSource));
      }

      return issues;
   }

   protected List processBatch(Iterator recordIterator, DriftDetector.Builder driftDetectorBuilder, SchemaAndTable schemaAndTable) throws StageException {
      List records = new ArrayList();

      while(recordIterator.hasNext()) {
         Record record = (Record)recordIterator.next();
         ((List)records).add(record);
      }

      TableDefStore tableDefStore = this.dataConfig.isDataDriftEnabled() ? new CacheTableDefStore(JdbcTableDefStore.builder().setDataSource(this.dataSource).setDatabase(this.serviceName).setSchema(schemaAndTable.getSchemaName()).setAutoCreate(this.dataConfig.isTableAutoCreate()).setDataDriftEnabled(this.dataConfig.isDataDriftEnabled()).setUpperCaseSchema(this.dataConfig.isUpperCaseSchema()).build()) : null;
      this.columnsNormalizer.normalize((List)records);
      TableDef tableDef = tableDefStore.get(schemaAndTable.getTableName());
      if (this.cdcRecordConsolidator != null || driftDetectorBuilder != null) {
         this.columnsNormalizer.normalizeJdbcHeaderMetadata((List)records, tableDef.getName());
      }

      if (this.cdcRecordConsolidator != null) {
         LOG.debug("Consolidating CDC records");
         records = this.cdcRecordConsolidator.consolidate((List)records, tableDef.getName());
      }

      if (driftDetectorBuilder != null) {
         LOG.debug("Detecting drift in the schema");
         DriftDetector driftDetector = driftDetectorBuilder.build(tableDef);
         DriftDetector.DriftResult result = driftDetector.process((List)records);
         if (!result.getNewColumns().isEmpty()) {
            LOG.debug("Adding new columns to the destination");
            tableDefStore.queryDriftChanges(tableDef, result);
         }

         records = result.getRecords();
      }

      return (List)records;
   }

   private SchemaAndTable getSchemaAndTable(String schemaName, String tableName) {
      return new SchemaAndTable(schemaName, this.dataConfig.isUpperCaseSchema() ? tableName.toUpperCase() : tableName);
   }

   public void write(Batch batch) throws StageException {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      } else {
         Iterator recordIterator;
         if (!this.dynamicSchemaName && !this.dynamicTableName) {
            SchemaAndTable key;
            if (this.dataConfig.isDataDriftEnabled()) {
               key = this.getSchemaAndTable(this.schemaNameTemplate, this.tableNameTemplate);
               recordIterator = this.processBatch(batch.getRecords(), this.driftDetectorBuilder, key).iterator();
               this.jdbcUtil.write(recordIterator, key, this.recordWriters, this.errorRecordHandler, false);
            } else {
               key = this.getSchemaAndTable(this.schemaNameTemplate, this.tableNameTemplate);
               this.jdbcUtil.write(batch.getRecords(), key, this.recordWriters, this.errorRecordHandler, false);
            }
         } else {
            Multimap partitions = this.schemaTableClassifier.classify(batch);

            SchemaAndTable key;
            for(Iterator var4 = partitions.keySet().iterator(); var4.hasNext(); this.jdbcUtil.write(recordIterator, key, this.recordWriters, this.errorRecordHandler, false)) {
               key = (SchemaAndTable)var4.next();
               recordIterator = partitions.get(key).iterator();
               key = this.getSchemaAndTable(key.getSchemaName(), key.getTableName());
               if (this.dataConfig.isDataDriftEnabled()) {
                  recordIterator = this.processBatch(recordIterator, this.driftDetectorBuilder, key).iterator();
               }
            }
         }

      }
   }
}
