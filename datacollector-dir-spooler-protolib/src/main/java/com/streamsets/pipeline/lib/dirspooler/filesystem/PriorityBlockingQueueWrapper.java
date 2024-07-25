package com.streamsets.pipeline.lib.dirspooler.filesystem;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.locks.ReentrantLock;

public class PriorityBlockingQueueWrapper {
   private static final int INITIAL_CAPACITY = 4096;
   private final PriorityBlockingQueue queue;
   private final Set set = new HashSet();
   private final ReentrantLock lock = new ReentrantLock();

   public PriorityBlockingQueueWrapper(Comparator comparator) {
      this.queue = new PriorityBlockingQueue(4096, comparator);
   }

   public boolean contains(WrappedFile file) {
      ReentrantLock lock = this.lock;
      lock.lock();

      boolean var3;
      try {
         var3 = this.set.contains(file);
      } finally {
         lock.unlock();
      }

      return var3;
   }

   public boolean add(WrappedFile file) {
      ReentrantLock lock = this.lock;
      lock.lock();

      boolean var4;
      try {
         boolean added = this.queue.add(file);
         if (added) {
            this.set.add(file);
         }

         var4 = added;
      } finally {
         lock.unlock();
      }

      return var4;
   }

   public WrappedFile peek() {
      ReentrantLock lock = this.lock;
      lock.lock();

      WrappedFile var2;
      try {
         var2 = (WrappedFile)this.queue.peek();
      } finally {
         lock.unlock();
      }

      return var2;
   }

   public WrappedFile poll() {
      ReentrantLock lock = this.lock;
      lock.lock();

      WrappedFile var3;
      try {
         WrappedFile file = (WrappedFile)this.queue.poll();
         if (file != null) {
            this.set.remove(file);
         }

         var3 = file;
      } finally {
         lock.unlock();
      }

      return var3;
   }

   public int size() {
      ReentrantLock lock = this.lock;
      lock.lock();

      int var2;
      try {
         var2 = this.queue.size();
      } finally {
         lock.unlock();
      }

      return var2;
   }
}
