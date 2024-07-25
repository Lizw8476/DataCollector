package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.Label;

public enum MongoDBConnectionGroups implements Label {
   MONGODB("MongoDB"),
   CREDENTIALS("Credentials"),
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
      return new MongoDBConnectionGroups[]{MONGODB, CREDENTIALS, ADVANCED};
   }
}
