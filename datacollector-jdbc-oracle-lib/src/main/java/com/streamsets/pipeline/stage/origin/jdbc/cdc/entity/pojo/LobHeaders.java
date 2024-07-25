package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import java.util.LinkedHashMap;

public class LobHeaders extends LinkedHashMap {
   private static final String COLUMN_KEY = "column";
   private static final String LENGTH_KEY = "length";
   private static final String OFFSET_KEY = "offset";
   private static final String OPERATION_KEY = "operation";

   public String getColumn() {
      return (String)this.get("column");
   }

   public boolean hasColumn() {
      return this.containsKey("column");
   }

   public void setColumn(String column) {
      this.put("column", column);
   }

   public String getLength() {
      return (String)this.get("length");
   }

   public boolean hasLength() {
      return this.containsKey("length");
   }

   public void setLength(String length) {
      this.put("length", length);
   }

   public String getOffset() {
      return (String)this.get("offset");
   }

   public boolean hasOffset() {
      return this.containsKey("offset");
   }

   public void setOffset(String offset) {
      this.put("offset", offset);
   }

   public String getOperation() {
      return (String)this.get("operation");
   }

   public boolean hasOperation() {
      return this.containsKey("operation");
   }

   public void setOperation(String operation) {
      this.put("operation", operation);
   }
}
