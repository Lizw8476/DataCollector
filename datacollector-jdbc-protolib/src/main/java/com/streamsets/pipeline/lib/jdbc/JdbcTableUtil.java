package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class JdbcTableUtil {
   public static Map decideMaxTableSlotsForThreads(BatchTableStrategy batchTableStrategy, int numberOfThreads, int totalNumberOfTables) {
      Map threadNumberToMaxQueueSize = new HashMap();
      if (batchTableStrategy == BatchTableStrategy.SWITCH_TABLES) {
         int balancedQueueSize = totalNumberOfTables / numberOfThreads;
         IntStream.range(0, numberOfThreads).forEach((threadNumberx) -> {
            threadNumberToMaxQueueSize.put(threadNumberx, balancedQueueSize);
         });
         int toBeAssignedTableSlots = totalNumberOfTables % numberOfThreads;
         List threadNumbers = (List)IntStream.range(0, numberOfThreads).boxed().collect(Collectors.toList());
         Collections.shuffle(threadNumbers);
         threadNumbers = threadNumbers.subList(0, toBeAssignedTableSlots);
         Iterator var7 = threadNumbers.iterator();

         while(var7.hasNext()) {
            int threadNumber = (Integer)var7.next();
            threadNumberToMaxQueueSize.put(threadNumber, (Integer)threadNumberToMaxQueueSize.get(threadNumber) + 1);
         }
      } else {
         IntStream.range(0, numberOfThreads).forEach((threadNumberx) -> {
            threadNumberToMaxQueueSize.put(threadNumberx, 1);
         });
      }

      return threadNumberToMaxQueueSize;
   }
}
