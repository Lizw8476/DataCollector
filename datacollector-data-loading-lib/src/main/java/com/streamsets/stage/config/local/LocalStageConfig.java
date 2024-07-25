package com.streamsets.stage.config.local;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.BaseStageConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang.RandomStringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocalStageConfig extends BaseStageConfig {
   private static final Logger LOG = LoggerFactory.getLogger(LocalStageConfig.class);
   private static final String STAGE_CONFIG = "config.localStage";
   @ConfigDef(
      required = true,
      label = "Files Directory",
      type = Type.STRING,
      defaultValue = "/tmp",
      description = "Directory to stage the files to",
      displayPosition = -100,
      group = "#0"
   )
   public String directory;
   @ConfigDef(
      required = false,
      label = "Files Prefix",
      type = Type.STRING,
      defaultValue = "sdc-local-staging-",
      description = "Staged files prefix",
      displayPosition = -100,
      group = "#0"
   )
   public String prefix;
   private Stage.Context context;
   private LocalFileAccessor accessor;

   public List init(Stage.Context context, DataLoadingConfigs dataLoadingConfigs) {
      this.context = context;
      List issues = new ArrayList();
      if (context.getRunnerId() == 0) {
         this.directory = this.directory.endsWith("/") ? this.directory : this.directory + "/";
         if (this.prefix.contains("/")) {
            issues.add(context.createConfigIssue("STAGE", "config.localStage.prefix", LocalErrors.LOCAL_06, new Object[]{this.prefix, "/"}));
         }

         try {
            if (!Files.exists(Paths.get(this.directory), new LinkOption[0])) {
               issues.add(context.createConfigIssue("STAGE", "config.localStage.directory", LocalErrors.LOCAL_04, new Object[]{this.directory}));
            }

            if (!Files.isDirectory(Paths.get(this.directory), new LinkOption[0])) {
               issues.add(context.createConfigIssue("STAGE", "config.localStage.directory", LocalErrors.LOCAL_05, new Object[]{this.directory}));
            }
         } catch (Exception var9) {
            issues.add(context.createConfigIssue("STAGE", "config.localStage", LocalErrors.LOCAL_03, new Object[]{this.directory, var9}));
         }

         if (issues.isEmpty()) {
            String testFile = this.prefix + RandomStringUtils.randomAlphabetic(10).toLowerCase();
            String testFileLocation = this.directory + testFile;
            Path testPath = Paths.get(testFileLocation);

            try {
               this.accessor = new LocalFileAccessor();
               this.accessor.createFile(this.directory, testFile, "A".getBytes(), 0, 1);
               if (!Files.exists(testPath, new LinkOption[0]) || !Files.isReadable(testPath)) {
                  issues.add(context.createConfigIssue("STAGE", "config.localStage", LocalErrors.LOCAL_01, new Object[]{testFileLocation}));
               }
            } catch (Exception var10) {
               issues.add(context.createConfigIssue("STAGE", "config.localStage", LocalErrors.LOCAL_03, new Object[]{this.directory, var10}));
            }

            try {
               this.accessor.deleteFile(testFileLocation);
               if (Files.exists(testPath, new LinkOption[0])) {
                  issues.add(context.createConfigIssue("STAGE", "config.localStage", LocalErrors.LOCAL_02, new Object[]{testFileLocation}));
               }
            } catch (Exception var8) {
               issues.add(context.createConfigIssue("STAGE", "config.localStage", LocalErrors.LOCAL_03, new Object[]{this.directory, var8}));
            }
         }

         if (issues.isEmpty()) {
            context.getStageRunnerSharedMap().put(LocalFileAccessor.class.getName(), this.accessor);
         }
      } else {
         this.accessor = (LocalFileAccessor)context.getStageRunnerSharedMap().get(LocalFileAccessor.class.getName());
         if (this.accessor == null) {
            issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_09, new Object[]{"Local Stage Configuration Context"}));
         }
      }

      return issues;
   }

   public String getLocalDirectory() {
      return this.directory;
   }

   public String getLocalPrefix() {
      return this.prefix;
   }

   public void destroy() {
      if (this.context.getRunnerId() == 0 && this.accessor != null) {
         this.accessor.close();
      }

   }

   public String getStageUrl() {
      return this.getLocalDirectory() + "/" + this.getLocalPrefix();
   }

   public StageFileAccessor getStageFileAccessor(DataConfigs dataConfigs) {
      return new LocalStageFileAccessor(dataConfigs, this, this.accessor);
   }
}
