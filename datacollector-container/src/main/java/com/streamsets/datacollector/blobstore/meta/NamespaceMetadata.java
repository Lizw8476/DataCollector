package com.streamsets.datacollector.blobstore.meta;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashMap;
import java.util.Map;

public class NamespaceMetadata {
   private final Map<String, ObjectMetadata> objects;

   public NamespaceMetadata() {
      this.objects = new HashMap();
   }

   @JsonCreator
   public NamespaceMetadata(@JsonProperty("objects") Map<String, ObjectMetadata> objects) {
      this.objects = objects;
   }

   @JsonIgnore
   public ObjectMetadata getOrCreateObject(String object) {
      return (ObjectMetadata)this.objects.computeIfAbsent(object, (ns) -> {
         return new ObjectMetadata();
      });
   }

   @JsonIgnore
   public void removeObject(String name) {
      this.objects.remove(name);
   }

   @JsonIgnore
   public ObjectMetadata getObject(String object) {
      return (ObjectMetadata)this.objects.get(object);
   }

   @JsonIgnore
   public Map<String, ObjectMetadata> getObjects() {
      return this.objects;
   }

   @JsonIgnore
   public boolean isEmpty() {
      return this.objects.isEmpty();
   }
}
