package com.streamsets.pipeline.stage.destination.snowflake.triggers;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import com.streamsets.stage.config.triggers.MergeGenerator;
import com.streamsets.stage.config.utils.DataSourceOperator;
import java.sql.SQLTransientConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MergeTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(MergeTrigger.class);
   private final DataSourceOperator dataSourceOperator;
   private final MergeGenerator mergeGenerator;

   public MergeTrigger(DataSourceOperator dataSourceOperator, MergeGenerator mergeGenerator) {
      this.dataSourceOperator = dataSourceOperator;
      this.mergeGenerator = mergeGenerator;
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Requesting merge of '{}' file", stagedFile);
      LoadedRecordsInformation recordsInformation = new LoadedRecordsInformation();

      String errorInformation;
      try {
         String mergeSql = this.mergeGenerator.generate(tableDef, stagedFile);
         LOG.trace("MERGE SQL statement:\n{}", mergeSql);
         int recordsMerged = this.dataSourceOperator.query(mergeSql).executeUpdate();
         LOG.debug("Stage file '{}' merged '{}' records", stagedFile, recordsMerged);
         recordsInformation.setNumRecordsLoaded(recordsMerged);
         return recordsInformation;
      } catch (SQLTransientConnectionException var6) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_113, var6, new Object[]{errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_113, new Object[]{errorInformation, var6});
      } catch (Exception var7) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_23, var7, new Object[]{stagedFile, errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_23, new Object[]{stagedFile, errorInformation, var7});
      }
   }
}
