package com.streamsets.pipeline.stage.origin.maprstreams;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DClusterSourceOffsetCommitter;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.stage.origin.kafka.ClusterKafkaSourceFactory;
import com.streamsets.pipeline.stage.origin.kafka.DelegatingKafkaSource;
import com.streamsets.pipeline.stage.origin.kafka.KafkaConfigBean;
import com.streamsets.pipeline.stage.origin.kafka.StandaloneKafkaSourceFactory;

@StageDef(
   version = 8,
   label = "MapR Streams Consumer",
   description = "Reads data from MapR Streams",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_YARN_STREAMING},
   icon = "mapr_es.png",
   recordsByRef = true,
   upgrader = MapRStreamsSourceUpgrader.class,
   upgraderDef = "upgrader/MapRStreamsDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_bfz_gch_2v",
   tags = {"MapR", "Streams"}
)
@ConfigGroups(MapRStreamsSourceGroups.class)
@HideConfigs({"maprstreamsSourceConfigBean.dataFormatConfig.compression", "maprstreamsSourceConfigBean.dataFormatConfig.compressionLibrary"})
@GenerateResourceBundle
public class MapRStreamsDSource extends DClusterSourceOffsetCommitter implements ErrorListener {
   @ConfigDefBean
   public MapRStreamsSourceConfigBean maprstreamsSourceConfigBean;
   private DelegatingKafkaSource delegatingKafkaSource;

   protected Source createSource() {
      KafkaConfigBean kafkaConfigBean = this.convertToKafkaConfigBean(this.maprstreamsSourceConfigBean);
      this.delegatingKafkaSource = new DelegatingKafkaSource(new StandaloneKafkaSourceFactory(kafkaConfigBean), new ClusterKafkaSourceFactory(kafkaConfigBean));
      return this.delegatingKafkaSource;
   }

   public Source getSource() {
      return this.source != null ? this.delegatingKafkaSource.getSource() : null;
   }

   public void errorNotification(Throwable throwable) {
      DelegatingKafkaSource delegatingSource = this.delegatingKafkaSource;
      if (delegatingSource != null) {
         Source source = delegatingSource.getSource();
         if (source instanceof ErrorListener) {
            ((ErrorListener)source).errorNotification(throwable);
         }
      }

   }

   public void shutdown() {
      DelegatingKafkaSource delegatingSource = this.delegatingKafkaSource;
      if (delegatingSource != null) {
         Source source = delegatingSource.getSource();
         if (source instanceof ClusterSource) {
            ((ClusterSource)source).shutdown();
         }
      }

   }

   private KafkaConfigBean convertToKafkaConfigBean(MapRStreamsSourceConfigBean maprstreamsSourceConfigBean) {
      KafkaConfigBean kafkaConfigBean = new KafkaConfigBean();
      kafkaConfigBean.dataFormat = maprstreamsSourceConfigBean.dataFormat;
      kafkaConfigBean.dataFormatConfig = maprstreamsSourceConfigBean.dataFormatConfig;
      kafkaConfigBean.consumerGroup = maprstreamsSourceConfigBean.consumerGroup;
      kafkaConfigBean.maxBatchSize = maprstreamsSourceConfigBean.maxBatchSize;
      kafkaConfigBean.produceSingleRecordPerMessage = maprstreamsSourceConfigBean.produceSingleRecordPerMessage;
      kafkaConfigBean.topic = maprstreamsSourceConfigBean.topic;
      kafkaConfigBean.maxWaitTime = maprstreamsSourceConfigBean.maxWaitTime;
      String autoOffsetReset = (String)maprstreamsSourceConfigBean.kafkaConsumerConfigs.get("auto.offset.reset");
      if (autoOffsetReset != null) {
         switch (autoOffsetReset) {
            case "earliest":
               kafkaConfigBean.kafkaAutoOffsetReset = KafkaAutoOffsetReset.EARLIEST;
               break;
            case "latest":
               kafkaConfigBean.kafkaAutoOffsetReset = KafkaAutoOffsetReset.LATEST;
               break;
            case "none":
               kafkaConfigBean.kafkaAutoOffsetReset = KafkaAutoOffsetReset.NONE;
               break;
            default:
               kafkaConfigBean.kafkaAutoOffsetReset = KafkaAutoOffsetReset.LATEST;
         }
      } else {
         kafkaConfigBean.kafkaAutoOffsetReset = KafkaAutoOffsetReset.LATEST;
      }

      kafkaConfigBean.kafkaConsumerConfigs = maprstreamsSourceConfigBean.kafkaConsumerConfigs;
      kafkaConfigBean.overrideConfigurations = maprstreamsSourceConfigBean.overrideConfigurations;
      kafkaConfigBean.timestampToSearchOffsets = 0L;
      kafkaConfigBean.timestampsEnabled = false;
      return kafkaConfigBean;
   }
}
