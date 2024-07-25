package com.streamsets.pipeline.lib.queue;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.collect.ForwardingQueue;
import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Queue;

public final class XEvictingQueue extends ForwardingQueue implements Serializable {
   private final Queue delegate;
   @VisibleForTesting
   final int maxSize;
   private static final long serialVersionUID = 0L;

   private XEvictingQueue(int maxSize) {
      Preconditions.checkArgument(maxSize >= 0, "maxSize (%s) must >= 0", maxSize);
      this.delegate = new ArrayDeque(maxSize);
      this.maxSize = maxSize;
   }

   public static XEvictingQueue create(int maxSize) {
      return new XEvictingQueue(maxSize);
   }

   public int remainingCapacity() {
      return this.maxSize - this.size();
   }

   protected Queue delegate() {
      return this.delegate;
   }

   public boolean offer(Object e) {
      return this.add(e);
   }

   public boolean add(Object e) {
      Preconditions.checkNotNull(e);
      if (this.maxSize == 0) {
         return true;
      } else {
         if (this.size() == this.maxSize) {
            this.delegate.remove();
         }

         this.delegate.add(e);
         return true;
      }
   }

   public Object addAndGetEvicted(Object e) {
      Preconditions.checkNotNull(e);
      if (this.maxSize == 0) {
         return null;
      } else {
         Object evicted = null;
         if (this.size() == this.maxSize) {
            evicted = this.delegate.remove();
         }

         this.delegate.add(e);
         return evicted;
      }
   }

   public boolean addAll(Collection collection) {
      return this.standardAddAll(collection);
   }

   public boolean contains(Object object) {
      return this.delegate().contains(Preconditions.checkNotNull(object));
   }

   public boolean remove(Object object) {
      return this.delegate().remove(Preconditions.checkNotNull(object));
   }
}
