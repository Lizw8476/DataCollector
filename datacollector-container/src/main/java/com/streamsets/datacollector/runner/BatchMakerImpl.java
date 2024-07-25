package com.streamsets.datacollector.runner;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Optional;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BatchMakerImpl implements BatchMaker {
   private static final Logger LOG = LoggerFactory.getLogger(BatchMakerImpl.class);
   private final StagePipe stagePipe;
   private final String instanceName;
   private final List outputLanes;
   private final String singleOutputLane;
   private final Map stageOutput;
   private final Map stageOutputSnapshot;
   private int recordAllowance;
   private int size;
   private boolean recordByRef;
   private Optional rateLimiterOptional;

   public BatchMakerImpl(StagePipe stagePipe, boolean keepSnapshot) {
      this(stagePipe, keepSnapshot, Integer.MAX_VALUE);
   }

   public BatchMakerImpl(StagePipe stagePipe, boolean keepSnapshot, int recordAllowance) {
      this.rateLimiterOptional = Optional.absent();
      this.stagePipe = stagePipe;
      this.instanceName = stagePipe.getStage().getInfo().getInstanceName();
      this.outputLanes = ImmutableList.copyOf(stagePipe.getStage().getConfiguration().getOutputLanes());
      this.singleOutputLane = this.outputLanes.size() == 1 ? (String)this.outputLanes.iterator().next() : null;
      this.stageOutput = new HashMap();
      this.stageOutputSnapshot = keepSnapshot ? new HashMap() : null;
      Iterator var4 = this.outputLanes.iterator();

      while(var4.hasNext()) {
         String outputLane = (String)var4.next();
         this.stageOutput.put(outputLane, new ArrayList());
         if (this.stageOutputSnapshot != null) {
            this.stageOutputSnapshot.put(outputLane, new ArrayList());
         }
      }

      this.recordAllowance = recordAllowance;
      this.recordByRef = !stagePipe.getStage().getContext().isPreview() && stagePipe.getStage().getDefinition().getRecordsByRef();
   }

   boolean isRecordByRef() {
      return this.recordByRef;
   }

   public StagePipe getStagePipe() {
      return this.stagePipe;
   }

   public List getLanes() {
      return this.outputLanes;
   }

   @VisibleForTesting
   RecordImpl getRecordForBatchMaker(Record record) {
      return this.recordByRef ? (RecordImpl)record : ((RecordImpl)record).clone();
   }

   public void addRecord(Record record, String... lanes) {
      if (this.recordAllowance-- == 0) {
         LOG.warn("The maximum number of records per batch in the origin has been exceeded.");
      }

      Preconditions.checkNotNull(record, "record cannot be null");
      RecordImpl recordCopy = this.getRecordForBatchMaker(record);
      recordCopy.addStageToStagePath(this.instanceName);
      recordCopy.createTrackingId();
      if (recordCopy.isInitialRecord()) {
         RecordImpl recordSource = recordCopy.clone();
         recordCopy.getHeader().setSourceRecord(recordSource);
         recordCopy.setInitialRecord(false);
      }

      if (this.getStagePipe().getStage().getDefinition().getType() == StageType.SOURCE && this.rateLimiterOptional.isPresent()) {
         ((RateLimiter)this.rateLimiterOptional.get()).acquire();
      }

      int var5;
      int var6;
      String lane;
      String[] var9;
      if (lanes.length == 0) {
         Preconditions.checkArgument(this.outputLanes.size() == 1, Utils.formatL("No stream has been specified and the stage '{}' has multiple output streams '{}'", new Object[]{this.instanceName, this.outputLanes}));
         ((List)this.stageOutput.get(this.singleOutputLane)).add(recordCopy);
      } else {
         if (lanes.length > 1) {
            Set laneSet = ImmutableSet.copyOf(lanes);
            Preconditions.checkArgument(laneSet.size() == lanes.length, Utils.formatL("Specified streams cannot have duplicates '{}'", new Object[]{laneSet}));
         }

         var9 = lanes;
         var5 = lanes.length;

         for(var6 = 0; var6 < var5; ++var6) {
            lane = var9[var6];
            Preconditions.checkArgument(this.outputLanes.contains(lane), Utils.formatL("Invalid output stream '{}' for stage '{}', available streams '{}'", new Object[]{lane, this.instanceName, this.outputLanes}));
            ((List)this.stageOutput.get(lane)).add(recordCopy);
         }
      }

      if (this.stageOutputSnapshot != null) {
         recordCopy = recordCopy.clone();
         if (lanes.length == 0) {
            ((List)this.stageOutputSnapshot.get(this.singleOutputLane)).add(recordCopy);
         } else {
            var9 = lanes;
            var5 = lanes.length;

            for(var6 = 0; var6 < var5; ++var6) {
               lane = var9[var6];
               ((List)this.stageOutputSnapshot.get(lane)).add(recordCopy);
            }
         }
      }

      ++this.size;
   }

   public Map getStageOutput() {
      return this.stageOutput;
   }

   public Map getStageOutputSnapshot() {
      return this.stageOutputSnapshot;
   }

   public int getSize() {
      return this.size;
   }

   public int getSize(String lane) {
      return ((List)this.stageOutput.get(lane)).size();
   }

   public void setRateLimiter(@Nullable RateLimiter rateLimiter) {
      this.rateLimiterOptional = Optional.fromNullable(rateLimiter);
   }

   public String toString() {
      return Utils.format("BatchMakerImpl[instance='{}' lanes='{}' size='{}' keepsSnapshot='{}']", new Object[]{this.instanceName, this.getLanes(), this.getSize(), this.stageOutputSnapshot != null});
   }
}
