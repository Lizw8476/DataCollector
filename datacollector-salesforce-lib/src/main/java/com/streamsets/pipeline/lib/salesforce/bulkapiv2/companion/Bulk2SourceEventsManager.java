package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.salesforce.Bulk2SourceConfigBean;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2SourceEventsManager {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2SourceEventsManager.class);
   private final Bulk2SourceConfigBean configuration;
   private PushSource.Context stageContext;
   public final AtomicLong start = new AtomicLong(0L);
   public final AtomicLong end = new AtomicLong(0L);
   public final AtomicBoolean triggered = new AtomicBoolean(false);
   public final AtomicLong records = new AtomicLong(0L);

   public Bulk2SourceEventsManager(Bulk2SourceConfigBean configuration) {
      this.configuration = configuration;
   }

   public void handleEvents() {
      if (!this.triggered.get()) {
         LOG.info("Triggering no-more-data event");
         this.generateNoMoreDataEvent();
      }

   }

   public void generateNoMoreDataEvent() {
      BatchContext batchContext = this.stageContext.startBatch();
      NoMoreDataEvent.EVENT_CREATOR.create(this.stageContext, batchContext).with("record-count", this.records.get()).createAndSend();
      LOG.info("Generating no-more-data event: {}", this.records.get());
      this.stageContext.processBatch(batchContext);
      this.triggered.set(true);
      this.records.set(0L);
   }

   public Stage.Context getStageContext() {
      return this.stageContext;
   }

   public void setStageContext(PushSource.Context stageContext) {
      this.stageContext = stageContext;
   }
}
