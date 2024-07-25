package com.streamsets.pipeline.stage.bigquery.enterprise.destination.triggers;

import com.google.cloud.RetryOption;
import com.google.cloud.bigquery.Job;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.BigQueryColumnType;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.ColumnMode;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.TableDefImpl;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryApiHelper;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import com.streamsets.stage.config.triggers.MergeGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MergeTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(MergeTrigger.class);
   private final BigQueryApiHelper bigQueryApiHelper;
   private final MergeGenerator generator;
   private final String stageUrl;

   public MergeTrigger(BigQueryApiHelper bigQueryApiHelper, MergeGenerator generator, String stageUrl) {
      this.bigQueryApiHelper = bigQueryApiHelper;
      this.generator = generator;
      this.stageUrl = stageUrl;
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Starting merge of '{}' file", stagedFile);
      String temporaryTableName = String.format("sdc_tmp_%s", UUID.randomUUID().toString().replace("-", "_"));
      LOG.debug("Creating temporary table table:\n{}", temporaryTableName);
      TableDef temporaryTableDef = this.createTemporaryTable(tableDef, temporaryTableName);

      LoadedRecordsInformation var6;
      try {
         LOG.info("Starting copy file {} from GCS into temporary table {}", stagedFile, tableDef.getName());
         this.copyIntoTemporaryTable(temporaryTableDef, stagedFile);
         String mergeSql = this.generator.generate(tableDef, temporaryTableName);
         LOG.debug("Running merge command from temporary table to destination table:\n{}", mergeSql);
         var6 = new LoadedRecordsInformation(this.executeMergeUpdate(tableDef, mergeSql, stagedFile));
      } finally {
         this.dropTable(tableDef.getSchema(), temporaryTableName);
      }

      return var6;
   }

   private void dropTable(String dataset, String temporaryTableName) {
      LOG.debug("Dropping temporary table {} using BigQuery Client", temporaryTableName);
      boolean success = this.bigQueryApiHelper.deleteBigQueryTable(dataset, temporaryTableName);
      if (!success) {
         LOG.warn("An error occurred while trying to drop table {}", temporaryTableName);
      }

   }

   private void copyIntoTemporaryTable(TableDef tableDef, String stagedFile) {
      try {
         String stagedFilePath = this.bigQueryApiHelper.getStagedFileGsUtilUrl(this.stageUrl, stagedFile);
         Job job = this.bigQueryApiHelper.createGCSBatchLoadJob(tableDef, stagedFilePath);
         job = job.waitFor(new RetryOption[0]);
         if (job.isDone()) {
            LOG.info("Staged file {} from GCS successfully added to temporary table {} during load append job", stagedFile, tableDef.getName());
         } else {
            LOG.info("BigQuery was unable to load the staged file {} into the table {} due to an error: {}", new Object[]{stagedFile, tableDef.getName(), job.getStatus().getError()});
            throw new StageException(Errors.GOOGLE_BIGQUERY_32, new Object[]{stagedFile, job.getStatus().getError()});
         }
      } catch (InterruptedException var5) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_32, new Object[]{stagedFile, var5});
      }
   }

   private TableDef createTemporaryTable(TableDef tableDef, String temporaryTableName) {
      List columns = this.createCDCToColumnMappings(tableDef);
      TableDef temporaryTableDef = (new TableDefImpl()).setDatabase(tableDef.getDatabase()).setSchema(tableDef.getSchema()).setName(temporaryTableName).setUpperCaseSchema(tableDef.isCaseSensitive()).setColumns(columns).setExists(tableDef.exists());
      this.bigQueryApiHelper.createBigQueryTable(temporaryTableDef);
      LOG.debug("Temporary table created successfully");
      return temporaryTableDef;
   }

   private List createCDCToColumnMappings(TableDef tableDef) {
      List columnMapping = new ArrayList(tableDef.getColumns());
      ColumnDef column = (new ColumnDefImpl()).setMode(ColumnMode.REQUIRED).setName("_CDC_OP_").setType(BigQueryColumnType.INTEGER).setTypeAsString("INTEGER");
      columnMapping.add(0, column);
      return columnMapping;
   }

   private int executeMergeUpdate(TableDef tableDef, String mergeSql, String stagedFile) {
      try {
         Job job = this.bigQueryApiHelper.createQueryJob(tableDef, mergeSql);
         job = job.waitFor(new RetryOption[0]);
         if (job.isDone()) {
            int recordsMerged = this.bigQueryApiHelper.getJobQueryRows(job);
            LOG.debug("Finished merge of '{}' with '{}' records", stagedFile, recordsMerged);
            return recordsMerged;
         } else {
            LOG.error("BigQuery was unable to complete merge query: {}", job.getStatus().getError());
            throw new StageException(Errors.GOOGLE_BIGQUERY_33, new Object[]{stagedFile, job.getStatus().getError()});
         }
      } catch (InterruptedException var6) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_33, new Object[]{stagedFile, var6});
      }
   }
}
