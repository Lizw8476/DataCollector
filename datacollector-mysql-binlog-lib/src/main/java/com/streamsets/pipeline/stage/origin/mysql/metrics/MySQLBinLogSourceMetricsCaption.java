package com.streamsets.pipeline.stage.origin.mysql.metrics;

public enum MySQLBinLogSourceMetricsCaption {
   CONNECT_TOTAL("Connect", MySQLBinLogSourceMetricsTitle.EVENTS_TOTAL_TITLE, 0),
   DISCONNECT_TOTAL("Disconnect", MySQLBinLogSourceMetricsTitle.EVENTS_TOTAL_TITLE, 1),
   CONNECTION_FAILURE_TOTAL("Connection Error", MySQLBinLogSourceMetricsTitle.EVENTS_TOTAL_TITLE, 2),
   COMMUNICATION_FAILURE_TOTAL("Communication Error", MySQLBinLogSourceMetricsTitle.EVENTS_TOTAL_TITLE, 3),
   EVENT_DESERIALIZATION_FAILURE_TOTAL("Deserialization Error", MySQLBinLogSourceMetricsTitle.EVENTS_TOTAL_TITLE, 4),
   CONNECT_PARTIAL("Connect", MySQLBinLogSourceMetricsTitle.EVENTS_PARTIAL_TITLE, 0),
   DISCONNECT_PARTIAL("Disconnect", MySQLBinLogSourceMetricsTitle.EVENTS_PARTIAL_TITLE, 1),
   CONNECTION_FAILURE_PARTIAL("Connection Error", MySQLBinLogSourceMetricsTitle.EVENTS_PARTIAL_TITLE, 2),
   COMMUNICATION_FAILURE_PARTIAL("Communication Error", MySQLBinLogSourceMetricsTitle.EVENTS_PARTIAL_TITLE, 3),
   EVENT_DESERIALIZATION_FAILURE_PARTIAL("Deserialization Error", MySQLBinLogSourceMetricsTitle.EVENTS_PARTIAL_TITLE, 4);

   private final MySQLBinLogSourceMetricsTitle type;
   private final String name;
   private final int order;

   private MySQLBinLogSourceMetricsCaption(String name, MySQLBinLogSourceMetricsTitle type, int order) {
      this.type = type;
      this.name = name;
      this.order = order;
   }

   public MySQLBinLogSourceMetricsTitle getType() {
      return this.type;
   }

   public String getName() {
      return this.name;
   }

   public int getOrder() {
      return this.order;
   }

   // $FF: synthetic method
   private static MySQLBinLogSourceMetricsCaption[] $values() {
      return new MySQLBinLogSourceMetricsCaption[]{CONNECT_TOTAL, DISCONNECT_TOTAL, CONNECTION_FAILURE_TOTAL, COMMUNICATION_FAILURE_TOTAL, EVENT_DESERIALIZATION_FAILURE_TOTAL, CONNECT_PARTIAL, DISCONNECT_PARTIAL, CONNECTION_FAILURE_PARTIAL, COMMUNICATION_FAILURE_PARTIAL, EVENT_DESERIALIZATION_FAILURE_PARTIAL};
   }
}
