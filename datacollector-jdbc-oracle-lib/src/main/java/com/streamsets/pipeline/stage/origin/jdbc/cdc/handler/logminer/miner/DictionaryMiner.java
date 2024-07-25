package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventAction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventOrigin;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.OracleCDCOriginEvent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectDictionaryColumnsFiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectDictionaryColumnsUnfiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectDictionaryPrimaryKeyColumnsFiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectDictionaryPrimaryKeyColumnsUnfiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTableColumns;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTablePartitionsFiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTablePartitionsUnfiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTablePrimaryKeyColumns;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTableSubPartitionsFiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTableSubPartitionsUnfiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTablesFiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectTablesUnfiltered;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.description.OracleCDCOriginDatabaseFilterConfigurationBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerContentGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.TableObjectColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.TableObjectPrimaryKeyColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TablePartition;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TablePrimaryKeyColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableSubPartition;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.Miner;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.MinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MiningPhase;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryActionType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryOperationType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.lineage.OracleCDCOriginLineage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginDictionary;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarReport;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class DictionaryMiner extends Miner {
   private final LogMinerHandler handler;

   public DictionaryMiner(OracleCDCOriginRealm realm, LogMinerHandler handler) {
      super(realm);
      this.handler = handler;
   }

   public Optional mine() {
      return this.mineCatalog();
   }

   private Optional mineCatalog() {
      MinedTableEventOrigin origin = ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).isEmpty() ? MinedTableEventOrigin.CATALOG : MinedTableEventOrigin.OFFSET;
      if (origin == MinedTableEventOrigin.CATALOG) {
         this.loadDictionary();
      } else {
         this.importDictionary();
      }

      this.cacheTables();
      this.publishTableLoadedEvents(origin);
      this.publishTablesLineage();
      return Optional.ofNullable(new MinerWork());
   }

   private void importDictionary() {
      this.mineOffset();
   }

   private void loadDictionary() {
      this.mineTables();
      this.mineTablesColumns();
      this.mineTablesPrimaryKeyColumns();
      this.mineTablePartitions();
      this.mineTableSubPartitions();
   }

   private Optional mineOffset() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.TABLES_FROM_OFFSET);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      OracleCDCOriginDictionary offsetDictionary = ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).isPendingLandmarkEmpty() ? ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).getCurrentLandmark().getDictionary() : ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).getPendingLandmark().getDictionary();
      offsetDictionary.getTables().forEach((table) -> {
         TableObject tableObject = new TableObject(table);
         this.registerTable(tableObject);
         table.getColumns().forEach((id, column) -> {
            TableColumn columnObject = new TableColumn(column);
            this.registerColumn(new TableObjectColumn(tableObject, columnObject));
         });
         table.getPrimary().forEach((id, primary) -> {
            TablePrimaryKeyColumn primaryObject = new TablePrimaryKeyColumn(primary);
            this.registerPrimaryKeyColumn(new TableObjectPrimaryKeyColumn(tableObject, primaryObject));
         });
      });
      this.countMinedTables();
      this.countMinedTablesColumns();
      this.countMinedTablesPrimaryKeyColumns();
      return Optional.ofNullable(new MinerWork());
   }

   private Optional mineTables() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.TABLES_FROM_CATALOG);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      if (this.getRealm().getConfiguration().oracle.databaseFilter != null && !this.getRealm().getConfiguration().oracle.databaseFilter.isEmpty()) {
         Iterator var7 = this.getRealm().getConfiguration().oracle.databaseFilter.iterator();

         while(var7.hasNext()) {
            OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var7.next();

            try {
               SelectTablesFiltered selectTablesFiltered = new SelectTablesFiltered(this.getRealm(), SessionScope.OWNER, filter);
               StatementResult resultFilteredTables = selectTablesFiltered.query(this::registerTable);
               if (resultFilteredTables != null) {
                  resultFilteredTables.close();
               }
            } catch (Exception var6) {
               StageException stageException = DataCollectorErrorResolver.getStageException(var6);
               if (stageException != null) {
                  throw stageException;
               }

               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1009, new Object[]{var6});
            }
         }
      } else {
         try {
            SelectTablesUnfiltered selectTablesUnfiltered = new SelectTablesUnfiltered(this.getRealm(), SessionScope.OWNER);
            StatementResult resultUnfilteredTables = selectTablesUnfiltered.query(this::registerTable);
            if (resultUnfilteredTables != null) {
               resultUnfilteredTables.close();
            }
         } catch (Exception var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1006, new Object[]{var5});
         }
      }

      this.countMinedTables();
      return Optional.ofNullable(new MinerWork());
   }

   private void countMinedTables() {
      this.getRealm().getMeasures().getMinedTables().set(this.getRealm().getDatabaseCatalog().getDictionary().size());
   }

   private Optional mineTablesColumns() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.TABLES_AND_COLUMNS_FROM_CATALOG);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      if (this.getRealm().getConfiguration().oracle.databaseFilter != null && !this.getRealm().getConfiguration().oracle.databaseFilter.isEmpty()) {
         Iterator var7 = this.getRealm().getConfiguration().oracle.databaseFilter.iterator();

         while(var7.hasNext()) {
            OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var7.next();

            try {
               SelectDictionaryColumnsFiltered selectDictionaryColumnsFiltered = new SelectDictionaryColumnsFiltered(this.getRealm(), SessionScope.OWNER, filter);
               StatementResult resultFilteredTables = selectDictionaryColumnsFiltered.query(this::registerColumn);
               if (resultFilteredTables != null) {
                  resultFilteredTables.close();
               }
            } catch (Exception var5) {
               StageException stageException = DataCollectorErrorResolver.getStageException(var5);
               if (stageException != null) {
                  throw stageException;
               }

               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1013, new Object[]{var5});
            }
         }
      } else {
         try {
            SelectDictionaryColumnsUnfiltered selectDictionaryColumnsUnfiltered = new SelectDictionaryColumnsUnfiltered(this.getRealm(), SessionScope.OWNER);
            StatementResult resultUnfilteredTableColumns = selectDictionaryColumnsUnfiltered.query(this::registerColumn);
            if (resultUnfilteredTableColumns != null) {
               resultUnfilteredTableColumns.close();
            }
         } catch (Exception var6) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var6);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1012, new Object[]{var6});
         }
      }

      this.countMinedTablesColumns();
      return Optional.ofNullable(new MinerWork());
   }

   private void countMinedColumns() {
      this.getRealm().getMeasures().getMinedColumns().set(0L);
      this.getRealm().getDatabaseCatalog().getDictionary().collection().forEach((index) -> {
         TableObject table = index.getCurrent();
         this.getRealm().getMeasures().getMinedColumns().addAndGet((long)table.getColumns().size());
      });
   }

   private void countMinedTablesColumns() {
      this.getRealm().getMeasures().getMinedColumns().set(0L);
      this.getRealm().getMeasures().getMinedTablesWithColumns().set(0L);
      this.getRealm().getMeasures().getMinedTablesWithoutColumns().set(0L);
      this.getRealm().getDatabaseCatalog().getDictionary().collection().forEach((index) -> {
         TableObject table = index.getCurrent();
         if (table.getColumns() != null && !table.getColumns().isEmpty()) {
            this.getRealm().getMeasures().getMinedTablesWithColumns().incrementAndGet();
            this.getRealm().getMeasures().getMinedColumns().addAndGet((long)table.getColumns().size());
         } else {
            this.getRealm().getMeasures().getMinedTablesWithoutColumns().incrementAndGet();
         }

      });
   }

   private Optional mineTablesPrimaryKeyColumns() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.TABLES_AND_PRIMARY_KEYS_FROM_CATALOG);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      if (this.getRealm().getConfiguration().oracle.databaseFilter != null && !this.getRealm().getConfiguration().oracle.databaseFilter.isEmpty()) {
         Iterator var7 = this.getRealm().getConfiguration().oracle.databaseFilter.iterator();

         while(var7.hasNext()) {
            OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var7.next();

            try {
               SelectDictionaryPrimaryKeyColumnsFiltered selectDictionaryPrimaryKeyColumnsFiltered = new SelectDictionaryPrimaryKeyColumnsFiltered(this.getRealm(), SessionScope.OWNER, filter);
               StatementResult resultFilteredTables = selectDictionaryPrimaryKeyColumnsFiltered.query(this::registerPrimaryKeyColumn);
               if (resultFilteredTables != null) {
                  resultFilteredTables.close();
               }
            } catch (Exception var5) {
               StageException stageException = DataCollectorErrorResolver.getStageException(var5);
               if (stageException != null) {
                  throw stageException;
               }

               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1015, new Object[]{var5});
            }
         }
      } else {
         try {
            SelectDictionaryPrimaryKeyColumnsUnfiltered selectDictionaryPrimaryKeyColumnsUnfiltered = new SelectDictionaryPrimaryKeyColumnsUnfiltered(this.getRealm(), SessionScope.OWNER);
            StatementResult resultUnfilteredTablePrimaryKeyColumns = selectDictionaryPrimaryKeyColumnsUnfiltered.query(this::registerPrimaryKeyColumn);
            if (resultUnfilteredTablePrimaryKeyColumns != null) {
               resultUnfilteredTablePrimaryKeyColumns.close();
            }
         } catch (Exception var6) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var6);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1014, new Object[]{var6});
         }
      }

      this.countMinedTablesPrimaryKeyColumns();
      return Optional.ofNullable(new MinerWork());
   }

   private void countMinedTablesPrimaryKeyColumns() {
      this.getRealm().getMeasures().getMinedTablesWithPrimaryKey().set(0L);
      this.getRealm().getMeasures().getMinedTablesWithoutPrimaryKey().set(0L);
      this.getRealm().getDatabaseCatalog().getDictionary().collection().forEach((index) -> {
         TableObject table = index.getCurrent();
         if (table.getPrimary() != null && !table.getPrimary().isEmpty()) {
            this.getRealm().getMeasures().getMinedTablesWithPrimaryKey().incrementAndGet();
         } else {
            this.getRealm().getMeasures().getMinedTablesWithoutPrimaryKey().incrementAndGet();
         }

      });
   }

   protected Optional mineTablePartitions() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.TABLE_PARTITIONS_FROM_CATALOG);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      if (this.getRealm().getConfiguration().oracle.databaseFilter != null && !this.getRealm().getConfiguration().oracle.databaseFilter.isEmpty()) {
         Iterator var7 = this.getRealm().getConfiguration().oracle.databaseFilter.iterator();

         while(var7.hasNext()) {
            OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var7.next();

            try {
               SelectTablePartitionsFiltered selectTablePartitionsFiltered = new SelectTablePartitionsFiltered(this.getRealm(), SessionScope.OWNER, filter);
               StatementResult resultFilteredTablePartitions = selectTablePartitionsFiltered.query(this::registerTablePartition);
               if (resultFilteredTablePartitions != null) {
                  resultFilteredTablePartitions.close();
               }
            } catch (Exception var6) {
               StageException stageException = DataCollectorErrorResolver.getStageException(var6);
               if (stageException != null) {
                  throw stageException;
               }

               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1164, new Object[]{var6});
            }
         }
      } else {
         try {
            SelectTablePartitionsUnfiltered selectTablePartitionsUnfiltered = new SelectTablePartitionsUnfiltered(this.getRealm(), SessionScope.OWNER);
            StatementResult resultUnfilteredTablePartitions = selectTablePartitionsUnfiltered.query(this::registerTablePartition);
            if (resultUnfilteredTablePartitions != null) {
               resultUnfilteredTablePartitions.close();
            }
         } catch (Exception var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1163, new Object[]{var5});
         }
      }

      this.countTablePartitions();
      return Optional.ofNullable(new MinerWork());
   }

   private void countTablePartitions() {
      this.getRealm().getMeasures().getMinedPartitions().set((long)this.getRealm().getDatabaseCatalog().getDictionary().partitions().values().stream().mapToInt(Set::size).sum());
      this.getRealm().getMeasures().getMinedTablesWithPartitions().set((long)this.getRealm().getDatabaseCatalog().getDictionary().partitions().size());
      this.getRealm().getMeasures().getMinedTablesWithoutPartitions().set(this.getRealm().getMeasures().getMinedTables().get() - (long)this.getRealm().getDatabaseCatalog().getDictionary().partitions().size());
   }

   protected Optional mineTableSubPartitions() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.TABLE_SUBPARTITIONS_FROM_CATALOG);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      if (this.getRealm().getConfiguration().oracle.databaseFilter != null && !this.getRealm().getConfiguration().oracle.databaseFilter.isEmpty()) {
         Iterator var7 = this.getRealm().getConfiguration().oracle.databaseFilter.iterator();

         while(var7.hasNext()) {
            OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var7.next();

            try {
               SelectTableSubPartitionsFiltered selectTableSubPartitionsFiltered = new SelectTableSubPartitionsFiltered(this.getRealm(), SessionScope.OWNER, filter);
               StatementResult resultFilteredTablePartitions = selectTableSubPartitionsFiltered.query(this::registerTableSubPartition);
               if (resultFilteredTablePartitions != null) {
                  resultFilteredTablePartitions.close();
               }
            } catch (Exception var6) {
               StageException stageException = DataCollectorErrorResolver.getStageException(var6);
               if (stageException != null) {
                  throw stageException;
               }

               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1166, new Object[]{var6});
            }
         }
      } else {
         try {
            SelectTableSubPartitionsUnfiltered selectTableSubPartitionsUnfiltered = new SelectTableSubPartitionsUnfiltered(this.getRealm(), SessionScope.OWNER);
            StatementResult resultUnfilteredTableSubPartitions = selectTableSubPartitionsUnfiltered.query(this::registerTableSubPartition);
            if (resultUnfilteredTableSubPartitions != null) {
               resultUnfilteredTableSubPartitions.close();
            }
         } catch (Exception var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1165, new Object[]{var5});
         }
      }

      this.countTableSubPartitions();
      return Optional.ofNullable(new MinerWork());
   }

   private void countTableSubPartitions() {
      this.getRealm().getMeasures().getMinedSubPartitions().set((long)this.getRealm().getDatabaseCatalog().getDictionary().subpartitions().values().stream().mapToInt(Set::size).sum());
      this.getRealm().getMeasures().getMinedTablesWithSubPartitions().set((long)this.getRealm().getDatabaseCatalog().getDictionary().subpartitions().size());
      this.getRealm().getMeasures().getMinedTablesWithoutSubPartitions().set(this.getRealm().getMeasures().getMinedTables().get() - (long)this.getRealm().getDatabaseCatalog().getDictionary().subpartitions().size());
   }

   public boolean mineDictionaryChange(LogMinerContentGroup record, DatabaseLanguage language) {
      boolean processed = false;
      Optional operation = null;

      try {
         if (LogVault.isDebugEnabled(LogVault.$ddlparser)) {
            LogVault.debug((LogVault)LogVault.$ddlparser, (String)"Parsing DDL statement: {}", (Object)record.getRow().getRedoStatement());
         }

         operation = OracleDictionaryOperationType.match(record.getRow().getRedoStatement());
         processed = this.parseDictionaryChange(record, language, operation);
      } catch (Exception var6) {
         if (operation.isPresent()) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1095, new Object[]{record.getRow().getRedoStatement(), var6});
         }

         LogVault.debug((String)"Ignoring DDL operation as it is not in the covered types: {}", (Object)record);
      }

      return processed;
   }

   public boolean parseDictionaryChange(LogMinerContentGroup record, DatabaseLanguage language, Optional operation) {
      boolean processed = false;
      if (this.filterDictionaryChange(record)) {
         PlSqlGrammarReport report;
         try {
            report = (new DictionaryTracker(this.getRealm())).parseDictionaryChange(record.getTable(), record.getRow(), operation);
         } catch (StageException var7) {
            if (!operation.isPresent()) {
               throw var7;
            }

            report = (new DictionaryTracker(this.getRealm())).parseDictionaryChange(record.getTable(), record.getRow(), Optional.empty());
         }

         if (report != null && report.tableOperation != null && report.edited) {
            if (language == DatabaseLanguage.DDL) {
               if (report.tableOperation != OracleDictionaryOperationType.TRUNCATE_TABLE) {
                  this.registerTableChange(record, report);
                  this.countMinedTables();
                  this.countMinedTablesColumns();
                  this.countMinedTablesPrimaryKeyColumns();
                  if (report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE || report.tableOperation == OracleDictionaryOperationType.ALTER_TABLE && report.tableAction == OracleDictionaryActionType.RENAME) {
                     processed = true;
                  }
               } else {
                  LogVault.debug((String)"Ignoring TRUNCATE operation in DDL processing: {} - {}", (Object)record, (Object)report);
               }
            } else if (language == DatabaseLanguage.DML) {
               if (report.tableOperation == OracleDictionaryOperationType.TRUNCATE_TABLE) {
                  LogVault.debug((String)"Deferring TRUNCATE operation in DML processing until transaction handling: {} - {}", (Object)record, (Object)report);
               } else {
                  LogVault.debug((String)"Ignoring non-TRUNCATE operation in DML processing: {} - {}", (Object)record, (Object)report);
               }
            }
         }
      } else {
         LogVault.debug((String)"Discarding DDL operation as it does not fulfil the criteria to be parsed: {} - {}", (Object)(operation != null && operation.isPresent() ? "<unknown>" : ((OracleDictionaryOperationType)operation.get()).statement), (Object)record.getRow());
      }

      return processed;
   }

   public boolean filterDictionaryChange(LogMinerContentGroup group) {
      return this.filterDictionaryChange(group.getTable(), group.getRow());
   }

   public boolean filterDictionaryChange(LogMinerRecord record) {
      return this.filterDictionaryChange(record.getTable(), record.getRow());
   }

   public boolean filterDictionaryChange(TableObject tableObject, LogMinerContent row) {
      boolean parse = true;
      if (tableObject == null) {
         String schema = null;
         if (row.getSegmentOwner() != null) {
            if (!row.getSegmentOwner().equals("UNKNOWN")) {
               schema = row.getSegmentOwner();
            }
         } else if (row.getUserName() != null && !row.getUserName().equals("UNKNOWN")) {
            schema = row.getUserName();
         }

         if (schema != null && !this.checkSchemaMatches(schema)) {
            parse = false;
            LogVault.debug((String)"Discarding DDL operation as it does not belong to a tracked schema pattern: {}", (Object)row);
         }

         if (parse && row.getTableName() != null && !row.getTableName().equals("UNKNOWN") && !this.checkTableMatches(row.getTableName()) && !StringUtils.containsIgnoreCase(row.getRedoStatement(), "rename")) {
            parse = false;
            LogVault.info((String)"Discarding DDL operation as it is not a rename and it does not belong to a tracked table pattern: {}", (Object)row);
         }
      }

      return parse;
   }

   private boolean checkSchemaMatches(String schema) {
      boolean matched = false;
      Iterator var3 = this.getRealm().getConfiguration().oracle.databaseFilter.iterator();

      while(var3.hasNext()) {
         OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var3.next();
         if (filter.schemasInclusionPatternCompiled.matcher(schema).matches() && !filter.schemasExclusionPatternCompiled.matcher(schema).matches()) {
            matched = true;
            break;
         }
      }

      return matched;
   }

   private boolean checkTableMatches(String table) {
      boolean matched = false;
      Iterator var3 = this.getRealm().getConfiguration().oracle.databaseFilter.iterator();

      while(var3.hasNext()) {
         OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var3.next();
         if (filter.tablesInclusionPatternCompiled.matcher(table).matches() && !filter.tablesExclusionPatternCompiled.matcher(table).matches()) {
            matched = true;
            break;
         }
      }

      return matched;
   }

   private void cacheTables() {
      this.getRealm().getDatabaseCatalog().cache(this.getRealm());
   }

   private void publishTableLoadedEvents(MinedTableEventOrigin origin) {
      this.getRealm().getDatabaseCatalog().getDictionary().collection().forEach((index) -> {
         this.publishObjectTableEvent(MinedTableEventTask.LOADED, MinedTableEventAction.INSERT, origin, index.getCurrent());
      });
   }

   private void publishTablesLineage() {
      OracleCDCOriginLineage.publish(this.getRealm());
   }

   /** @deprecated */
   @Deprecated
   private Optional mineColumns() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.COLUMNS_FROM_CATALOG);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      this.getRealm().getDatabaseCatalog().getDictionary().collection().forEach((index) -> {
         TableObject table = index.getCurrent();

         try {
            SelectTableColumns selectTableColumns = new SelectTableColumns(this.getRealm(), SessionScope.OWNER, table);
            StatementResult resultTableColumns = selectTableColumns.query((data) -> {
               table.getColumns().put(data.getId(), data);
            });
            if (resultTableColumns != null) {
               resultTableColumns.close();
            }
         } catch (Exception var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1010, new Object[]{table, var5});
         }

         this.getRealm().getMeasures().getMinedColumns().addAndGet((long)table.getColumns().size());
      });
      return Optional.ofNullable(new MinerWork());
   }

   /** @deprecated */
   @Deprecated
   private Optional minePrimaryKeyColumns() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.PRIMARY_KEYS_FROM_CATALOG);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      this.getRealm().getDatabaseCatalog().getDictionary().collection().forEach((index) -> {
         TableObject table = index.getCurrent();

         try {
            SelectTablePrimaryKeyColumns selectTablePrimaryKeyColumns = new SelectTablePrimaryKeyColumns(this.getRealm(), SessionScope.OWNER, table);
            StatementResult resultTableColumns = selectTablePrimaryKeyColumns.query((data) -> {
               table.getPrimary().put(data.getPosition(), data);
            });
            if (resultTableColumns != null) {
               resultTableColumns.close();
            }
         } catch (Exception var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1011, new Object[]{table, var5});
         }

         if (table.getPrimary().isEmpty()) {
            this.getRealm().getMeasures().getMinedTablesWithoutPrimaryKey().incrementAndGet();
         } else {
            this.getRealm().getMeasures().getMinedTablesWithPrimaryKey().incrementAndGet();
         }

      });
      return Optional.ofNullable(new MinerWork());
   }

   protected void registerTable(TableObject table) {
      this.pinTableObject(table);
      this.getRealm().getDatabaseCatalog().getDictionary().insert(table);
   }

   protected void registerColumn(TableObjectColumn column) {
      this.pinTableObject(column.getTable());
      TableObject entry = this.getRealm().getDatabaseCatalog().getDictionary().insert(column.getTable());
      entry.getColumns().put(column.getColumn().getId(), column.getColumn());
      LogVault.trace((String)"Mined column < {} > for table {}", (Object)column, (Object)entry);
   }

   private void registerPrimaryKeyColumn(TableObjectPrimaryKeyColumn primaryKeyColumn) {
      this.pinTableObject(primaryKeyColumn.getTable());
      TableObject entry = this.getRealm().getDatabaseCatalog().getDictionary().insert(primaryKeyColumn.getTable());
      entry.getPrimary().put(primaryKeyColumn.getColumn().getPosition(), primaryKeyColumn.getColumn());
   }

   private void registerTablePartition(TablePartition tablePartition) {
      this.getRealm().getDatabaseCatalog().getDictionary().insertPartition(tablePartition);
   }

   private void registerTableSubPartition(TableSubPartition tableSubPartition) {
      this.getRealm().getDatabaseCatalog().getDictionary().insertSubPartition(tableSubPartition);
   }

   private void pinTableObject(TableObject table) {
      if (table.getChange() == null) {
         table.setChange(0L);
         table.setBase(((BigDecimal)this.handler.getCurrentDatabaseChange().get()).longValue());
      }

      if (table.getInstant() == null) {
         table.setInstant((LocalDateTime)this.handler.getCurrentDatabaseInstant().get());
      }

   }

   public void registerTableChange(LogMinerContentGroup record, PlSqlGrammarReport report) {
      TableObject tableObject = report.tableOperation == OracleDictionaryOperationType.ALTER_TABLE ? report.targetTable : report.sourceTable;
      this.validateTableObject(record, report, tableObject);
      this.calibrateTableObject(tableObject);
      LogVault.trace((String)"Insert/Update table object < {} >", (Object)tableObject);
      this.getRealm().getDatabaseCatalog().getDictionary().upsert(tableObject);
      this.getRealm().getDatabaseCatalog().cache(this.getRealm());
      this.publishTableChangeEvent(record, report, tableObject);
      OracleCDCOriginLineage.publish(this.getRealm(), tableObject);
   }

   private void validateTableObject(LogMinerContentGroup record, PlSqlGrammarReport report, TableObject table) {
      if (table.getChange() == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1130, new Object[]{table});
      } else if (table.getInstant() == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1131, new Object[]{table});
      }
   }

   private void calibrateTableObject(TableObject table) {
      table.sequence();
      table.enrich(this.getRealm());
   }

   public void publishTableChangeEvent(LogMinerContentGroup record, PlSqlGrammarReport report, TableObject tableObject) {
      MinedTableEventTask eventTask = report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE ? MinedTableEventTask.CREATED : (report.tableOperation == OracleDictionaryOperationType.ALTER_TABLE ? MinedTableEventTask.ALTERED : (report.tableOperation == OracleDictionaryOperationType.DROP_TABLE ? MinedTableEventTask.DROPPED : null));
      MinedTableEventAction eventAction = report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE ? MinedTableEventAction.INSERT : (report.tableOperation == OracleDictionaryOperationType.ALTER_TABLE ? (report.tableAction == OracleDictionaryActionType.RENAME ? MinedTableEventAction.RENAME : MinedTableEventAction.CHANGE) : (report.tableOperation == OracleDictionaryOperationType.DROP_TABLE ? MinedTableEventAction.REMOVE : null));
      this.publishObjectTableEvent(eventTask, eventAction, MinedTableEventOrigin.TRACKING, tableObject);
   }

   private void publishObjectTableEvent(MinedTableEventTask task, MinedTableEventAction action, MinedTableEventOrigin origin, TableObject table) {
      if (OracleCDCOriginEvent.enabled(this.getRealm())) {
         EventRecord eventRecord = this.handler.getEventPublisher().composeEvent(task, action, origin, null, null, null, table);
         BatchContext batchContext = this.getRealm().getContext().startBatch();
         batchContext.toEvent(eventRecord);
         if (!this.getRealm().getContext().processBatch(batchContext)) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1160, new Object[0]);
         }
      }

   }

   private Optional mineLog() {
      return Optional.empty();
   }
}
