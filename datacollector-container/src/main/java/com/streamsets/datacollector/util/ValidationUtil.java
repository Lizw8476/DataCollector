package com.streamsets.datacollector.util;

import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.Issues;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.collections.CollectionUtils;

public class ValidationUtil {
   private ValidationUtil() {
   }

   public static String getFirstIssueAsString(String name, Issues issues) {
      StringBuilder sb = new StringBuilder();
      if (issues.getPipelineIssues().size() > 0) {
         sb.append("[").append(name).append("] ").append(((Issue)issues.getPipelineIssues().get(0)).getMessage());
      } else if (issues.getStageIssues().entrySet().size() > 0) {
         Map.Entry e = (Map.Entry)issues.getStageIssues().entrySet().iterator().next();
         sb.append("[").append((String)e.getKey()).append("] ").append(((Issue)((List)e.getValue()).get(0)).getMessage());
      }

      sb.append("...");
      return sb.toString();
   }

   public static boolean isSnapshotOutputUsable(List stagesOutput) {
      if (stagesOutput == null) {
         return false;
      } else {
         Iterator var1 = stagesOutput.iterator();

         while(var1.hasNext()) {
            StageOutput output = (StageOutput)var1.next();
            if (CollectionUtils.isNotEmpty(output.getErrorRecords()) || CollectionUtils.isNotEmpty(output.getEventRecords()) || CollectionUtils.isNotEmpty(output.getStageErrors())) {
               return true;
            }

            Iterator var3 = output.getOutput().entrySet().iterator();

            while(var3.hasNext()) {
               Map.Entry entry = (Map.Entry)var3.next();
               if (!((List)entry.getValue()).isEmpty()) {
                  return true;
               }
            }
         }

         return false;
      }
   }
}
