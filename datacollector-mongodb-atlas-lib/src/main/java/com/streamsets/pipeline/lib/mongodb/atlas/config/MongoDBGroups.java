package com.streamsets.pipeline.lib.mongodb.atlas.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MongoDBGroups implements Label {
   CONNECTION("Connection"),
   CREDENTIALS("Credentials"),
   MONGODB_ATLAS("MongoDB"),
   ADVANCED("Advanced");

   private final String label;

   private MongoDBGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MongoDBGroups[] $values() {
      return new MongoDBGroups[]{CONNECTION, CREDENTIALS, MONGODB_ATLAS, ADVANCED};
   }
}
