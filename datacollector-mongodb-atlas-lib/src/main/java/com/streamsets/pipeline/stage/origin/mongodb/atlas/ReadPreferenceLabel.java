package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.mongodb.ReadPreference;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ReadPreferenceLabel implements Label {
   PRIMARY("Primary", ReadPreference.primary()),
   PRIMARY_PREFERRED("Primary Preferred", ReadPreference.primaryPreferred()),
   SECONDARY("Secondary", ReadPreference.secondary()),
   SECONDARY_PREFERRED("Secondary Preferred", ReadPreference.secondaryPreferred()),
   NEAREST("Nearest", ReadPreference.nearest());

   private final String label;
   private final ReadPreference readPreference;

   private ReadPreferenceLabel(String label, ReadPreference readPreference) {
      this.label = label;
      this.readPreference = readPreference;
   }

   public String getLabel() {
      return this.label;
   }

   public ReadPreference getReadPreference() {
      return this.readPreference;
   }

   // $FF: synthetic method
   private static ReadPreferenceLabel[] $values() {
      return new ReadPreferenceLabel[]{PRIMARY, PRIMARY_PREFERRED, SECONDARY, SECONDARY_PREFERRED, NEAREST};
   }
}
