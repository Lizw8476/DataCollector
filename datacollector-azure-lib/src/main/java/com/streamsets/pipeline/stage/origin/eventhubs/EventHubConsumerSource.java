package com.streamsets.pipeline.stage.origin.eventhubs;

import com.microsoft.azure.eventhubs.ConnectionStringBuilder;
import com.microsoft.azure.eventhubs.EventHubClient;
import com.microsoft.azure.eventhubs.EventHubRuntimeInformation;
import com.microsoft.azure.eventhubs.TransportType;
import com.microsoft.azure.eventprocessorhost.EventProcessorHost;
import com.microsoft.azure.eventprocessorhost.EventProcessorOptions;
import com.microsoft.azure.eventprocessorhost.ExceptionReceivedEventArgs;
import com.microsoft.azure.eventprocessorhost.IEventProcessor;
import com.microsoft.azure.eventprocessorhost.IEventProcessorFactory;
import com.microsoft.azure.eventprocessorhost.PartitionContext;
import com.microsoft.azure.eventprocessorhost.EventProcessorHost.EventProcessorHostBuilder;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.lib.eventhubs.Errors;
import com.streamsets.pipeline.lib.eventhubs.EventHubCommon;
import com.streamsets.pipeline.lib.eventhubs.EventHubConfigBean;
import com.streamsets.pipeline.lib.eventhubs.Groups;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventHubConsumerSource implements PushSource, IEventProcessorFactory, Consumer {
   private static final Logger LOG = LoggerFactory.getLogger(EventHubConsumerSource.class);
   private final EventHubConfigBean commonConf;
   private EventHubConsumerConfigBean consumerConfigBean;
   private EventHubCommon eventHubCommon;
   private DataParserFactory parserFactory;
   private PushSource.Context context;
   private AtomicLong counter = new AtomicLong();
   private BlockingQueue errorQueue;
   private List errorList;

   EventHubConsumerSource(EventHubConfigBean commonConf, EventHubConsumerConfigBean consumerConfigBean) {
      this.commonConf = commonConf;
      this.consumerConfigBean = consumerConfigBean;
      this.eventHubCommon = new EventHubCommon(commonConf);
   }

   public int getNumberOfThreads() {
      return this.consumerConfigBean.maxThreads;
   }

   public List init(Stage.Info info, PushSource.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.consumerConfigBean.dataFormatConfig.stringBuilderPoolSize = this.getNumberOfThreads();
      this.consumerConfigBean.dataFormatConfig.init(context, this.consumerConfigBean.dataFormat, Groups.DATA_FORMAT.name(), "dataFormatConfig", DataFormatConstants.MAX_OVERRUN_LIMIT, issues);
      this.parserFactory = this.consumerConfigBean.dataFormatConfig.getParserFactory();
      this.errorQueue = new ArrayBlockingQueue(100);
      this.errorList = new ArrayList(100);
      if (issues.size() == 0) {
         try {
            EventHubClient ehClient = this.eventHubCommon.createEventHubClient("event-hub-consumer-pool-%d");
            EventHubRuntimeInformation ehInfo = (EventHubRuntimeInformation)ehClient.getRuntimeInformation().get();
            ehClient.close().get();
         } catch (Exception var6) {
            issues.add(context.createConfigIssue(Groups.EVENT_HUB.toString(), "commonConf.namespaceName", Errors.EVENT_HUB_02, new Object[]{var6.getMessage()}));
         }
      }

      return issues;
   }

   public void produce(Map map, int maxBatchSize) throws StageException {
      List eventProcessorHostList = new ArrayList();

      try {
         ConnectionStringBuilder eventHubConnectionString = (new ConnectionStringBuilder()).setNamespaceName(this.commonConf.namespaceName).setEventHubName(this.commonConf.eventHubName).setSasKey(this.commonConf.sasKey.get()).setSasKeyName(this.commonConf.sasKeyName);
         if (this.commonConf.useWebSockets) {
            eventHubConnectionString.setTransportType(TransportType.AMQP_WEB_SOCKETS);
         }

         String storageConnectionString = "DefaultEndpointsProtocol=https;AccountName=" + this.consumerConfigBean.storageAccountName + ";AccountKey=" + this.consumerConfigBean.storageAccountKey.get();

         for(int i = 0; i < this.consumerConfigBean.maxThreads; ++i) {
            EventProcessorHost eventProcessorHost = EventProcessorHostBuilder.newBuilder(this.consumerConfigBean.hostNamePrefix + i, this.consumerConfigBean.consumerGroup).useAzureStorageCheckpointLeaseManager(storageConnectionString, this.consumerConfigBean.storageContainerName, null).useEventHubConnectionString(eventHubConnectionString.toString(), this.commonConf.eventHubName).build();
            EventProcessorOptions eventProcessorOptions = new EventProcessorOptions();
            eventProcessorOptions.setExceptionNotification(this);
            eventProcessorHost.registerEventProcessorFactory(this, eventProcessorOptions);
            eventProcessorHostList.add(eventProcessorHost);
         }

         while(!this.context.isStopped()) {
            this.dispatchHttpReceiverErrors(100L);
         }
      } catch (Exception var12) {
         throw new StageException(Errors.EVENT_HUB_02, new Object[]{var12, var12});
      } finally {
         eventProcessorHostList.forEach((eventProcessorHostx) -> {
            CompletableFuture hostShutdown = eventProcessorHostx.unregisterEventProcessor();

            try {
               hostShutdown.get();
            } catch (ExecutionException | InterruptedException var3) {
               LOG.error(Errors.EVENT_HUB_03.getMessage(), var3.toString(), var3);
            }

         });
      }

   }

   private void dispatchHttpReceiverErrors(long intervalMillis) {
      if (intervalMillis > 0L) {
         try {
            Thread.sleep(intervalMillis);
         } catch (InterruptedException var5) {
         }
      }

      this.errorList.clear();
      this.errorQueue.drainTo(this.errorList);
      Iterator var3 = this.errorList.iterator();

      while(var3.hasNext()) {
         Exception exception = (Exception)var3.next();
         this.context.reportError(exception);
      }

   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

   }

   public IEventProcessor createEventProcessor(PartitionContext partitionContext) throws Exception {
      return new EventHubProcessor(this.context, this.parserFactory, this.errorQueue, this.counter);
   }

   public void accept(ExceptionReceivedEventArgs ex) {
      LOG.error("Host " + ex.getHostname() + " received general error notification during " + ex.getAction() + ": " + ex.getException().toString());
      this.errorQueue.offer(ex.getException());
   }
}
