package com.streamsets.datacollector.io;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.commons.io.input.ProxyInputStream;
import org.apache.commons.io.output.ProxyOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataStore {
   private static final Logger LOG = LoggerFactory.getLogger(DataStore.class);
   private static final Map FILE_LOCKS = new HashMap();
   private final Path file;
   private final Path fileTmp;
   private final Path fileNew;
   private final Path fileOld;
   private Closeable stream;
   private boolean forWrite;
   private boolean isClosed;
   private boolean isRecovered;
   private static final FileAttribute DEFAULT_PERMISSIONS;

   public DataStore(File file) {
      Utils.checkNotNull(file, "file");
      File absFile = file.getAbsoluteFile();
      this.file = absFile.toPath();
      this.fileTmp = (new File(absFile.getAbsolutePath() + "-tmp")).toPath();
      this.fileNew = (new File(absFile.getAbsolutePath() + "-new")).toPath();
      this.fileOld = (new File(absFile.getAbsolutePath() + "-old")).toPath();
      LOG.trace("Create DataStore for '{}'", file);
   }

   public File getFile() {
      return this.file.toFile();
   }

   public boolean isRecovered() {
      return this.isRecovered;
   }

   public void close() throws IOException {
      LOG.trace("Close DataStore for '{}'", this.file);
      Class var1 = DataStore.class;
      synchronized(DataStore.class) {
         if (this.stream != null) {
            try {
               this.stream.close();
            } catch (IOException var4) {
               LOG.error("DataStore '{}' error while closing stream, {}", new Object[]{this.file, var4.toString(), var4});
            }

            FILE_LOCKS.remove(this.file);
            throw new IOException(Utils.format("DataStore '{}' closed while open for '{}'", new Object[]{this.file, this.forWrite ? "WRITE" : "READ"}));
         }
      }
   }

   protected void finalize() throws Throwable {
      this.close();
   }

   @VisibleForTesting
   void acquireLock() {
      LOG.trace("Acquiring lock for '{}'", this.file);
      Class var2 = DataStore.class;
      CounterLock lock;
      synchronized(DataStore.class) {
         lock = (CounterLock)FILE_LOCKS.get(this.file);
         if (lock == null) {
            lock = new CounterLock();
            FILE_LOCKS.put(this.file, lock);
         } else {
            lock.inc();
            Utils.checkState(!lock.isHeldByCurrentThread(), Utils.format("The current thread already has a lock on '{}'", new Object[]{this.file}));
         }
      }

      lock.lock();
      LOG.trace("Acquired lock '{}' for '{}'", lock, this.file);
   }

   public void release() {
      Class var2 = DataStore.class;
      CounterLock lock;
      synchronized(DataStore.class) {
         lock = (CounterLock)FILE_LOCKS.get(this.file);
         if (lock == null) {
            LOG.error("Trying to release unlocked file {}", this.file);
            return;
         }

         lock.dec();
         if (lock.counter == 0) {
            FILE_LOCKS.remove(this.file);
         }
      }

      LOG.trace("Releasing the lock {} for '{}'", lock, this.file);
      lock.unlock();
      LOG.trace("Released the lock {} for '{}'", lock, this.file);
   }

   public InputStream getInputStream() throws IOException {
      this.acquireLock();

      try {
         this.isClosed = false;
         this.forWrite = false;
         LOG.trace("Starts read '{}'", this.file);
         this.verifyAndRecover();
         InputStream is = new ProxyInputStream(new FileInputStream(this.file.toFile())) {
            public void close() throws IOException {
               if (!DataStore.this.isClosed) {
                  try {
                     super.close();
                  } finally {
                     DataStore.this.release();
                     DataStore.this.isClosed = true;
                     DataStore.this.stream = null;
                  }

                  DataStore.LOG.trace("Finishes read '{}'", DataStore.this.file);
               }
            }
         };
         this.stream = is;
         return is;
      } catch (Exception var2) {
         this.release();
         throw var2;
      }
   }

   public OutputStream getOutputStream() throws IOException {
      this.acquireLock();

      try {
         this.isClosed = false;
         this.forWrite = true;
         LOG.trace("Starts write '{}'", this.file);
         this.verifyAndRecover();
         FileAttribute permissions = DEFAULT_PERMISSIONS;
         if (Files.exists(this.file, new LinkOption[0])) {
            permissions = PosixFilePermissions.asFileAttribute(Files.getPosixFilePermissions(this.file));
            Files.move(this.file, this.fileOld);
            LOG.trace("Starting write, move '{}' to '{}'", this.file, this.fileOld);
         }

         Files.createFile(this.fileTmp, permissions);
         OutputStream os = new ProxyOutputStream(new FileOutputStream(this.fileTmp.toFile())) {
            public void close() throws IOException {
               if (!DataStore.this.isClosed) {
                  try {
                     super.close();
                  } finally {
                     DataStore.this.isClosed = true;
                     DataStore.this.stream = null;
                  }

                  DataStore.LOG.trace("Finishes write '{}'", DataStore.this.file);
               }
            }
         };
         this.stream = os;
         return os;
      } catch (Exception var3) {
         this.release();
         throw var3;
      }
   }

   public void commit(OutputStream out) throws IOException {
      Utils.checkNotNull(out, "Argument output stream cannot be null");
      Utils.checkState(this.stream == out, "The argument output stream must be the same as the output stream obtained from this data store instance");
      out.close();
      Files.move(this.fileTmp, this.fileNew);
      LOG.trace("Committing write, move '{}' to '{}'", this.fileTmp, this.fileNew);
      Files.move(this.fileNew, this.file);
      LOG.trace("Committing write, move '{}' to '{}'", this.fileNew, this.file);
      if (Files.exists(this.fileOld, new LinkOption[0])) {
         Files.delete(this.fileOld);
         LOG.trace("Committing write, deleting '{}'", this.fileOld);
      }

      this.isRecovered = false;
      LOG.trace("Committed");
   }

   private void verifyAndRecover() throws IOException {
      if (!Files.exists(this.fileOld, new LinkOption[0]) && !Files.exists(this.fileTmp, new LinkOption[0]) && !Files.exists(this.fileNew, new LinkOption[0])) {
         LOG.trace("File '{}' no recovery needed", this.file);
      } else if (Files.exists(this.fileNew, new LinkOption[0])) {
         LOG.warn("File '{}', write completed but not committed, committing", this.file);
         if (Files.exists(this.fileTmp, new LinkOption[0])) {
            throw new IOException(Utils.format("File '{}' exists, '{}' should not exist", new Object[]{this.fileNew, this.fileTmp}));
         }

         if (Files.exists(this.file, new LinkOption[0])) {
            throw new IOException(Utils.format("File '{}' exists, '{}' should not exist", new Object[]{this.fileNew, this.file}));
         }

         Files.move(this.fileNew, this.file);
         if (Files.exists(this.fileOld, new LinkOption[0])) {
            Files.delete(this.fileOld);
            LOG.warn("File '{}', deleted during verification", this.fileOld);
         }

         this.isRecovered = true;
         LOG.warn("File '{}', committed during verification", this.file);
      } else if (Files.exists(this.fileTmp, new LinkOption[0])) {
         LOG.warn("File '{}', write incomplete while writing, rolling back", this.file);
         if (!Files.exists(this.fileOld, new LinkOption[0])) {
            throw new IOException(Utils.format("File '{}' exists, '{}' should exists", new Object[]{this.fileTmp, this.fileOld}));
         }

         if (Files.exists(this.file, new LinkOption[0])) {
            throw new IOException(Utils.format("File '{}' exists, '{}' should not exist", new Object[]{this.fileTmp, this.file}));
         }

         Files.delete(this.fileTmp);
         Files.move(this.fileOld, this.file);
         LOG.warn("File '{}', rolled back during verification", this.file);
         this.isRecovered = true;
      } else if (Files.exists(this.fileOld, new LinkOption[0])) {
         if (Files.exists(this.file, new LinkOption[0])) {
            LOG.warn("Both file {} and old file '{}' exists, deleting old file during verification", this.file, this.fileOld);
            Files.delete(this.fileOld);
         } else {
            Files.move(this.fileOld, this.file);
            LOG.warn("File '{}', rolled back during verification", this.file);
            this.isRecovered = true;
         }
      }

   }

   public boolean exists() throws IOException {
      this.acquireLock();

      boolean var1;
      try {
         this.verifyAndRecover();
         var1 = Files.exists(this.file, new LinkOption[0]) && Files.size(this.file) > 0L;
      } finally {
         this.release();
      }

      return var1;
   }

   public void delete() throws IOException {
      if (Files.exists(this.fileTmp, new LinkOption[0])) {
         Files.delete(this.fileTmp);
      }

      if (Files.exists(this.fileOld, new LinkOption[0])) {
         Files.delete(this.fileOld);
      }

      if (Files.exists(this.fileNew, new LinkOption[0])) {
         Files.delete(this.fileNew);
      }

      if (Files.exists(this.file, new LinkOption[0])) {
         Files.delete(this.file);
      }

   }

   static {
      DEFAULT_PERMISSIONS = PosixFilePermissions.asFileAttribute(ImmutableSet.of(PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_READ));
   }

   private static class CounterLock {
      ReentrantLock lock = new ReentrantLock();
      int counter = 1;

      public CounterLock() {
      }

      public void inc() {
         ++this.counter;
      }

      public void dec() {
         --this.counter;
      }

      public void lock() {
         this.lock.lock();
      }

      public boolean isHeldByCurrentThread() {
         return this.lock.isHeldByCurrentThread();
      }

      public void unlock() {
         this.lock.unlock();
      }
   }
}
