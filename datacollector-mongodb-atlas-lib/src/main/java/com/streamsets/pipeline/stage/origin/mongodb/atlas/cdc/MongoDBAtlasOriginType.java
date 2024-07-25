package com.streamsets.pipeline.stage.origin.mongodb.atlas.cdc;

import com.streamsets.pipeline.api.Label;

public enum MongoDBAtlasOriginType implements Label {
   CHANGE_STREAM("Change Stream"),
   OPLOG("Oplog Collection");

   private final String label;

   private MongoDBAtlasOriginType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MongoDBAtlasOriginType[] $values() {
      return new MongoDBAtlasOriginType[]{CHANGE_STREAM, OPLOG};
   }
}
