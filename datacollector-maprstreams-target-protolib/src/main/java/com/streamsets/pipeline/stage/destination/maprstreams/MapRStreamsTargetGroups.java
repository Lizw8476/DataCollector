package com.streamsets.pipeline.stage.destination.maprstreams;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MapRStreamsTargetGroups implements Label {
   MAPR_STREAMS("MapR Streams"),
   DATA_FORMAT("Data Format");

   private final String label;

   private MapRStreamsTargetGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MapRStreamsTargetGroups[] $values() {
      return new MapRStreamsTargetGroups[]{MAPR_STREAMS, DATA_FORMAT};
   }
}
