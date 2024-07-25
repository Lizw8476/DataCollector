package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.Stage;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ScriptingStageMetrics {
   public static final String SCRIPT_EXECUTION_TIME = "Script Execution Time (in seconds)";
   public static final String TIMER_LOCK_USAGE = "Lock Usage Time (in seconds)";
   public static final String TIMER_LOCK_WAIT = "Lock Wait Time (in seconds)";
   public static final String GAUGE_LOCK_STATUS = "Lock Status";
   public static final String GAUGE_LOCK_STATUS_LOCKED = "Locked";
   public static final String GAUGE_LOCK_STATUS_WAITING_FOR_LOCK = "Waiting for lock";
   public static final String GAUGE_LOCK_STATUS_UNLOCKED = "Unlocked";

   private ScriptingStageMetrics() {
   }

   public static void setScriptExecutionTime(Stage.Context context, long duration) {
      updateTimer(context, duration, "Script Execution Time (in seconds)");
   }

   public static void setLockStatusWaitingForLock(Stage.Context context) {
      updateStatus(context, "Waiting for lock");
   }

   public static void setLockStatusLocked(Stage.Context context, long duration) {
      updateStatus(context, "Locked");
      updateTimer(context, duration, "Lock Wait Time (in seconds)");
   }

   public static void setLockStatusUnlocked(Stage.Context context, long duration) {
      updateStatus(context, "Unlocked");
      updateTimer(context, duration, "Lock Usage Time (in seconds)");
   }

   private static void updateTimer(Stage.Context context, long duration, String timerName) {
      context.createTimer(timerName).update(duration, TimeUnit.MILLISECONDS);
   }

   private static void updateStatus(Stage.Context context, String status) {
      ((Map)context.createGauge("Lock Status").getValue()).put("Lock Status", status);
   }
}
