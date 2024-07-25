package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.NoSuchElementException;
import org.apache.commons.io.FileUtils;
import org.jetbrains.annotations.NotNull;
import org.mapdb.DB;
import org.mapdb.DBMaker;
import org.mapdb.HTreeMap;

public class FileBackedHashQueue implements HashQueue {
   public static final int MB_1 = 1048576;
   private HTreeMap underlying;
   private final DB db;
   private Object tail;
   private File folder;
   private LinkedHashSet keys = new LinkedHashSet();

   public FileBackedHashQueue(File file) throws IOException {
      this.folder = file;
      Files.createDirectories(file.toPath());
      Path f = Files.createTempDirectory(file.toPath(), "db-");
      this.db = DBMaker.fileDB(new File(f.toFile(), "dbFile")).allocateStartSize(1048576L).allocateIncrement(1048576L).closeOnJvmShutdown().fileDeleteAfterOpen().fileDeleteAfterClose().fileMmapEnable().fileLockDisable().cleanerHackEnable().fileMmapPreclearDisable().make();
      this.underlying = this.db.hashMap("t").create();
   }

   public Object tail() {
      return this.tail;
   }

   public int size() {
      return this.keys == null ? 0 : this.keys.size();
   }

   public boolean isEmpty() {
      return this.keys.isEmpty();
   }

   public boolean contains(Object o) {
      RecordSequence incoming = (RecordSequence)o;
      RecordIdentifier key = incoming.getRecordIdentifier();
      return this.keys.contains(key);
   }

   public @NotNull Iterator iterator() {
      return new FileBackedHashQueueIterator();
   }

   public @NotNull Object[] toArray() {
      throw new UnsupportedOperationException();
   }

   public @NotNull Object[] toArray(@NotNull Object[] a) {
      throw new UnsupportedOperationException();
   }

   public boolean add(Object e) {
      RecordSequence incoming = (RecordSequence)e;
      RecordIdentifier key = incoming.getRecordIdentifier();
      this.keys.add(key);
      this.tail = e;
      this.underlying.put(key, e);
      return true;
   }

   public boolean remove(Object e) {
      return this.keys.remove(e);
   }

   public boolean containsAll(@NotNull Collection c) {
      throw new UnsupportedOperationException();
   }

   public boolean addAll(@NotNull Collection c) {
      throw new UnsupportedOperationException();
   }

   public boolean removeAll(@NotNull Collection c) {
      throw new UnsupportedOperationException();
   }

   public boolean retainAll(@NotNull Collection c) {
      throw new UnsupportedOperationException();
   }

   public void clear() {
      this.keys.clear();
      this.underlying.clear();
   }

   public boolean offer(Object e) {
      throw new UnsupportedOperationException();
   }

   public Object remove() {
      Iterator it = this.keys.iterator();
      RecordIdentifier key = (RecordIdentifier)it.next();
      it.remove();
      if (this.keys.isEmpty()) {
         this.tail = null;
      }

      return this.underlying.get(key);
   }

   public Object poll() {
      return this.keys.isEmpty() ? null : this.remove();
   }

   public Object element() {
      Iterator it = this.keys.iterator();
      RecordIdentifier key = (RecordIdentifier)it.next();
      if (key == null) {
         throw new NoSuchElementException();
      } else {
         return this.underlying.get(key);
      }
   }

   public Object peek() {
      if (!this.underlying.isEmpty()) {
         try {
            return this.element();
         } catch (NoSuchElementException var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public void close() {
      this.underlying.close();
      this.db.close();

      try {
         FileUtils.deleteDirectory(this.folder);
         this.underlying = null;
         this.keys = null;
      } catch (Throwable var2) {
      }

   }

   public void completeInserts() {
   }

   private class FileBackedHashQueueIterator implements Iterator {
      private final Iterator underlyingIter;

      private FileBackedHashQueueIterator() {
         this.underlyingIter = FileBackedHashQueue.this.keys.iterator();
      }

      public boolean hasNext() {
         return this.underlyingIter.hasNext();
      }

      public Object next() {
         RecordIdentifier key = (RecordIdentifier)this.underlyingIter.next();
         return FileBackedHashQueue.this.underlying.get(key);
      }

      public void remove() {
         this.underlyingIter.remove();
      }

      // $FF: synthetic method
      FileBackedHashQueueIterator(Object x1) {
         this();
      }
   }
}
