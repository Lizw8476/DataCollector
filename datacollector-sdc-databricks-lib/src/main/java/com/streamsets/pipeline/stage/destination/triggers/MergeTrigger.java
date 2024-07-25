package com.streamsets.pipeline.stage.destination.triggers;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.DatabricksErrors;
import com.streamsets.pipeline.stage.destination.utils.SqlUtils;
import com.streamsets.pipeline.stage.destination.utils.UnityCatalogUtils;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import com.streamsets.stage.config.triggers.MergeGenerator;
import com.streamsets.stage.config.utils.DataSourceOperator;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MergeTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(MergeTrigger.class);
   private final DataSourceOperator dataSourceOperator;
   private final TargetDataConfigs dataConfigs;
   private final MergeGenerator mergeGenerator;
   private final String stageUrl;
   private final String location;
   private final boolean isUnityCatalogLocation;

   public MergeTrigger(DataSourceOperator dataSourceOperator, TargetDataConfigs dataConfigs, MergeGenerator mergeGenerator, String stageUrl, String location, boolean isUnityCatalogLocation) {
      this.dataSourceOperator = dataSourceOperator;
      this.dataConfigs = dataConfigs;
      this.mergeGenerator = mergeGenerator;
      this.stageUrl = stageUrl;
      this.location = location;
      this.isUnityCatalogLocation = isUnityCatalogLocation;
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Starting merge of '{}' file", stagedFile);
      LoadedRecordsInformation recordsInformation = new LoadedRecordsInformation();
      String temporaryTableName = this.getTemporaryTableName(tableDef.getName());
      this.createTemporaryTable(tableDef, temporaryTableName);

      try {
         this.copyIntoTemporaryTable(tableDef, stagedFile, temporaryTableName);

         try {
            String mergeSql = this.mergeGenerator.generate(tableDef, temporaryTableName);
            LOG.debug("Running merge command from temporary table to destination table:\n{}", mergeSql);
            int recordsMerged = this.dataSourceOperator.query(mergeSql).executeUpdate();
            LOG.debug("Finished merge of '{}' with '{}' records", stagedFile, recordsMerged);
            recordsInformation.setNumRecordsLoaded(recordsMerged);
         } catch (SQLException var10) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var10);
            LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_33, var10, new Object[]{stagedFile, errorInformation}));
            throw new StageException(DatabricksErrors.DELTA_LAKE_33, new Object[]{stagedFile, errorInformation, var10});
         }
      } finally {
         this.dropTable(temporaryTableName);
      }

      return recordsInformation;
   }

   private void dropTable(String temporaryTableName) {
      LOG.debug("Dropping temporary table{}", temporaryTableName);

      try {
         this.dataSourceOperator.query(String.format("DROP TABLE %s", temporaryTableName)).execute();
      } catch (SQLException var3) {
         LOG.warn("An error occurred while trying to drop table {}: {}", temporaryTableName, var3.getMessage());
      }

   }

   private void copyIntoTemporaryTable(TableDef tableDef, String stagedFile, String temporaryTableName) {
      try {
         String copyIntoQuery = SqlUtils.getCopyIntoQuery(this.dataConfigs, temporaryTableName, tableDef, this.stageUrl, stagedFile);
         LOG.debug("Copying staged file into temporary table:\n{}", copyIntoQuery);
         this.dataSourceOperator.query(copyIntoQuery).execute();
      } catch (SQLException var6) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
         LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_32, var6, new Object[]{stagedFile, errorInformation}));
         throw new StageException(DatabricksErrors.DELTA_LAKE_32, new Object[]{stagedFile, errorInformation, var6});
      }
   }

   private void createTemporaryTable(TableDef tableDef, String temporaryTableName) {
      try {
         String createTableQuery = SqlUtils.getCreateTemporaryTableSql(temporaryTableName, tableDef, this.location);
         LOG.debug("Creating temporary table like:\n{}", createTableQuery);
         this.dataSourceOperator.query(createTableQuery).execute();
      } catch (SQLException var5) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
         LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_39, var5, new Object[]{temporaryTableName, this.location, errorInformation}));
         throw new StageException(DatabricksErrors.DELTA_LAKE_39, new Object[]{temporaryTableName, this.location, errorInformation, var5});
      }
   }

   private String getTemporaryTableName(String tableName) {
      String temporaryTableName = String.format("sdc_tmp_%s", UUID.randomUUID().toString().replace("-", "_"));
      if (this.isUnityCatalogLocation) {
         Optional catalogAndSchema = UnityCatalogUtils.getUnityCatalogAndSchema(tableName);
         if (!catalogAndSchema.isPresent()) {
            throw new StageException(DatabricksErrors.DELTA_LAKE_46, new Object[]{tableName});
         }

         temporaryTableName = String.format("%s.%s", catalogAndSchema.get(), temporaryTableName);
      }

      return temporaryTableName;
   }
}
