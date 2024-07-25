package com.streamsets.pipeline.lib.couchbase;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.pipeline.api.Field;

public class CouchbaseDocument {
   private final Field data;
   private final long cas;
   private final int expiration;
   private final int flags;
   private final String id;
   private final String keyspace;
   private final String type;

   private CouchbaseDocument(Field data, long cas, int expiration, int flags, String id, String keyspace, String type) {
      this.data = data;
      this.cas = cas;
      this.expiration = expiration;
      this.flags = flags;
      this.id = id;
      this.keyspace = keyspace;
      this.type = type;
   }

   @JsonIgnore
   public Field getData() {
      return this.data;
   }

   @JsonIgnore
   public long getCas() {
      return this.cas;
   }

   @JsonIgnore
   public int getExpiration() {
      return this.expiration;
   }

   @JsonIgnore
   public int getFlags() {
      return this.flags;
   }

   @JsonIgnore
   public String getId() {
      return this.id;
   }

   @JsonIgnore
   public String getKeyspace() {
      return this.keyspace;
   }

   @JsonIgnore
   public String getType() {
      return this.type;
   }

   // $FF: synthetic method
   CouchbaseDocument(Field x0, long x1, int x2, int x3, String x4, String x5, String x6, Object x7) {
      this(x0, x1, x2, x3, x4, x5, x6);
   }

   public static class Builder {
      private Field data;
      private long cas;
      private int expiration;
      private int flags;
      private String id;
      private String keyspace;
      private String type;

      public Builder data(Field data) {
         this.data = data;
         return this;
      }

      public Builder cas(long cas) {
         this.cas = cas;
         return this;
      }

      public Builder expiration(int expiration) {
         this.expiration = expiration;
         return this;
      }

      public Builder flags(int flags) {
         this.flags = flags;
         return this;
      }

      public Builder id(String id) {
         this.id = id;
         return this;
      }

      public Builder keyspace(String keyspace) {
         this.keyspace = keyspace;
         return this;
      }

      public Builder type(String type) {
         this.type = type;
         return this;
      }

      public CouchbaseDocument build() {
         return new CouchbaseDocument(this.data, this.cas, this.expiration, this.flags, this.id, this.keyspace, this.type);
      }
   }
}
