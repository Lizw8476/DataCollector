package com.streamsets.pipeline.stage.origin.scheduler;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import java.util.Date;
import java.util.LinkedHashMap;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.SchedulerContext;
import org.quartz.SchedulerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SchedulerJob implements Job {
   private static final Logger LOG = LoggerFactory.getLogger(SchedulerJob.class);

   public void execute(JobExecutionContext jobExecutionContext) {
      try {
         SchedulerContext schedulerContext = jobExecutionContext.getScheduler().getContext();
         PushSource.Context pushSourceContext = (PushSource.Context)schedulerContext.get("pushSourceContext");
         if (pushSourceContext != null) {
            BatchContext batchContext = pushSourceContext.startBatch();
            Record record = pushSourceContext.createRecord("cronRecord");
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            linkedHashMap.put("timestamp", Field.createDatetime(new Date()));
            record.set(Field.createListMap(linkedHashMap));
            batchContext.getBatchMaker().addRecord(record, new String[0]);
            pushSourceContext.processBatch(batchContext);
         }
      } catch (SchedulerException var7) {
         LOG.error(var7.getMessage(), var7);
      }

   }
}
