package com.streamsets.pipeline.stage.destination.mongodb.atlas;

import com.streamsets.pipeline.lib.mongodb.atlas.bson.PathMap;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MongoDBAtlasUniqueKey {
   public PathMap mongoPath;
   public PathMap recordPath;

   public MongoDBAtlasUniqueKey(@NotNull PathMap mongoPath, @Nullable PathMap recordPath) {
      this.mongoPath = mongoPath;
      this.recordPath = Objects.isNull(recordPath) ? mongoPath : recordPath;
   }

   public boolean identicalPaths() {
      return this.recordPath.equals(this.mongoPath);
   }
}
