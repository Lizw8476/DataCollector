package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum TimePartitionType implements Label {
   HOUR("Hour"),
   DAY("Day"),
   MONTH("Month"),
   YEAR("Year");

   private final String label;

   private TimePartitionType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TimePartitionType[] $values() {
      return new TimePartitionType[]{HOUR, DAY, MONTH, YEAR};
   }
}
