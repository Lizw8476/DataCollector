package com.streamsets.datacollector.restapi.bean;

import java.util.List;

public class ConnectionsJson {
   private final String schemaVersion = "1";
   private List<ConnectionDefinitionJson> connections;

   public ConnectionsJson() {
   }

   public ConnectionsJson(List<ConnectionDefinitionJson> connections) {
      this.connections = connections;
   }

   public String getSchemaVersion() {
      return "1";
   }

   public List<ConnectionDefinitionJson> getConnections() {
      return this.connections;
   }

   public void setConnections(List connections) {
      this.connections = connections;
   }
}
