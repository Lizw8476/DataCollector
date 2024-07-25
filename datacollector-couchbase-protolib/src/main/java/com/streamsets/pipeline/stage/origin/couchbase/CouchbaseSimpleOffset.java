package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jetbrains.annotations.NotNull;

public class CouchbaseSimpleOffset implements Comparable {
   @JsonIncluded
   private long size = 0L;
   @JsonIncluded
   private long offset = 0L;
   @JsonIncluded
   private String bucket = "";
   @JsonIncluded
   private String scope = "";
   @JsonIncluded
   private String collection = "";
   @JsonIncluded
   private String whereClause = "";
   @JsonIncluded
   private String orderByClause = "";
   @JsonIncluded
   private final Map unprocessedOffsets = new HashMap();
   private CouchbaseLocationSelect location;

   public CouchbaseSimpleOffset setLocation(@NotNull CouchbaseLocationSelect location) {
      this.location = location;
      this.bucket = location.getBucket();
      this.scope = location.getScope();
      this.collection = location.getCollection();
      this.whereClause = location.getWhereClause();
      this.orderByClause = location.getOrderByClause();
      return this;
   }

   public boolean finished() {
      return !this.hasMoreData() && this.unprocessedOffsets.isEmpty();
   }

   public CouchbaseSimpleOffset setSize(long size) {
      this.size = size;
      return this;
   }

   public CouchbaseSimpleOffset setOffset(long offset) {
      this.offset = offset;
      return this;
   }

   public void incrementOffset(long offsetIncrement) {
      this.offset += offsetIncrement;
   }

   public void addUnprocessedOffset(long offset, int size) {
      if (size > 0) {
         if (this.unprocessedOffsets.containsKey(offset)) {
            if ((Integer)this.unprocessedOffsets.get(offset) < size) {
               this.unprocessedOffsets.put(offset, size);
            }
         } else {
            this.unprocessedOffsets.put(offset, size);
         }
      }

   }

   public Map getUnprocessedOffsets() {
      return this.unprocessedOffsets;
   }

   public void removeUnprocessedOffset(long offset) {
      this.unprocessedOffsets.remove(offset);
   }

   public boolean hasMoreData() {
      return this.getRemainingOffset() > 0;
   }

   public int getRemainingOffset() {
      return (int)(this.size - this.offset);
   }

   public long getSize() {
      return this.size;
   }

   public long getOffset() {
      return this.offset;
   }

   public CouchbaseLocationSelect getLocation() {
      return this.location;
   }

   public void fromOffset(CouchbaseSimpleOffset offset) {
      CouchbaseLocationSelect fromOffsetLocation = offset.getLocation() == null ? new CouchbaseLocationSelect(offset.bucket, offset.scope, offset.collection, offset.whereClause, offset.orderByClause) : offset.getLocation();
      this.setSize(offset.getSize()).setOffset(offset.getOffset()).setLocation(fromOffsetLocation);
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("size", this.size).append("offset", this.offset).append("bucket", this.bucket).append("scope", this.scope).append("collection", this.collection).append("where", this.whereClause).append("orderBy", this.orderByClause).toString();
   }

   public int compareTo(@NotNull CouchbaseSimpleOffset offset) {
      int compare = this.location.compareTo(offset.location);
      compare = compare == 0 ? Long.compare(this.offset, offset.offset) : compare;
      return compare == 0 ? Long.compare(this.size, offset.size) : compare;
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else if (obj.getClass() != this.getClass()) {
         return false;
      } else {
         CouchbaseSimpleOffset couchbaseOffset = (CouchbaseSimpleOffset)obj;
         return this.getSize() == couchbaseOffset.getSize() && this.getOffset() == couchbaseOffset.getOffset() && this.getLocation().equals(couchbaseOffset.getLocation());
      }
   }

   public int hashCode() {
      return this.toString().hashCode();
   }
}
