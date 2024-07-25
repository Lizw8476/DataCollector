package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import java.util.LinkedList;
import java.util.Objects;
import org.apache.commons.lang3.builder.ToStringBuilder;

public class OracleCDCOriginDictionary {
   @JsonIncluded
   private Long timestamp;
   @JsonIncluded
   private String identifier;
   @JsonIncluded
   private LinkedList tables = new LinkedList();

   public LinkedList getTables() {
      return this.tables;
   }

   public void setTables(LinkedList tables) {
      this.tables = tables;
   }

   public Long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(Long timestamp) {
      this.timestamp = timestamp;
   }

   public String getIdentifier() {
      return this.identifier;
   }

   public void setIdentifier(String identifier) {
      this.identifier = identifier;
   }

   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else if (other != null && this.getClass() == other.getClass()) {
         OracleCDCOriginDictionary that = (OracleCDCOriginDictionary)other;
         return this.timestamp.equals(that.timestamp) && this.identifier.equals(that.identifier);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.timestamp, this.identifier});
   }

   public String toString() {
      return (new ToStringBuilder(this)).append("timestamp", this.timestamp).append("identifier", this.identifier).append("tables", this.tables).toString();
   }
}
