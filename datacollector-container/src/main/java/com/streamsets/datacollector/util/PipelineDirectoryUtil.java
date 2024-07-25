package com.streamsets.datacollector.util;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.pipeline.api.impl.PipelineUtils;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;

public class PipelineDirectoryUtil {
   public static final String PIPELINE_BASE_DIR = "runInfo";
   public static final String PIPELINE_INFO_BASE_DIR = "pipelines";
   private static final String SNAPSHOTS_BASE_DIR = "snapshots";
   public static final String PIPELINE_RUN_HISTORY_DIR = "runHistory";

   private PipelineDirectoryUtil() {
   }

   public static File getPipelineDir(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      return new File(new File(new File(runtimeInfo.getDataDir(), "runInfo"), PipelineUtils.escapedPipelineName(pipelineName)), rev);
   }

   public static boolean deletePipelineDir(RuntimeInfo runtimeInfo, String pipelineName) {
      File pipelineDir = new File(new File(runtimeInfo.getDataDir(), "runInfo"), PipelineUtils.escapedPipelineName(pipelineName));
      boolean deleted = true;
      if (pipelineDir.exists()) {
         deleted = deleteAll(pipelineDir);
      }

      return deleted;
   }

   public static boolean deleteRunHistoryDir(RuntimeInfo runtimeInfo) {
      File runHistoryDir = new File(runtimeInfo.getDataDir(), "runHistory");
      boolean deleted = true;
      if (runHistoryDir.exists()) {
         File[] children = runHistoryDir.listFiles();
         if (children != null) {
            File[] var4 = children;
            int var5 = children.length;

            for(int var6 = 0; var6 < var5; ++var6) {
               File child = var4[var6];
               deleted = deleteAll(child);
               if (!deleted) {
                  break;
               }
            }
         }
      }

      return deleted;
   }

   public static File getPipelineRunHistoryDir(RuntimeInfo runtimeInfo, String jobId, String jobRunCount) {
      return new File(new File(new File(runtimeInfo.getDataDir(), "runHistory"), PipelineUtils.escapedPipelineName(jobId)), jobRunCount);
   }

   public static boolean deletePipelineRunHistoryDir(RuntimeInfo runtimeInfo, String jobId, String jobRunCount) {
      File pipelineRunHistoryDir = new File(new File(new File(runtimeInfo.getDataDir(), "runHistory"), PipelineUtils.escapedPipelineName(jobId)), jobRunCount);
      boolean deleted = true;
      if (pipelineRunHistoryDir.exists()) {
         deleted = deleteAll(pipelineRunHistoryDir);
      }

      return deleted;
   }

   public static File getPipelineSnapshotDir(RuntimeInfo runtimeInfo, String pipelineName, String rev, String snapshotName) {
      File pipelineDir = getPipelineDir(runtimeInfo, pipelineName, rev);
      File snapshotsBaseDir = new File(pipelineDir, "snapshots");
      File snapshotDir = new File(snapshotsBaseDir, snapshotName);
      return snapshotDir;
   }

   public static File getPipelineSnapshotBaseDir(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      File pipelineDir = getPipelineDir(runtimeInfo, pipelineName, rev);
      File snapshotsBaseDir = new File(pipelineDir, "snapshots");
      return snapshotsBaseDir;
   }

   public static File getPipelineSnapshotDirFromRunHistory(RuntimeInfo runtimeInfo, String jobId, String runCount, String snapshotId) {
      File pipelineDir = getPipelineRunHistoryDir(runtimeInfo, jobId, runCount);
      File snapshotsBaseDir = new File(pipelineDir, "snapshots");
      return new File(snapshotsBaseDir, snapshotId);
   }

   public static File getPipelineSnapshotBaseDirFromRunHistory(RuntimeInfo runtimeInfo, String jobId, String runCount) {
      File pipelineDir = getPipelineRunHistoryDir(runtimeInfo, jobId, runCount);
      return new File(pipelineDir, "snapshots");
   }

   public static void createPipelineSnapshotDir(RuntimeInfo runtimeInfo, String pipelineName, String rev, String snapshotName) {
      File pipelineDir = getPipelineDir(runtimeInfo, pipelineName, rev);
      File snapshotsBaseDir = new File(pipelineDir, "snapshots");
      if (!snapshotsBaseDir.exists() && !snapshotsBaseDir.mkdirs()) {
         throw new RuntimeException(Utils.format("Could not create directory '{}'", new Object[]{snapshotsBaseDir.getAbsolutePath()}));
      } else {
         File snapshotDir = new File(snapshotsBaseDir, snapshotName);
         if (!snapshotDir.exists() && !snapshotDir.mkdirs()) {
            throw new RuntimeException(Utils.format("Could not create directory '{}'", new Object[]{snapshotDir.getAbsolutePath()}));
         }
      }
   }

   public static boolean deleteAll(File path) {
      boolean ok = true;
      File[] children = path.listFiles();
      if (children != null) {
         File[] var3 = children;
         int var4 = children.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            File child = var3[var5];
            ok = deleteAll(child);
            if (!ok) {
               break;
            }
         }
      }

      return ok && path.delete();
   }
}
