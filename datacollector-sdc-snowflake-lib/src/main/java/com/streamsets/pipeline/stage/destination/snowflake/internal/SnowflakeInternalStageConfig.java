package com.streamsets.pipeline.stage.destination.snowflake.internal;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.snowflake.internal.InternalStageAccessor;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeConfigContext;
import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.BaseStageConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeInternalStageConfig extends BaseStageConfig {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeInternalStageConfig.class);
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.ADVANCED,
      label = "Parallel Transfers",
      type = Type.NUMBER,
      defaultValue = "1",
      description = "Specifies the number of threads to use for uploading and downloading files",
      displayPosition = 140,
      group = "#0",
      min = 1L,
      max = 99L
   )
   public int parallelUploads;
   private SnowflakeInternalStageConfigContext snowflakeInternalStageConfigContext;
   private Stage.Context context;
   private Path tempDir;

   public List init(Stage.Context context, DataLoadingConfigs snowflakeConfig) {
      return this.init(context, (SnowflakeConfigs)snowflakeConfig);
   }

   public List init(Stage.Context context, SnowflakeConfigs snowflakeConfig) {
      this.context = context;
      List issues = new ArrayList();
      if (snowflakeConfig.getStage().contains("%")) {
         issues.add(context.createConfigIssue("STAGE", "config.snowflake.stage", Errors.SNOWFLAKE_66, new Object[0]));
      }

      if (issues.isEmpty()) {
         if (context.getRunnerId() == 0) {
            SnowflakeConfigContext snowflakeConfigContext = (SnowflakeConfigContext)context.getStageRunnerSharedMap().get(SnowflakeConfigContext.class.getName());
            if (this.filePrefix.startsWith("/")) {
               issues.add(context.createConfigIssue("STAGE", "config.snowflakeInternalStage.filePrefix", Errors.SNOWFLAKE_22, new Object[0]));
            } else {
               this.createTempDir(issues);
               SnowflakeInternalStageConfigContext.Builder snowflakeInternalStageConfigContextBuilder = SnowflakeInternalStageConfigContext.builder();
               snowflakeInternalStageConfigContextBuilder.setStageName(snowflakeConfig.getStage());
               snowflakeInternalStageConfigContextBuilder.setStageDatabase(snowflakeConfig.getStageDatabase());
               snowflakeInternalStageConfigContextBuilder.setStageSchema(snowflakeConfig.getStageSchema());
               snowflakeInternalStageConfigContextBuilder.setStageUrl(snowflakeConfig.getStageUrl());
               snowflakeInternalStageConfigContextBuilder.setSnowflakeConfigContext(snowflakeConfigContext);
               snowflakeInternalStageConfigContextBuilder.setParallelUploads(this.parallelUploads);
               snowflakeInternalStageConfigContextBuilder.setTemporaryDirectory(this.tempDir);
               this.snowflakeInternalStageConfigContext = snowflakeInternalStageConfigContextBuilder.build();
               context.getStageRunnerSharedMap().put(SnowflakeInternalStageConfigContext.class.getName(), this.snowflakeInternalStageConfigContext);
            }
         } else {
            this.snowflakeInternalStageConfigContext = (SnowflakeInternalStageConfigContext)context.getStageRunnerSharedMap().get(SnowflakeInternalStageConfigContext.class.getName());
            if (this.snowflakeInternalStageConfigContext == null) {
               issues.add(context.createConfigIssue("STAGE", null, Errors.SNOWFLAKE_50, new Object[]{"Snowflake Stage Configuration Context"}));
            }
         }
      }

      return issues;
   }

   private void createTempDir(List issues) {
      try {
         LOG.info("Creating temporary directory");
         this.tempDir = Files.createTempDirectory(this.filePrefix);
      } catch (IOException var4) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var4);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_63, var4, new Object[]{errorInformation}));
         issues.add(this.context.createConfigIssue("STAGE", "config.snowflakeInternalStage.tempDirPath", Errors.SNOWFLAKE_63, new Object[]{errorInformation}));
      }

   }

   public void destroy() {
      if (this.tempDir != null && this.tempDir.toFile().exists()) {
         try {
            Files.walk(this.tempDir).map(Path::toFile).forEach(File::delete);
            Files.delete(this.tempDir);
         } catch (IOException var2) {
            LOG.warn(String.format("Exception thrown while trying to remove temporary directory %s", this.tempDir));
            LOG.debug(String.format("IOException: %s", ErrorInformationRetriever.retrieveErrorCause(var2)));
         }
      }

   }

   public String getStageUrl() {
      return this.snowflakeInternalStageConfigContext.getStageUrl();
   }

   public StageFileAccessor getStageFileAccessor(DataConfigs dataConfigs) {
      return new InternalStageAccessor(dataConfigs, this, this.snowflakeInternalStageConfigContext);
   }
}
