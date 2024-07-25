package com.streamsets.pipeline.stage.origin.kafka;

public class ClusterKafkaSourceFactory extends KafkaSourceFactory {
   private static final String CLUSTER_MODE_CLASS = "com.streamsets.pipeline.stage.origin.kafka.cluster.ClusterKafkaSource";

   public ClusterKafkaSourceFactory(KafkaConfigBean conf) {
      super(conf);
   }

   public BaseKafkaSource create() {
      try {
         Class clusterModeClazz = Class.forName("com.streamsets.pipeline.stage.origin.kafka.cluster.ClusterKafkaSource");
         return (BaseKafkaSource)clusterModeClazz.getConstructor(KafkaConfigBean.class).newInstance(this.conf);
      } catch (Exception var2) {
         throw new IllegalStateException("Exception while invoking kafka instance in cluster mode: " + var2, var2);
      }
   }
}
