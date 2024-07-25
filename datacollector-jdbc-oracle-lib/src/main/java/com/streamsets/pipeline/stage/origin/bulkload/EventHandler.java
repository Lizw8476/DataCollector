package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class EventHandler {
   private Map counterOfPendingTasks;

   EventHandler(List listOfTasks) {
      Map tablesAndOccurrences = (Map)listOfTasks.stream().collect(Collectors.groupingBy((task) -> {
         return this.getKeyName(task.getSchemaName(), task.getTableName());
      }, Collectors.counting()));
      this.counterOfPendingTasks = new ConcurrentHashMap(tablesAndOccurrences.size());
      tablesAndOccurrences.forEach((key, value) -> {
         this.counterOfPendingTasks.put(key, new PendingTaskInformation(value));
      });
   }

   void decrementCounterForTable(String schema, String table, PushSource.Context context, long numberOfProcessedRecords) {
      if (((PendingTaskInformation)this.counterOfPendingTasks.get(this.getKeyName(schema, table))).decrementPendingTask(numberOfProcessedRecords)) {
         createTableFinishedEvent(context, schema, table, ((PendingTaskInformation)this.counterOfPendingTasks.get(this.getKeyName(schema, table))).getRecordCount());
      }

   }

   private static void createTableFinishedEvent(PushSource.Context context, String schema, String table, long numberOfProcessedRecords) {
      BatchContext batchContext = context.startBatch();
      OracleEvents.TABLE_FINISHED.create(context, batchContext).with("schema", schema).with("table", table).with("record-count", numberOfProcessedRecords).createAndSend();
      context.processBatch(batchContext);
   }

   private String getKeyName(String schema, String table) {
      return String.format("%s.%s", schema, table);
   }
}
