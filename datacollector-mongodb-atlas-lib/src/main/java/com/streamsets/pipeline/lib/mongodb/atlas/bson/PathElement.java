package com.streamsets.pipeline.lib.mongodb.atlas.bson;

public class PathElement {
   public String path;
   public String expandedPath;
   public String value;
   public String dataType;
   public boolean isArray;
   public String identifier;
   public String filterField;
   public String filterValue;

   public PathElement(String val) {
      this.value = val;
   }
}
