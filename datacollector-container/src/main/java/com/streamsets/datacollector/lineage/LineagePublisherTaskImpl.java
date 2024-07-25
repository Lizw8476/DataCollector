package com.streamsets.datacollector.lineage;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.LineagePublisherDefinition;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineagePublisher;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LineagePublisherTaskImpl extends AbstractTask implements LineagePublisherTask {
   private static final Logger LOG = LoggerFactory.getLogger(LineagePublisherTaskImpl.class);
   private final Configuration configuration;
   private final StageLibraryTask stageLibraryTask;
   @VisibleForTesting
   LineagePublisherRuntime publisherRuntime;
   private ArrayBlockingQueue eventQueue;
   private ExecutorService executorService;
   private EventQueueConsumer consumerRunnable;
   private Future consumerFuture;

   @Inject
   public LineagePublisherTaskImpl(Configuration configuration, StageLibraryTask stageLibraryTask) {
      super("Lineage Publisher Task");
      this.configuration = configuration;
      this.stageLibraryTask = stageLibraryTask;
   }

   public void publishEvent(LineageEvent event) {
      if (this.eventQueue != null) {
         this.eventQueue.add(event);
      }

   }

   protected void initTask() {
      String lineagePluginsConfig = this.configuration.get("lineage.publishers", null);
      if (StringUtils.isEmpty(lineagePluginsConfig)) {
         LOG.info("No publishers configured");
      } else {
         String[] lineagePlugins = lineagePluginsConfig.split(",");
         if (lineagePlugins.length != 1) {
            throw new IllegalStateException("Only one lineage publisher is supported at the moment");
         } else {
            String publisherName = lineagePlugins[0];
            LineagePublisherDefinition def = this.getDefinition(publisherName);
            LOG.info("Using lineage publisher named {} (backed by {}::{})", new Object[]{publisherName, def.getLibraryDefinition() == null ? "none" : def.getLibraryDefinition().getName(), def.getName()});
            this.createAndInitializeRuntime(def, publisherName);
            int size = this.configuration.get("lineage.queue.size", 100);
            this.eventQueue = new ArrayBlockingQueue(size);
            this.executorService = Executors.newSingleThreadExecutor();
            this.consumerRunnable = new EventQueueConsumer();
         }
      }
   }

   protected void runTask() {
      if (this.executorService != null) {
         this.consumerFuture = this.executorService.submit(this.consumerRunnable);
      }

   }

   protected void stopTask() {
      if (this.consumerFuture != null) {
         this.consumerRunnable.continueRunning = false;

         try {
            this.consumerFuture.get();
         } catch (ExecutionException | InterruptedException var2) {
            LOG.error("Exception while stopping consumer thread", var2);
         }
      }

      if (this.executorService != null) {
         this.executorService.shutdown();
      }

      if (this.eventQueue != null) {
         List drainedEvents = new ArrayList();
         this.eventQueue.drainTo(drainedEvents);
         this.publisherRuntime.publishEvents(drainedEvents);
      }

      if (this.publisherRuntime != null) {
         this.publisherRuntime.destroy();
      }

   }

   protected LineagePublisherDefinition getDefinition(String name) {
      String defConfig = LineagePublisherConstants.configDef(name);
      String publisherDefinition = this.configuration.get(defConfig, null);
      if (StringUtils.isEmpty(publisherDefinition)) {
         throw new IllegalArgumentException(Utils.format("Missing definition '{}'", new Object[]{defConfig}));
      } else {
         String[] lineagePluginDefs = publisherDefinition.split("::");
         if (lineagePluginDefs.length != 2) {
            throw new IllegalStateException(Utils.format("Invalid definition '{}', expected $libraryName::$publisherName", new Object[]{publisherDefinition}));
         } else {
            LineagePublisherDefinition def = this.stageLibraryTask.getLineagePublisherDefinition(lineagePluginDefs[0], lineagePluginDefs[1]);
            if (def == null) {
               throw new IllegalStateException(Utils.format("Can't find publisher '{}'", new Object[]{publisherDefinition}));
            } else {
               return def;
            }
         }
      }
   }

   private void createAndInitializeRuntime(LineagePublisherDefinition def, String name) {
      LineagePublisher publisher = this.instantiateLineagePublisher(def);
      this.publisherRuntime = new LineagePublisherRuntime(def, publisher);
      LineagePublisherContext context = new LineagePublisherContext(name, this.configuration);

      List issues;
      try {
         issues = this.publisherRuntime.init(context);
      } catch (Throwable var8) {
         LOG.error("Failed initializing lineage publisher: {}", var8.toString(), var8);
         throw new RuntimeException("Failed initializing lineage publisher", var8);
      }

      if (!issues.isEmpty()) {
         Iterator var6 = issues.iterator();

         while(var6.hasNext()) {
            LineagePublisher.ConfigIssue issue = (LineagePublisher.ConfigIssue)var6.next();
            LOG.error("Lineage init issue: {}", issue);
         }

         throw new RuntimeException(Utils.format("Can't initialize lineage publisher ({} issues)", new Object[]{issues.size()}));
      }
   }

   private LineagePublisher instantiateLineagePublisher(LineagePublisherDefinition def) {
      ClassLoader previousClassLoader = Thread.currentThread().getContextClassLoader();

      LineagePublisher var3;
      try {
         Thread.currentThread().setContextClassLoader(def.getClassLoader());
         var3 = (LineagePublisher)def.getKlass().newInstance();
      } catch (InstantiationException | IllegalAccessException var7) {
         LOG.error("Can't instantiate publisher", var7);
         throw new RuntimeException("Can't instantiate publisher", var7);
      } finally {
         Thread.currentThread().setContextClassLoader(previousClassLoader);
      }

      return var3;
   }

   private class EventQueueConsumer implements Runnable {
      boolean continueRunning;

      private EventQueueConsumer() {
         this.continueRunning = true;
      }

      public void run() {
         LineagePublisherTaskImpl.LOG.info("Starting lineage event consumer");
         Thread.currentThread().setName("Lineage Publisher Consumer");

         while(this.continueRunning) {
            List drainedEvents = new ArrayList();

            LineageEvent event;
            try {
               event = (LineageEvent)LineagePublisherTaskImpl.this.eventQueue.poll(1L, TimeUnit.SECONDS);
            } catch (InterruptedException var5) {
               LineagePublisherTaskImpl.LOG.info("Consumer thread interrupted while waiting for events to show up");
               continue;
            }

            if (event != null) {
               drainedEvents.add(event);
               LineagePublisherTaskImpl.this.eventQueue.drainTo(drainedEvents);
               LineagePublisherTaskImpl.LOG.debug("Consuming {} lineage events", drainedEvents.size());

               try {
                  LineagePublisherTaskImpl.this.publisherRuntime.publishEvents(drainedEvents);
               } catch (Throwable var4) {
                  LineagePublisherTaskImpl.LOG.error("Failed to publish events", var4);
               }
            }
         }

         LineagePublisherTaskImpl.LOG.info("Lineage event consumer finished");
      }

      // $FF: synthetic method
      EventQueueConsumer(Object x1) {
         this();
      }
   }
}
