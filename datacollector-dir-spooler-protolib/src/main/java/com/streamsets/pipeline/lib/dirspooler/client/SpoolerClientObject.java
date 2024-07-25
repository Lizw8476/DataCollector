package com.streamsets.pipeline.lib.dirspooler.client;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class SpoolerClientObject {
   private final String key;
   private final String location;
   private final long size;
   private final Date modifiedDate;
   private final boolean isDirectory;
   private final String eTag;
   Map metadata;
   Map customMetadata;

   public SpoolerClientObject(String key, String location, long size, Date modifiedDate, String eTag, boolean isDirectory) {
      this.key = key;
      this.location = location;
      this.size = size;
      this.modifiedDate = modifiedDate;
      this.eTag = eTag;
      this.isDirectory = isDirectory;
      this.metadata = new HashMap();
      this.customMetadata = new HashMap();
   }

   public String getKey() {
      return this.key;
   }

   public String getLocation() {
      return this.location;
   }

   public Date getLastModified() {
      return this.modifiedDate;
   }

   public long getSize() {
      return this.size;
   }

   public void addMetadata(Map metadata) {
      Map var10001 = this.metadata;
      Objects.requireNonNull(var10001);
      metadata.forEach(var10001::putIfAbsent);
   }

   public String getETag() {
      return this.eTag;
   }

   public boolean isDirectory() {
      return this.isDirectory;
   }

   public Map getMetadata() {
      return this.metadata;
   }

   public void addCustomMetadata(Map customMetadata) {
      Map var10001 = this.customMetadata;
      Objects.requireNonNull(var10001);
      customMetadata.forEach(var10001::putIfAbsent);
   }

   public Map getCustomMetadata() {
      return this.customMetadata;
   }

   public Map getCompleteMetadata() {
      Map completeMetadata = new HashMap(this.metadata);
      Map var10000 = this.customMetadata;
      Objects.requireNonNull(completeMetadata);
      var10000.forEach(completeMetadata::putIfAbsent);
      return completeMetadata;
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else if (obj.getClass() != this.getClass()) {
         return false;
      } else {
         SpoolerClientObject object = (SpoolerClientObject)obj;
         return this.getLocation().equals(object.getLocation()) && this.getKey().equals(object.getKey()) && this.getETag().equals(object.getETag());
      }
   }

   public int hashCode() {
      return this.toString().hashCode();
   }
}
