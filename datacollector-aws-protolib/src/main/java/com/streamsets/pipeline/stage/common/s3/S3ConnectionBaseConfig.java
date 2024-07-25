package com.streamsets.pipeline.stage.common.s3;

import com.amazonaws.services.s3.AmazonS3;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.origin.s3.Groups;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@LimitedPrivate
@Unstable
public abstract class S3ConnectionBaseConfig {
   public static final String AWS_CONFIG_PREFIX = "connection.awsConfig.";
   private static final Logger LOG = LoggerFactory.getLogger(S3ConnectionBaseConfig.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AWS_S3",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public AwsS3Connection connection;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Common Prefix",
      description = "",
      displayPosition = 30,
      group = "#0"
   )
   public String commonPrefix;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Delimiter",
      description = "",
      defaultValue = "/",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String delimiter;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Use Path Style Address Model",
      defaultValue = "false",
      description = "If checked data is accessed using https://<s3_server>/<bucket>/<path>.  If unchecked, data is accessed using Virtual Model style of https://<bucket>.<s3_server>/<path>",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean usePathAddressModel = false;
   private AmazonS3 s3Client;

   public AmazonS3 getS3Client() {
      return this.s3Client;
   }

   public void init(Stage.Context context, String configPrefix, List issues, int maxErrorRetries) {
      this.commonPrefix = AWSUtil.normalizePrefix(this.commonPrefix, this.delimiter);

      try {
         this.s3Client = S3ConnectionCreator.createS3Client(this.connection, context, configPrefix, issues, maxErrorRetries, this.usePathAddressModel);
      } catch (StageException var6) {
         issues.add(context.createConfigIssue(Groups.S3.name(), null, var6.getErrorCode(), var6.getParams()));
      }

   }

   public void destroy() {
      S3ConnectionCreator.destroyS3Client(this.s3Client);
   }
}
