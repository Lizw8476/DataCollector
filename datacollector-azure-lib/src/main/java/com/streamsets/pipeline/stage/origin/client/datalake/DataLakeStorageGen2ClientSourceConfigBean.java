package com.streamsets.pipeline.stage.origin.client.datalake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.client.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOption;
import com.streamsets.pipeline.lib.dirspooler.client.ErrorProcessingConfigs;
import com.streamsets.pipeline.lib.dirspooler.client.PostProcessingConfigs;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.pipeline.stage.origin.client.AzureStorageClientSourceConfigBean;
import com.streamsets.pipeline.stage.origin.client.Groups;
import java.util.List;

public class DataLakeStorageGen2ClientSourceConfigBean extends AzureStorageClientSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ADLS_GEN2",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "AZURE",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"AZURE"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ADLSGen2Connection connection;

   public ClientAccessor initImpl(Stage.Context context, List issues) {
      ClientAccessor accessor = super.initImpl(context, issues);
      if (this.postProcessingConfig.postProcessing == PostProcessingOptions.ARCHIVE) {
         if (this.postProcessingConfig.archivingOption == ArchivingOption.COPY_TO) {
            issues.add(context.createConfigIssue(Groups.POST_PROCESSING.name(), "", Errors.ADLS_04, new Object[0]));
         } else if (this.postProcessingConfig.archivingOption == ArchivingOption.MOVE_TO) {
            accessor.validatePath(context, issues, this.postProcessingConfig.getNewPrefix(), Groups.POST_PROCESSING.name(), "conf.postProcessingConfig.postProcessPrefix");
         }
      }

      if (this.errorConfig.errorHandlingOption == PostProcessingOptions.ARCHIVE) {
         if (this.errorConfig.archivingOption == ArchivingOption.COPY_TO) {
            issues.add(context.createConfigIssue(Groups.ERROR_HANDLING.name(), "", Errors.ADLS_04, new Object[0]));
         } else if (this.errorConfig.archivingOption == ArchivingOption.MOVE_TO) {
            accessor.validatePath(context, issues, this.errorConfig.getNewPrefix(), Groups.ERROR_HANDLING.name(), "conf.errorConfig.errorPrefix");
         }
      }

      return accessor;
   }

   public String getProvider() {
      return "DATALAKE_GEN2_STORAGE";
   }

   public String getLocation() {
      return this.connection.storageContainer.get();
   }

   public PostProcessingConfigs getPostProcessingConfig() {
      return this.postProcessingConfig;
   }

   public ErrorProcessingConfigs getErrorConfigs() {
      return this.errorConfig;
   }

   public ClientAccessor createClientAccessor() {
      return DataLakeGen2Accessor.builder().setConnection(this.connection).setContainer(this.connection.storageContainer.get()).setCommonPrefix(this.fileConfig.commonPrefix).setPrefixPattern(this.fileConfig.prefixPattern).setMaxResultsPerPage(this.maxResultsPerPage).setTimeout(this.timeout).setFileProcessingDelay((long)this.fileConfig.fileProcessingDelay).build();
   }
}
