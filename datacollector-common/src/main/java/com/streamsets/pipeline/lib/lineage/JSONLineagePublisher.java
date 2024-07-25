package com.streamsets.pipeline.lib.lineage;

import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineagePublisher;
import com.streamsets.pipeline.api.lineage.LineagePublisherDef;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.apache.commons.lang3.function.TriFunction;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@LineagePublisherDef(
   label = "json",
   description = "Stores events in a JSON format to disk"
)
public class JSONLineagePublisher implements LineagePublisher {
   private static final Logger LOG = LoggerFactory.getLogger(JSONLineagePublisher.class);
   private static final String PROPERTY_OUTPUT_DIR = "outputDir";
   private String outputDir;
   private static final String PROPERTY_SAVE_INTERVAL = "saveInterval";
   private static final int MIN_SAVE_INTERVAL = 100;
   private int saveInterval = 60000;
   private final ScheduledExecutorService saveFilesExecutor = Executors.newSingleThreadScheduledExecutor();
   private ScheduledFuture saveFilesTask = null;
   private final Map<String, PipelineData> pipelines = new HashMap();
   private static final List<SubscriberFunc> subscribers = new ArrayList();

   public List init(LineagePublisher.Context context) {
      List issues = new ArrayList();
      this.outputDir = context.getConfig("outputDir");
      if (this.outputDir == null) {
         LOG.error(Errors.JSON_03.getMessage(), "outputDir");
         issues.add(context.createConfigIssue(Errors.JSON_03, new Object[]{"outputDir"}));
      } else {
         try {
            Files.createDirectories(Paths.get(this.outputDir));
         } catch (IOException var6) {
            LOG.error(Errors.JSON_01.getMessage(), this.outputDir, var6.getMessage());
            issues.add(context.createConfigIssue(Errors.JSON_01, new Object[]{this.outputDir, var6.getMessage()}));
         }
      }

      String saveIntervalStr = context.getConfig("saveInterval");
      if (saveIntervalStr != null) {
         try {
            this.saveInterval = Integer.valueOf(saveIntervalStr);
         } catch (NumberFormatException var5) {
            LOG.error(Errors.JSON_05.getMessage(), saveIntervalStr, var5.getMessage());
            issues.add(context.createConfigIssue(Errors.JSON_05, new Object[]{saveIntervalStr, var5.getMessage()}));
         }
      }

      if (!issues.isEmpty()) {
         return issues;
      } else {
         if (this.saveInterval >= 0) {
            this.saveInterval = Integer.max(this.saveInterval, 100);
            this.saveFilesTaskInit();
         }

         JSONLineageClient.init();
         return issues;
      }
   }

   public boolean publishEvents(List events) {
      boolean status = true;
      long lockTimeoutMilis = 10000L;
      this.saveFilesTaskCheck();
      Iterator var5 = events.iterator();

      while(var5.hasNext()) {
         LineageEvent event = (LineageEvent)var5.next();
         String pipelineId = event.getPipelineId();
         PipelineData data;
         JSONObject asset;
         if (!this.pipelines.containsKey(pipelineId)) {
            asset = new JSONObject();
            JSONArray assets = new JSONArray();
            asset.put("specificAttributes", (new JSONObject()).put("assets", assets));
            String fileName = pipelineId + "_" + event.getPipelineStartTime() + ".json";
            Path fullPath = Paths.get(this.outputDir, fileName);
            data = new PipelineData(fullPath, asset, assets);
            this.pipelines.put(pipelineId, data);
         } else {
            data = (PipelineData)this.pipelines.get(pipelineId);
         }

         asset = new JSONObject();

         try {
            boolean lockStatus = false;

            while(!lockStatus) {
               lockStatus = data.getWriteLock().tryLock(10000L, TimeUnit.MILLISECONDS);
               if (!lockStatus) {
                  LOG.warn(Errors.JSON_04.getMessage(), 10000L, "ms");
               }
            }
         } catch (InterruptedException var13) {
            LOG.error(Errors.JSON_06.getMessage(), new Object[]{event.getEventType().getLabel(), pipelineId, var13});
            data.getWriteLock().unlock();
            Thread.currentThread().interrupt();
            status = false;
            break;
         }

         for (SubscriberFunc func : subscribers) {
            func.apply(event, data.getRoot(), asset);
         }
         data.getAssets().put(asset);
         data.setSaved(false);
         data.getWriteLock().unlock();
         if (event.getEventType() == LineageEventType.STOP) {
            status &= data.writeRootToFile();
            this.pipelines.remove(pipelineId);
         }
      }

      return status;
   }

   public void destroy() {
      this.saveFilesTask = null;
      this.saveFilesExecutor.shutdownNow();
      this.saveFiles();
   }

   public static void subscribe(SubscriberFunc function) {
      subscribers.add(function);
   }

   private void saveFilesTaskInit() {
      this.saveFilesTask = this.saveFilesExecutor.scheduleWithFixedDelay(this::saveFiles, (long)this.saveInterval, (long)this.saveInterval, TimeUnit.MILLISECONDS);
   }

   private void saveFilesTaskCheck() {
      if (this.saveFilesTask != null && this.saveFilesTask.isDone() && !this.saveFilesExecutor.isShutdown()) {
         this.saveFilesTaskInit();
      }

   }

   private void saveFiles() {
      this.pipelines.values().forEach(PipelineData::writeRootToFile);
   }

   interface SubscriberFunc extends TriFunction {
   }
}
