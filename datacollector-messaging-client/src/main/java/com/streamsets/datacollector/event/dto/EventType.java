package com.streamsets.datacollector.event.dto;

import java.util.HashMap;
import java.util.Map;

public enum EventType {
   VALIDATE_PIPELINE(1000),
   SAVE_PIPELINE(1001),
   SAVE_RULES_PIPELINE(1002),
   START_PIPELINE(1003),
   STOP_PIPELINE(1004),
   RESET_OFFSET_PIPELINE(1005),
   DELETE_PIPELINE(1006),
   DELETE_HISTORY_PIPELINE(1007),
   PING_FREQUENCY_ADJUSTMENT(1008),
   STOP_DELETE_PIPELINE(1009),
   SSO_DISCONNECTED_MODE_CREDENTIALS(1010),
   SYNC_ACL(1011),
   BLOB_STORE(1012),
   BLOB_DELETE(1013),
   BLOB_DELETE_VERSION(1014),
   SAVE_CONFIGURATION(1015),
   PREVIEW_PIPELINE(1016),
   DYNAMIC_PREVIEW(1017),
   RESTART_ENGINE(1018),
   SHUTDOWN_ENGINE(1019),
   PREVIEW_CONNECTION(1020),
   STATUS_PIPELINE(2000),
   SDC_INFO_EVENT(2001),
   STATUS_MULTIPLE_PIPELINES(2002),
   SDC_PROCESS_METRICS_EVENT(2003),
   ACK_EVENT(5000);

   private final int value;
   private static final Map intToTypeMap = new HashMap();

   private EventType(int value) {
      this.value = value;
   }

   public int getValue() {
      return this.value;
   }

   public static EventType fromValue(int x) {
      EventType eventType = (EventType)intToTypeMap.get(x);
      return eventType;
   }

   // $FF: synthetic method
   private static EventType[] $values() {
      return new EventType[]{VALIDATE_PIPELINE, SAVE_PIPELINE, SAVE_RULES_PIPELINE, START_PIPELINE, STOP_PIPELINE, RESET_OFFSET_PIPELINE, DELETE_PIPELINE, DELETE_HISTORY_PIPELINE, PING_FREQUENCY_ADJUSTMENT, STOP_DELETE_PIPELINE, SSO_DISCONNECTED_MODE_CREDENTIALS, SYNC_ACL, BLOB_STORE, BLOB_DELETE, BLOB_DELETE_VERSION, SAVE_CONFIGURATION, PREVIEW_PIPELINE, DYNAMIC_PREVIEW, RESTART_ENGINE, SHUTDOWN_ENGINE, PREVIEW_CONNECTION, STATUS_PIPELINE, SDC_INFO_EVENT, STATUS_MULTIPLE_PIPELINES, SDC_PROCESS_METRICS_EVENT, ACK_EVENT};
   }

   static {
      EventType[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         EventType eventType = var0[var2];
         intToTypeMap.put(eventType.value, eventType);
      }

   }
}
