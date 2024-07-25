package com.streamsets.pipeline.lib.sampling;

import com.codahale.metrics.Timer;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.Sampler;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class RecordSampler implements Sampler {
   private final ProtoConfigurableEntity.Context stageContext;
   private List populationSet;
   private final boolean isOrigin;
   private final int sampleSize;
   private int recordCounter;
   private Set sampleSet;

   public RecordSampler(ProtoConfigurableEntity.Context stageContext, boolean isOrigin, int sampleSize, int populationSize) {
      this.stageContext = stageContext;
      this.isOrigin = isOrigin;
      this.sampleSize = sampleSize;
      if (sampleSize > 0) {
         this.sampleSet = new HashSet(sampleSize);
         this.populationSet = new ArrayList(populationSize);

         for(int i = 0; i < populationSize; ++i) {
            this.populationSet.add(i);
         }

         this.chooseSampleFromPopulation();
      }

   }

   public boolean sample(Record record) {
      boolean isSampled = false;
      if (this.isOrigin) {
         String sampled = record.getHeader().getAttribute("sdc.sampled.record");
         isSampled = null != sampled && "true".equals(sampled);
         if (isSampled) {
            this.updateTimer(record);
         }
      } else if (this.sampleSize > 0) {
         if (this.sampleSet.remove(this.recordCounter)) {
            this.updateRecordHeader(record);
            isSampled = true;
         }

         ++this.recordCounter;
         if (this.sampleSet.isEmpty()) {
            this.recordCounter = 0;
            this.chooseSampleFromPopulation();
         }
      }

      return isSampled;
   }

   private void chooseSampleFromPopulation() {
      if (this.sampleSize > 0) {
         Collections.shuffle(this.populationSet);
         this.sampleSet.clear();
         this.sampleSet.addAll(this.populationSet.subList(0, this.sampleSize));
      }

   }

   private void updateTimer(Record record) {
      long sampledTimeAtDest = Long.parseLong(record.getHeader().getAttribute("sdc.sampled.time"));
      long currentTime = System.currentTimeMillis();
      long timeSpentInOrigin = currentTime - sampledTimeAtDest;
      Timer timer = this.stageContext.getTimer("external.system.latency");
      if (null == timer) {
         timer = this.stageContext.createTimer("external.system.latency");
      }

      timer.update(timeSpentInOrigin, TimeUnit.MILLISECONDS);
   }

   @VisibleForTesting
   void updateRecordHeader(Record record) {
      record.getHeader().setAttribute("sdc.sampled.record", "true");
      record.getHeader().setAttribute("sdc.sampled.time", String.valueOf(System.currentTimeMillis()));
   }
}
