package com.streamsets.datacollector.inspector.categories;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.inspector.HealthCategory;
import com.streamsets.datacollector.inspector.model.HealthCategoryResult;
import com.streamsets.datacollector.inspector.model.HealthCheck;
import com.streamsets.datacollector.util.ProcessUtil;
import com.sun.management.GcInfo;
import com.sun.management.OperatingSystemMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.Iterator;
import org.apache.commons.io.FileUtils;

public class JvmInstanceHealthCategory implements HealthCategory {
   private static final long GB = 1073741824L;
   private static final String GC1_YOUNG = "G1 Young Generation";
   private static final String GC1_OLD = "G1 Old Generation";
   private static final String CMS_PARNEW = "ParNew";
   private static final String CMS_CMS = "ConcurrentMarkSweep";

   public String getName() {
      return "Java Virtual Machine (JVM) Process";
   }

   public HealthCategoryResult inspectHealth(HealthCategory.Context context) {
      HealthCategoryResult.Builder builder = new HealthCategoryResult.Builder(this);
      int threadCount = ManagementFactory.getThreadMXBean().getThreadCount();
      builder.addHealthCheck("Thread count", HealthCheck.Severity.smallerIsBetter((long)threadCount, 200L, 500L)).withValue(threadCount).withDescription("Current count of threads running inside Data Collector Java process.");
      long[] deadlockedThreadIds = ManagementFactory.getThreadMXBean().findDeadlockedThreads();
      long deadlockedThreads = deadlockedThreadIds == null ? 0L : (long)deadlockedThreadIds.length;
      builder.addHealthCheck("Deadlocked threads", deadlockedThreads == 0L ? HealthCheck.Severity.GREEN : HealthCheck.Severity.RED).withValue(deadlockedThreads).withDescription("Number of threads that are deadlocked (waiting on a resource they can't get) as reported by ManagementFactory.getThreadMXBean().");
      Runtime runtime = Runtime.getRuntime();
      long maxMemory = runtime.maxMemory();
      builder.addHealthCheck("JVM Memory Max", HealthCheck.Severity.higherIsBetter(maxMemory, 3221225472L, 1073741824L)).withValue(FileUtils.byteCountToDisplaySize(maxMemory)).withDescription("Total memory that JVM can allocate as returned by Runtime.getRuntime() - which will differ from -Xmx argument on command line.");
      long freeMemory = runtime.freeMemory();
      long memoryUtilization = (long)((double)(maxMemory - freeMemory) / (double)maxMemory * 100.0);
      builder.addHealthCheck("JVM Memory Utilization", HealthCheck.Severity.smallerIsBetter(memoryUtilization, 80L, 90L)).withValue(memoryUtilization + " %").withDescription("How much percent of memory is allocated and used out of the 'JVM Memory Max'.");
      OperatingSystemMXBean bean = (OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean();
      long maxSystemMemory = bean.getTotalPhysicalMemorySize();
      builder.addHealthCheck("System Memory Max", HealthCheck.Severity.higherIsBetter(maxSystemMemory, 4294967296L, 2147483648L)).withValue(FileUtils.byteCountToDisplaySize(maxSystemMemory)).withDescription("Total memory available in the operating system.");
      long systemMemoryUtilization = (long)((double)maxMemory / (double)maxSystemMemory * 100.0);
      builder.addHealthCheck("System Memory Utilization", HealthCheck.Severity.smallerIsBetter(systemMemoryUtilization, 80L, 90L)).withValue(systemMemoryUtilization + " %").withDescription("How much percent of OS memory can the JVM allocate.");
      Iterator var19 = ManagementFactory.getGarbageCollectorMXBeans().iterator();

      while(var19.hasNext()) {
         GarbageCollectorMXBean gcBean = (GarbageCollectorMXBean)var19.next();
         if (gcBean instanceof com.sun.management.GarbageCollectorMXBean) {
            com.sun.management.GarbageCollectorMXBean internal = (com.sun.management.GarbageCollectorMXBean)gcBean;
            GcInfo gcInfo = internal.getLastGcInfo();
            if ("G1 Young Generation".equals(gcBean.getName())) {
               builder.addHealthCheck("Garbage Collection: Young Gen", gcInfo == null ? HealthCheck.Severity.GREEN : HealthCheck.Severity.smallerIsBetter(gcInfo.getDuration(), 100L, 300L)).withValue(gcInfo == null ? null : gcInfo.getDuration() + "ms").withDescription("Number of millisecond spent in the last GC pause for GC1 Yong Generation");
            }

            if ("G1 Old Generation".equals(gcBean.getName())) {
               builder.addHealthCheck("Garbage Collection: Old Gen", gcInfo == null ? HealthCheck.Severity.GREEN : HealthCheck.Severity.smallerIsBetter(gcInfo.getDuration(), 1000L, 3000L)).withValue(gcInfo == null ? null : gcInfo.getDuration() + "ms").withDescription("Number of millisecond spent in the last GC pause for GC1 Old Generation");
            }

            if ("ParNew".equals(gcBean.getName())) {
               builder.addHealthCheck("Garbage Collection: ParNew", gcInfo == null ? HealthCheck.Severity.GREEN : HealthCheck.Severity.smallerIsBetter(gcInfo.getDuration(), 100L, 300L)).withValue(gcInfo == null ? null : gcInfo.getDuration() + "ms").withDescription("Number of millisecond spent in the last GC pause for ParNew");
            }

            if ("ConcurrentMarkSweep".equals(gcBean.getName())) {
               builder.addHealthCheck("Garbage Collection: CMS", gcInfo == null ? HealthCheck.Severity.GREEN : HealthCheck.Severity.smallerIsBetter(gcInfo.getDuration(), 20000L, 60000L)).withValue(gcInfo == null ? null : gcInfo.getDuration() + "ms").withDescription("Number of millisecond spent in the last GC pause for Concurrent Mark & Sweep Phase");
            }
         }
      }

      String pid = getPid();
      ProcessUtil.Output childProcessesOutput = ProcessUtil.executeCommandAndLoadOutput(ImmutableList.of("pstree", pid), 5L);
      int subProcesses = -1;
      if (childProcessesOutput.success && childProcessesOutput.stdout != null) {
         subProcesses = childProcessesOutput.stdout.split("\n").length;
         --subProcesses;
      }

      builder.addHealthCheck("Child Processes", subProcesses == -1 ? HealthCheck.Severity.RED : HealthCheck.Severity.smallerIsBetter((long)subProcesses, 5L, 10L)).withValue(subProcesses == -1 ? null : subProcesses).withDescription("Number of child processes created by this instance of Data Collector").withDetails(childProcessesOutput);
      return builder.build();
   }

   private static String getPid() {
      String name = ManagementFactory.getRuntimeMXBean().getName();
      if (name != null && name.contains("@")) {
         name = name.substring(0, name.indexOf(64));
      }

      return name;
   }
}
