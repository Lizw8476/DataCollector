package com.streamsets.datacollector.event.client.api;

import com.streamsets.datacollector.event.dto.Event;
import com.streamsets.datacollector.event.json.ClientEventJson;
import com.streamsets.datacollector.event.json.SDCMetricsJson;
import com.streamsets.datacollector.event.json.ServerEventJson;

import java.util.List;
import java.util.Map;

public interface EventClient {
   List<ServerEventJson> submit(
           String path,
           Map<String, String> queryParams,
           Map<String, String> headerParams,
           boolean compression,
           List<ClientEventJson> clientEventJson) throws EventException;

   void submit(
           String path,
           Map<String, String> queryParams,
           Map<String, String> headerParams,
           List<SDCMetricsJson> sdcMetricsJsons,
           long retryAttempts);

   void sendSyncEvents(String var1, Map var2, Map var3, Event var4, long var5);
}
