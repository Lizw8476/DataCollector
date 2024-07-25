package com.streamsets.datacollector.bundles.content;

import java.lang.management.LockInfo;
import java.lang.management.ManagementFactory;
import java.lang.management.MonitorInfo;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import javax.management.ObjectName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BundleGeneratorUtils {
   private static final Logger LOG = LoggerFactory.getLogger(BundleGeneratorUtils.class);

   public static ThreadInfo[] getThreadInfos() {
      ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
      return threadMXBean.dumpAllThreads(true, true);
   }

   public static String threadInfosToString(ThreadInfo[] threads) {
      StringBuilder sb = new StringBuilder();
      ThreadInfo[] var2 = threads;
      int var3 = threads.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         ThreadInfo info = var2[var4];
         sb.append("\"" + info.getThreadName() + "\" Id=" + info.getThreadId() + " " + info.getThreadState());
         if (info.getLockName() != null) {
            sb.append(" on " + info.getLockName());
         }

         if (info.getLockOwnerName() != null) {
            sb.append(" owned by \"" + info.getLockOwnerName() + "\" Id=" + info.getLockOwnerId());
         }

         if (info.isSuspended()) {
            sb.append(" (suspended)");
         }

         if (info.isInNative()) {
            sb.append(" (in native)");
         }

         sb.append('\n');
         int i = 0;
         StackTraceElement[] var7 = info.getStackTrace();
         int var8 = var7.length;

         int var9;
         for(var9 = 0; var9 < var8; ++var9) {
            StackTraceElement ste = var7[var9];
            if (i == 0 && info.getLockInfo() != null) {
               Thread.State ts = info.getThreadState();
               switch (ts) {
                  case BLOCKED:
                     sb.append("\t-  blocked on " + info.getLockInfo());
                     sb.append('\n');
                     break;
                  case WAITING:
                     sb.append("\t-  waiting on " + info.getLockInfo());
                     sb.append('\n');
                     break;
                  case TIMED_WAITING:
                     sb.append("\t-  waiting on " + info.getLockInfo());
                     sb.append('\n');
               }
            }

            sb.append("\tat " + ste.toString());
            sb.append('\n');
            ++i;
            MonitorInfo[] var18 = info.getLockedMonitors();
            int var12 = var18.length;

            for(int var13 = 0; var13 < var12; ++var13) {
               MonitorInfo mi = var18[var13];
               if (mi.getLockedStackDepth() == i) {
                  sb.append("\t-  locked " + mi);
                  sb.append('\n');
               }
            }
         }

         LockInfo[] locks = info.getLockedSynchronizers();
         if (locks.length > 0) {
            sb.append("\n\tNumber of locked synchronizers = " + locks.length);
            sb.append('\n');
            LockInfo[] var16 = locks;
            var9 = locks.length;

            for(int var17 = 0; var17 < var9; ++var17) {
               LockInfo li = var16[var17];
               sb.append("\t- " + li);
               sb.append('\n');
            }
         }

         sb.append('\n');
      }

      return sb.toString();
   }

   public static String getClassHistogram() {
      String histogram = null;

      try {
         histogram = (String)ManagementFactory.getPlatformMBeanServer().invoke(new ObjectName("com.sun.management:type=DiagnosticCommand"), "gcClassHistogram", new Object[]{null}, new String[]{"[Ljava.lang.String;"});
      } catch (Exception var2) {
         histogram = String.format("Can't get class histogram: %s", var2.getMessage());
         LOG.error(histogram);
      }

      return histogram;
   }

   private BundleGeneratorUtils() {
   }
}
