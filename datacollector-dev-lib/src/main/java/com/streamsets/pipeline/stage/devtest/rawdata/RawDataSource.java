package com.streamsets.pipeline.stage.devtest.rawdata;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.stage.devtest.Errors;
import com.streamsets.pipeline.support.service.ServicesUtil;
import java.util.Iterator;
import java.util.List;

public class RawDataSource extends BaseSource {
   private final String rawData;
   private final String eventData;
   private final boolean stopAfterFirstBatch;

   public RawDataSource(String rawData, String eventData, boolean stopAfterFirstBatch) {
      this.rawData = rawData;
      this.eventData = eventData;
      this.stopAfterFirstBatch = stopAfterFirstBatch;
   }

   public List init() {
      List issues = super.init();
      if (this.rawData.isEmpty()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(RawDataSourceGroups.RAW.name(), "rawData", Errors.DEV_002, new Object[0]));
      }

      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      Iterator var4 = ServicesUtil.parseAll(this.getContext(), (ToErrorContext)this.getContext(), false, "rawData", this.rawData.getBytes()).iterator();

      Record record;
      while(var4.hasNext()) {
         record = (Record)var4.next();
         batchMaker.addRecord(record, new String[0]);
      }

      if (this.eventData != null && !this.eventData.isEmpty()) {
         var4 = ServicesUtil.parseAll(this.getContext(), (ToErrorContext)this.getContext(), false, "eventData", this.eventData.getBytes()).iterator();

         while(var4.hasNext()) {
            record = (Record)var4.next();
            EventRecord event = ((Source.Context)this.getContext()).createEventRecord("raw-data-event", 1, record.getHeader().getSourceId());
            event.set(record.get());
            ((Source.Context)this.getContext()).toEvent(event);
         }
      }

      return this.stopAfterFirstBatch ? null : "rawData";
   }
}
