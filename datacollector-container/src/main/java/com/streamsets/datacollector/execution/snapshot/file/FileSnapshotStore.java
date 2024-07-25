package com.streamsets.datacollector.execution.snapshot.file;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.execution.SnapshotInfo;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.execution.snapshot.common.SnapshotData;
import com.streamsets.datacollector.execution.snapshot.common.SnapshotImpl;
import com.streamsets.datacollector.execution.snapshot.common.SnapshotInfoImpl;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.SnapshotDataJson;
import com.streamsets.datacollector.restapi.bean.SnapshotInfoJson;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.PipelineDirectoryUtil;
import com.streamsets.datacollector.util.PipelineException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import javax.inject.Inject;

public class FileSnapshotStore implements SnapshotStore {
   private static final String SNAPSHOT_FILE_NAME = "snapshot.json";
   private static final String INFO_FILE_NAME = "info.json";
   private final LockCache lockCache;
   private final RuntimeInfo runtimeInfo;
   private final ObjectMapper json;

   @Inject
   public FileSnapshotStore(RuntimeInfo runtimeInfo, LockCache lockCache) {
      this.runtimeInfo = runtimeInfo;
      this.lockCache = lockCache;
      this.json = ObjectMapperFactory.get();
   }

   public SnapshotInfo create(String user, String name, String rev, String id, String label, boolean failureSnapshot) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         SnapshotInfo existingInfo = this.getInfo(name, rev, id);
         if (existingInfo != null) {
            throw new PipelineException(ContainerError.CONTAINER_0606, new Object[]{id, name});
         } else {
            PipelineDirectoryUtil.createPipelineSnapshotDir(this.runtimeInfo, name, rev, id);
            SnapshotInfo snapshotInfo = new SnapshotInfoImpl(user, id, label, name, rev, System.currentTimeMillis(), true, 0L, failureSnapshot);
            this.persistSnapshotInfo(snapshotInfo);
            return snapshotInfo;
         }
      }
   }

   public SnapshotInfo save(String name, String rev, String id, long batchNumber, List snapshotBatches) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         SnapshotInfo existingInfo = this.getInfo(name, rev, id);
         if (existingInfo == null) {
            throw new PipelineException(ContainerError.CONTAINER_0605, new Object[0]);
         } else {
            this.persistSnapshot(name, rev, id, snapshotBatches);
            SnapshotInfo updatedSnapshotInfo = new SnapshotInfoImpl(existingInfo.getUser(), id, existingInfo.getLabel(), name, rev, System.currentTimeMillis(), false, batchNumber, existingInfo.isFailureSnapshot());
            this.persistSnapshotInfo(updatedSnapshotInfo);
            return updatedSnapshotInfo;
         }
      }
   }

   public SnapshotInfo updateLabel(String name, String rev, String id, String snapshotLabel) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         SnapshotInfo existingInfo = this.getInfo(name, rev, id);
         if (existingInfo == null) {
            throw new PipelineException(ContainerError.CONTAINER_0605, new Object[0]);
         } else {
            SnapshotInfo updatedSnapshotInfo = new SnapshotInfoImpl(existingInfo.getUser(), existingInfo.getId(), snapshotLabel, existingInfo.getName(), existingInfo.getRev(), existingInfo.getTimeStamp(), existingInfo.isInProgress(), existingInfo.getBatchNumber(), existingInfo.isFailureSnapshot());
            this.persistSnapshotInfo(updatedSnapshotInfo);
            return updatedSnapshotInfo;
         }
      }
   }

   public Snapshot get(String name, String rev, String id) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         SnapshotInfo info = this.getInfo(name, rev, id);
         File data = this.getData(name, rev, id);
         return new SnapshotImpl(info, data);
      }
   }

   public List getSummaryForPipeline(String name, String rev) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         List list = new ArrayList();
         File snapshotDir = PipelineDirectoryUtil.getPipelineSnapshotBaseDir(this.runtimeInfo, name, rev);
         if (snapshotDir.exists()) {
            String[] var6 = snapshotDir.list(new FilenameFilter() {
               public boolean accept(File dir, String name) {
                  return !name.startsWith(".");
               }
            });
            int var7 = var6.length;

            for(int var8 = 0; var8 < var7; ++var8) {
               String snapshotName = var6[var8];
               SnapshotInfo snapshotInfo = this.getInfo(name, rev, snapshotName);
               if (snapshotInfo != null) {
                  list.add(snapshotInfo);
               }
            }
         }

         return Collections.unmodifiableList(list);
      }
   }

   public void deleteSnapshot(String name, String rev, String id) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         File snapshotBaseDir = PipelineDirectoryUtil.getPipelineSnapshotDir(this.runtimeInfo, name, rev, id);
         if (snapshotBaseDir.exists() && !PipelineDirectoryUtil.deleteAll(snapshotBaseDir)) {
            throw new PipelineRuntimeException(ContainerError.CONTAINER_0601, new Object[0]);
         }
      }
   }

   public SnapshotInfo getInfo(String name, String rev, String id) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         Object var10000;
         try {
            File infoFile = this.getPipelineSnapshotInfoFile(name, rev, id);
            if (infoFile.exists()) {
               try {
                  InputStream in = new FileInputStream(infoFile);

                  SnapshotInfo var8;
                  try {
                     SnapshotInfoJson snapshotInfoJsonBean = (SnapshotInfoJson)this.json.readValue(in, SnapshotInfoJson.class);
                     var8 = snapshotInfoJsonBean.getSnapshotInfo();
                  } catch (Throwable var11) {
                     try {
                        in.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }

                     throw var11;
                  }

                  in.close();
                  return var8;
               } catch (IOException var12) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0101, new Object[]{var12.toString(), var12});
               }
            }

            var10000 = null;
         } catch (Exception var13) {
            throw new PipelineRuntimeException(ContainerError.CONTAINER_0604, new Object[]{id, name, rev, var13.toString(), var13});
         }

         return (SnapshotInfo)var10000;
      }
   }

   File getData(String name, String rev, String id) throws PipelineRuntimeException {
      File dataFile = this.getPipelineSnapshotFile(name, rev, id);
      return dataFile.exists() ? dataFile : null;
   }

   File getDataFromRunHistory(String jobId, String jobRunCount, String id) {
      File dataFile = this.getPipelineSnapshotFileFromRunHistory(jobId, jobRunCount, id);
      return dataFile.exists() ? dataFile : null;
   }

   private File getPipelineSnapshotFile(String pipelineName, String rev, String snapshotName) {
      return new File(PipelineDirectoryUtil.getPipelineSnapshotDir(this.runtimeInfo, pipelineName, rev, snapshotName), "snapshot.json");
   }

   private File getPipelineSnapshotInfoFile(String name, String rev, String id) {
      return new File(PipelineDirectoryUtil.getPipelineSnapshotDir(this.runtimeInfo, name, rev, id), "info.json");
   }

   private File getPipelineSnapshotFileFromRunHistory(String jobId, String jobRunCount, String snapshotId) {
      return new File(PipelineDirectoryUtil.getPipelineSnapshotDirFromRunHistory(this.runtimeInfo, jobId, jobRunCount, snapshotId), "snapshot.json");
   }

   private File getPipelineSnapshotInfoFileFromRunHistory(String pipelineId, String jobRunCount, String snapshotId) {
      return new File(PipelineDirectoryUtil.getPipelineSnapshotDirFromRunHistory(this.runtimeInfo, pipelineId, jobRunCount, snapshotId), "info.json");
   }

   private void persistSnapshotInfo(SnapshotInfo snapshotInfo) throws PipelineRuntimeException {
      DataStore dataStore = new DataStore(this.getPipelineSnapshotInfoFile(snapshotInfo.getName(), snapshotInfo.getRev(), snapshotInfo.getId()));

      try {
         OutputStream out = dataStore.getOutputStream();

         try {
            this.json.writeValue(out, new SnapshotInfoJson(snapshotInfo));
            dataStore.commit(out);
         } catch (Throwable var12) {
            if (out != null) {
               try {
                  out.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (out != null) {
            out.close();
         }
      } catch (IOException var13) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0602, new Object[]{snapshotInfo.getId(), snapshotInfo.getName(), snapshotInfo.getRev(), var13.toString(), var13});
      } finally {
         dataStore.release();
      }

   }

   private void persistSnapshot(String name, String rev, String id, List snapshotBatches) throws PipelineRuntimeException {
      DataStore dataStore = new DataStore(this.getPipelineSnapshotFile(name, rev, id));

      try {
         OutputStream out = dataStore.getOutputStream();

         try {
            this.json.writeValue(out, new SnapshotDataJson(new SnapshotData(snapshotBatches)));
            dataStore.commit(out);
         } catch (Throwable var15) {
            if (out != null) {
               try {
                  out.close();
               } catch (Throwable var14) {
                  var15.addSuppressed(var14);
               }
            }

            throw var15;
         }

         if (out != null) {
            out.close();
         }
      } catch (IOException var16) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0603, new Object[]{id, name, rev, var16.toString(), var16});
      } finally {
         dataStore.release();
      }

   }

   public SnapshotInfo updateLabelFromRunHistory(String jobId, String jobRunCount, String snapshotId, String snapshotLabel) throws PipelineException {
      synchronized(this.lockCache.getLock(jobId)) {
         SnapshotInfo existingInfo = this.getInfoFromRunHistory(jobId, jobRunCount, snapshotId);
         if (existingInfo == null) {
            throw new PipelineException(ContainerError.CONTAINER_0605, new Object[0]);
         } else {
            SnapshotInfo updatedSnapshotInfo = new SnapshotInfoImpl(existingInfo.getUser(), existingInfo.getId(), snapshotLabel, existingInfo.getName(), existingInfo.getRev(), existingInfo.getTimeStamp(), existingInfo.isInProgress(), existingInfo.getBatchNumber(), existingInfo.isFailureSnapshot());
            this.persistSnapshotInfo(updatedSnapshotInfo);
            return updatedSnapshotInfo;
         }
      }
   }

   public Snapshot getFromRunHistory(String jobId, String jobRunCount, String snapshotId) throws PipelineException {
      synchronized(this.lockCache.getLock(jobId)) {
         SnapshotInfo info = this.getInfoFromRunHistory(jobId, jobRunCount, snapshotId);
         File data = this.getDataFromRunHistory(jobId, jobRunCount, snapshotId);
         return new SnapshotImpl(info, data);
      }
   }

   public SnapshotInfo getInfoFromRunHistory(String jobId, String jobRunCount, String snapshotId) throws PipelineException {
      SnapshotInfo snapshotInfo = null;
      synchronized(this.lockCache.getLock(jobId)) {
         try {
            File infoFile = this.getPipelineSnapshotInfoFileFromRunHistory(jobId, jobRunCount, snapshotId);
            if (infoFile.exists()) {
               try {
                  InputStream in = new FileInputStream(infoFile);

                  try {
                     SnapshotInfoJson snapshotInfoJsonBean = (SnapshotInfoJson)this.json.readValue(in, SnapshotInfoJson.class);
                     snapshotInfo = snapshotInfoJsonBean.getSnapshotInfo();
                  } catch (Throwable var12) {
                     try {
                        in.close();
                     } catch (Throwable var11) {
                        var12.addSuppressed(var11);
                     }

                     throw var12;
                  }

                  in.close();
               } catch (IOException var13) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0101, new Object[]{var13.toString(), var13});
               }
            }
         } catch (Exception var14) {
            throw new PipelineRuntimeException(ContainerError.CONTAINER_0604, new Object[]{snapshotId, jobId, jobRunCount, var14.toString(), var14});
         }

         return snapshotInfo;
      }
   }

   public List getSummaryForPipelineFromRunHistory(String jobId, String jobRunCount) throws PipelineException {
      synchronized(this.lockCache.getLock(jobId)) {
         List list = new ArrayList();
         File snapshotDir = PipelineDirectoryUtil.getPipelineSnapshotBaseDirFromRunHistory(this.runtimeInfo, jobId, jobRunCount);
         if (snapshotDir.exists()) {
            String[] var6 = (String[])Objects.requireNonNull(snapshotDir.list((dir, name) -> {
               return !name.startsWith(".");
            }));
            int var7 = var6.length;

            for(int var8 = 0; var8 < var7; ++var8) {
               String snapshotName = var6[var8];
               SnapshotInfo snapshotInfo = this.getInfoFromRunHistory(jobId, jobRunCount, snapshotName);
               if (snapshotInfo != null) {
                  list.add(snapshotInfo);
               }
            }
         }

         return Collections.unmodifiableList(list);
      }
   }

   public void deleteSnapshotFromRunHistory(String jobId, String jobRunCount, String snapshotId) throws PipelineException {
      synchronized(this.lockCache.getLock(jobId)) {
         File snapshotBaseDir = PipelineDirectoryUtil.getPipelineSnapshotDirFromRunHistory(this.runtimeInfo, jobId, jobRunCount, snapshotId);
         if (snapshotBaseDir.exists() && !PipelineDirectoryUtil.deleteAll(snapshotBaseDir)) {
            throw new PipelineRuntimeException(ContainerError.CONTAINER_0601, new Object[0]);
         }
      }
   }
}
