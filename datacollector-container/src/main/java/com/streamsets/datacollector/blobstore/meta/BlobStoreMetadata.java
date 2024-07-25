package com.streamsets.datacollector.blobstore.meta;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashMap;
import java.util.Map;

public class BlobStoreMetadata {
   private int version;
   private final Map namespaces;

   public BlobStoreMetadata() {
      this.version = 1;
      this.namespaces = new HashMap();
   }

   @JsonCreator
   public BlobStoreMetadata(@JsonProperty("version") int version, @JsonProperty("namespaces") Map<String, NamespaceMetadata> namespaces) {
      this.version = version;
      this.namespaces = namespaces;
   }

   public int getVersion() {
      return this.version;
   }

   public Map getNamespaces() {
      return this.namespaces;
   }

   @JsonIgnore
   public NamespaceMetadata getOrCreateNamespace(String namespace) {
      return (NamespaceMetadata)this.namespaces.computeIfAbsent(namespace, (ns) -> {
         return new NamespaceMetadata();
      });
   }

   @JsonIgnore
   public NamespaceMetadata getNamespace(String namespace) {
      return (NamespaceMetadata)this.namespaces.get(namespace);
   }

   @JsonIgnore
   public void removeNamespace(String namespace) {
      this.namespaces.remove(namespace);
   }
}
