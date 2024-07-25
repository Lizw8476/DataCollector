package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.Label;
import org.apache.pulsar.client.api.MessageRoutingMode;

public enum PulsarPartitionType implements Label {
   SINGLE("Single", MessageRoutingMode.SinglePartition),
   ROUND_ROBIN("Round Robin", MessageRoutingMode.RoundRobinPartition);

   private final String label;
   private final MessageRoutingMode messageRoutingMode;

   private PulsarPartitionType(String label, MessageRoutingMode messageRoutingMode) {
      this.label = label;
      this.messageRoutingMode = messageRoutingMode;
   }

   public String getLabel() {
      return this.label;
   }

   public MessageRoutingMode getMessageRoutingMode() {
      return this.messageRoutingMode;
   }

   // $FF: synthetic method
   private static PulsarPartitionType[] $values() {
      return new PulsarPartitionType[]{SINGLE, ROUND_ROBIN};
   }
}
