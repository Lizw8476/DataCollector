package com.streamsets.datacollector.blobstore.meta;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class ObjectMetadata {
   private final Map<Long, String> contentUuid;

   public ObjectMetadata() {
      this.contentUuid = new HashMap();
   }

   @JsonCreator
   public ObjectMetadata(@JsonProperty("contentUuid") Map<Long, String> contentUuid) {
      this.contentUuid = contentUuid;
   }

   @JsonIgnore
   public boolean containsVersion(long version) {
      return this.contentUuid.containsKey(version);
   }

   @JsonIgnore
   public void createContent(long version, String uuid) {
      this.contentUuid.put(version, uuid);
   }

   @JsonIgnore
   public String uuidForVersion(long version) {
      return (String)this.contentUuid.get(version);
   }

   @JsonIgnore
   public long latestVersion() {
      long version = Long.MIN_VALUE;
      Iterator var3 = this.contentUuid.keySet().iterator();

      while(var3.hasNext()) {
         Long v = (Long)var3.next();
         if (v > version) {
            version = v;
         }
      }

      return version;
   }

   @JsonIgnore
   public void removeVersion(long version) {
      this.contentUuid.remove(version);
   }

   @JsonIgnore
   public Set<Long> allVersions() {
      return new HashSet(this.contentUuid.keySet());
   }

   @JsonIgnore
   public boolean isEmpty() {
      return this.contentUuid.isEmpty();
   }
}
