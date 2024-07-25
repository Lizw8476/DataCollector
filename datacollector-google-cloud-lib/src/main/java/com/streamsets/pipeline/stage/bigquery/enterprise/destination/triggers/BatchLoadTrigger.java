package com.streamsets.pipeline.stage.bigquery.enterprise.destination.triggers;

import com.google.cloud.RetryOption;
import com.google.cloud.bigquery.BigQueryException;
import com.google.cloud.bigquery.Job;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryApiHelper;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BatchLoadTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(BatchLoadTrigger.class);
   private final BigQueryApiHelper bigQueryApiHelper;
   private final String stageUrl;

   public BatchLoadTrigger(BigQueryApiHelper bigQueryApiHelper, String stageUrl) {
      this.bigQueryApiHelper = bigQueryApiHelper;
      this.stageUrl = stageUrl;
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Setting up to transfer '{}' file", stagedFile);

      try {
         String stagedFilePath = this.bigQueryApiHelper.getStagedFileGsUtilUrl(this.stageUrl, stagedFile);
         Job job = this.bigQueryApiHelper.createGCSBatchLoadJob(tableDef, stagedFilePath);
         job = job.waitFor(new RetryOption[0]);
         if (job.isDone()) {
            LOG.info("Staged file {} from GCS successfully added to {} during load append job", stagedFile, tableDef.getName());
            return new LoadedRecordsInformation(this.bigQueryApiHelper.getJobLoadRows(job));
         } else {
            LOG.info("BigQuery was unable to load the staged file {} into the table {} due to an error: {}", new Object[]{stagedFile, tableDef.getName(), job.getStatus().getError()});
            throw new StageException(Errors.GOOGLE_BIGQUERY_32, new Object[]{stagedFile, job.getStatus().getError()});
         }
      } catch (InterruptedException | BigQueryException var5) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_32, new Object[]{stagedFile, var5});
      }
   }
}
