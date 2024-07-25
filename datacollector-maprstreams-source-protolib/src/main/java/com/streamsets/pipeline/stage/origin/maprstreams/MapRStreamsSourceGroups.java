package com.streamsets.pipeline.stage.origin.maprstreams;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MapRStreamsSourceGroups implements Label {
   MAPR_STREAMS("MapR Streams"),
   DATA_FORMAT("Data Format");

   private final String label;

   private MapRStreamsSourceGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MapRStreamsSourceGroups[] $values() {
      return new MapRStreamsSourceGroups[]{MAPR_STREAMS, DATA_FORMAT};
   }
}
