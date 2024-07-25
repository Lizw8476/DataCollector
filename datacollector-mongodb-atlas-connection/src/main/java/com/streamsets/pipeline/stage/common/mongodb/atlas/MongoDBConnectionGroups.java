package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.Label;

public enum MongoDBConnectionGroups implements Label {
   CONNECTION("Connection"),
   CREDENTIALS("Credentials"),
   MONGODB_ATLAS("MongoDB"),
   ADVANCED("Advanced");

   private final String label;

   private MongoDBConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MongoDBConnectionGroups[] $values() {
      return new MongoDBConnectionGroups[]{CONNECTION, CREDENTIALS, MONGODB_ATLAS, ADVANCED};
   }
}
