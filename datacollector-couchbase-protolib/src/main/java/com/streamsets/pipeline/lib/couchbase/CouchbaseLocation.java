package com.streamsets.pipeline.lib.couchbase;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jetbrains.annotations.NotNull;

public class CouchbaseLocation implements Comparable {
   public static final String COUCHBASE_DEFAULT = "_default";
   private final String bucket;
   private final String scope;
   private final String collection;

   public CouchbaseLocation(String bucket, String scope, String collection) {
      this.bucket = bucket;
      this.scope = scope;
      this.collection = collection;
   }

   public String getBucket() {
      return this.bucket;
   }

   public String getScope() {
      return this.scope;
   }

   public String getCollection() {
      return this.collection;
   }

   public int compareTo(@NotNull CouchbaseLocation location) {
      int compare = this.bucket.compareTo(location.bucket);
      compare = compare == 0 ? this.scope.compareTo(location.scope) : compare;
      return compare == 0 ? this.collection.compareTo(location.collection) : compare;
   }

   public boolean isAfter(@NotNull CouchbaseLocation location) {
      return this.compareTo(location) > 0;
   }

   public boolean isBefore(@NotNull CouchbaseLocation location) {
      return this.compareTo(location) < 0;
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else if (obj.getClass() != this.getClass()) {
         return false;
      } else {
         CouchbaseLocation couchbaseOffset = (CouchbaseLocation)obj;
         return this.getBucket().equals(couchbaseOffset.getBucket()) && this.getScope().equals(couchbaseOffset.getScope()) && this.getCollection().equals(couchbaseOffset.getCollection());
      }
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("bucket", this.bucket).append("scope", this.scope).append("collection", this.collection).toString();
   }

   public int hashCode() {
      return this.toString().hashCode();
   }
}
