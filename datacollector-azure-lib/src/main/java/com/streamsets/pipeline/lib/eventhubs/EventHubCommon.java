package com.streamsets.pipeline.lib.eventhubs;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.microsoft.azure.eventhubs.ConnectionStringBuilder;
import com.microsoft.azure.eventhubs.EventHubClient;
import com.microsoft.azure.eventhubs.EventHubException;
import com.microsoft.azure.eventhubs.TransportType;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class EventHubCommon {
   public static final String CONF_NAME_SPACE = "commonConf.namespaceName";
   private final EventHubConfigBean commonConf;
   private ScheduledExecutorService scheduledExecutorService;

   public EventHubCommon(EventHubConfigBean commonConf) {
      this.commonConf = commonConf;
   }

   public EventHubClient createEventHubClient(String threadNamePattern) throws IOException, EventHubException {
      ConnectionStringBuilder connStr = (new ConnectionStringBuilder()).setNamespaceName(this.commonConf.namespaceName).setEventHubName(this.commonConf.eventHubName).setSasKey(this.commonConf.sasKey.get()).setSasKeyName(this.commonConf.sasKeyName);
      if (this.commonConf.useWebSockets) {
         connStr.setTransportType(TransportType.AMQP_WEB_SOCKETS);
      }

      this.scheduledExecutorService = Executors.newSingleThreadScheduledExecutor((new ThreadFactoryBuilder()).setNameFormat(threadNamePattern).build());
      return EventHubClient.createFromConnectionStringSync(connStr.toString(), this.scheduledExecutorService);
   }

   public void close() {
      this.scheduledExecutorService.shutdownNow();
   }
}
