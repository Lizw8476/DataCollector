package com.streamsets.pipeline.stage.destination.maprstreams;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.util.List;
import org.apache.avro.Schema;

public class MapRStreamsTargetConfigBean {
   public static final String MAPR_STREAMS_CONFIG_BEAN_PREFIX = "maprStreamsTargetConfigBean.";
   @ConfigDefBean(
      groups = {"MAPR_STREAMS"}
   )
   public MapRStreamsTargetConfig mapRStreamsTargetConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "SDC_JSON",
      label = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(ProducerDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;

   public void init(Stage.Context context, List issues) {
      this.dataGeneratorFormatConfig.initFromCluster(context, this.dataFormat, KafkaDestinationGroups.KAFKA.name(), "maprStreamsTargetConfigBean.dataGeneratorFormatConfig", issues, Schema.class.getPackage().getImplementationVersion());
      this.mapRStreamsTargetConfig.init(context, this.dataFormat, issues);
   }

   public void destroy() {
      this.mapRStreamsTargetConfig.destroy();
   }
}
