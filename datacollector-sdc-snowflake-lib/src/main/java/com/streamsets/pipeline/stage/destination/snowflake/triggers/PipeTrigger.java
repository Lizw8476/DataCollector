package com.streamsets.pipeline.stage.destination.snowflake.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.UUID;
import net.snowflake.ingest.SimpleIngestManager;
import net.snowflake.ingest.utils.StagedFileWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipeTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(PipeTrigger.class);
   private final SimpleIngestManager ingestManager;

   public PipeTrigger(SimpleIngestManager ingestManager) {
      Preconditions.checkNotNull(ingestManager, "ingestManager cannot be NULL");
      this.ingestManager = ingestManager;
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Requesting ingest of '{}' file to '{}' pipe", stagedFile, this.ingestManager.getPipe());

      String errorInformation;
      try {
         this.ingestManager.ingestFile(new StagedFileWrapper(stagedFile), UUID.randomUUID());
         return new LoadedRecordsInformation();
      } catch (URISyntaxException var5) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_101, var5, new Object[]{stagedFile, this.ingestManager.getPipe(), errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_101, new Object[]{stagedFile, this.ingestManager.getPipe(), errorInformation, var5});
      } catch (IOException var6) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_102, var6, new Object[]{stagedFile, errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_102, new Object[]{stagedFile, errorInformation, var6});
      } catch (Exception var7) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_10, var7, new Object[]{stagedFile, errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_10, new Object[]{stagedFile, errorInformation, var7});
      }
   }
}
