package com.streamsets.pipeline.stage.destination.remote;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.remote.RemoteConfigBean;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class RemoteUploadConfigBean {
   @ConfigDefBean(
      groups = {"REMOTE", "CREDENTIALS"}
   )
   public RemoteConfigBean remoteConfig = new RemoteConfigBean();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "WHOLE_FILE",
      label = "Data Format",
      group = "DATA_FORMAT",
      displayPosition = 1
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataFormatConfig;

   public RemoteUploadConfigBean() {
      this.dataFormat = DataFormat.WHOLE_FILE;
      this.dataFormatConfig = new DataGeneratorFormatConfig();
   }
}
