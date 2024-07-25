package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.RawSource;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DClusterSourceOffsetCommitter;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;

/** @deprecated */
@StageDef(
   version = 16,
   label = "Kafka Consumer",
   description = "Reads data from Kafka",
   execution = {ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.STANDALONE},
   libJarsRegex = {"spark-streaming-kafka.*", "kafka_\\d+.*", "kafka-clients-\\d+.*", "metrics-core-\\d+.*"},
   icon = "kafka.png",
   beta = true,
   recordsByRef = true,
   upgrader = KafkaSourceUpgrader.class,
   upgraderDef = "upgrader/KafkaDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_npx_xgf_vq",
   tags = {"Kafka", "Consumer"}
)
@Deprecated
@RawSource(
   rawSourcePreviewer = KafkaRawSourcePreviewer.class,
   mimeType = "*/*"
)
@ConfigGroups(KafkaOriginGroups.class)
@HideConfigs({"kafkaConfigBean.dataFormatConfig.compression", "kafkaConfigBean.dataFormatConfig.compressionLibrary"})
@GenerateResourceBundle
public class KafkaDSource extends DClusterSourceOffsetCommitter implements ErrorListener {
   @ConfigDefBean
   public KafkaConfigBean kafkaConfigBean;
   private DelegatingKafkaSource delegatingKafkaSource;

   protected Source createSource() {
      this.delegatingKafkaSource = new DelegatingKafkaSource(new StandaloneKafkaSourceFactory(this.kafkaConfigBean), new ClusterKafkaSourceFactory(this.kafkaConfigBean));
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
}
