package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.stage.common.DataFormatGroups;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisFirehoseConfigBean;
import java.util.List;

public class FirehoseConfigBean extends KinesisFirehoseConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "EXISTING",
      label = "Destination Type",
      description = "To auto-create a new S3 or Redshift stream select the appropriate value. Otherwise choose the default Existing Stream.",
      displayPosition = 10,
      group = "#0"
   )
   @ValueChooserModel(FirehoseDestinationChooserValues.class)
   public FirehoseDestinationType destinationType;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data format to use when receiving records from Kinesis",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(FirehoseDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Maximum Record Size (KB)",
      description = "Records larger than this will be sent to the error pipeline.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int maxRecordSize = 1000;

   public void init(Stage.Context context, List issues) {
      this.dataFormatConfig.init(context, this.dataFormat, Groups.KINESIS.name(), "kinesisConfig.dataFormatConfig", issues);
      if (this.dataFormat == DataFormat.JSON && this.dataFormatConfig.jsonMode == JsonMode.ARRAY_OBJECTS) {
         issues.add(context.createConfigIssue(DataFormatGroups.DATA_FORMAT.name(), "kinesisConfig.dataFormatConfig.jsonMode", Errors.KINESIS_07, new Object[0]));
      }

      if (this.connection.region == AwsRegion.OTHER && (this.connection.endpoint == null || this.connection.endpoint.isEmpty())) {
         issues.add(context.createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.endpoint", Errors.KINESIS_09, new Object[0]));
      }

   }
}
