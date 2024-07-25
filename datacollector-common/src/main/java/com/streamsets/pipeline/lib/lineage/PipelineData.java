package com.streamsets.pipeline.lib.lineage;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineData {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineData.class);
   private final Path fullPath;
   private final JSONObject root;
   private final JSONArray assets;
   private boolean saved;
   private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);
   private final Lock readLock;
   private final Lock writeLock;
   public static final long LOCK_TIMEOUT_MILIS = 10000L;

   public PipelineData(Path fullPath, JSONObject root, JSONArray assets) {
      this.readLock = this.lock.readLock();
      this.writeLock = this.lock.writeLock();
      this.fullPath = fullPath;
      this.root = root;
      this.assets = assets;
      this.saved = false;
   }

   public JSONObject getRoot() {
      return this.root;
   }

   public JSONArray getAssets() {
      return this.assets;
   }

   public boolean isSaved() {
      return this.saved;
   }

   public void setSaved(boolean saved) {
      this.saved = saved;
   }

   public Lock getReadLock() {
      return this.readLock;
   }

   public Lock getWriteLock() {
      return this.writeLock;
   }

   public boolean writeRootToFile() {
      boolean status = false;

      try {
         while(!status) {
            status = this.getWriteLock().tryLock(10000L, TimeUnit.MILLISECONDS);
            if (!status) {
               LOG.warn(Errors.JSON_07.getMessage(), new Object[]{this.fullPath.toFile(), 10000L, "ms"});
            }
         }
      } catch (InterruptedException var8) {
         LOG.error(Errors.JSON_08.getMessage(), this.fullPath.toFile(), var8);
         Thread.currentThread().interrupt();
      }

      if (status && !this.isSaved()) {
         try {
            FileWriter file = new FileWriter(this.fullPath.toFile());

            try {
               file.write(this.root.toString());
            } catch (Throwable var6) {
               try {
                  file.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }

               throw var6;
            }

            file.close();
         } catch (IOException var7) {
            LOG.error(Errors.JSON_02.toString(), this.fullPath, var7.getMessage());
            status = false;
         }

         this.setSaved(status);
      }

      this.getWriteLock().unlock();
      return status;
   }
}
