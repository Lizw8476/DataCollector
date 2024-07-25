package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jetbrains.annotations.NotNull;

public class InMemoryHashQueue implements HashQueue {
   private Object tail;
   private final LinkedHashSet underlying;

   InMemoryHashQueue() {
      this.underlying = new LinkedHashSet();
   }

   InMemoryHashQueue(int initialSize) {
      this.underlying = new LinkedHashSet(initialSize);
   }

   public Object tail() {
      return this.tail;
   }

   public int size() {
      return this.underlying == null ? 0 : this.underlying.size();
   }

   public boolean isEmpty() {
      return this.underlying.isEmpty();
   }

   public boolean contains(Object o) {
      return this.underlying.contains(o);
   }

   public @NotNull Iterator iterator() {
      return new QueueIterator();
   }

   public @NotNull Object[] toArray() {
      return this.underlying.toArray();
   }

   public @NotNull Object[] toArray(@NotNull Object[] a) {
      return this.underlying.toArray(a);
   }

   public boolean add(Object val) {
      boolean ret = this.underlying.add(val);
      if (ret) {
         this.tail = val;
      }

      return ret;
   }

   public boolean offer(Object e) {
      return this.underlying.add(e);
   }

   public Object remove() {
      Iterator iter = this.underlying.iterator();
      Object ret = iter.next();
      iter.remove();
      if (this.underlying.isEmpty()) {
         this.tail = null;
      }

      return ret;
   }

   public Object poll() {
      return this.underlying.isEmpty() ? null : this.remove();
   }

   public Object element() {
      return this.underlying.iterator().next();
   }

   public Object peek() {
      return this.underlying.isEmpty() ? null : this.element();
   }

   public boolean remove(Object o) {
      throw new UnsupportedOperationException();
   }

   public boolean containsAll(@NotNull Collection c) {
      return this.underlying.containsAll(c);
   }

   public boolean addAll(@NotNull Collection c) {
      AtomicBoolean added = new AtomicBoolean(false);
      c.forEach((e) -> {
         boolean addedE = this.underlying.add(e);
         added.set(added.get() || addedE);
         if (addedE) {
            this.tail = e;
         }

      });
      return added.get();
   }

   public boolean retainAll(@NotNull Collection c) {
      throw new UnsupportedOperationException();
   }

   public boolean removeAll(@NotNull Collection c) {
      throw new UnsupportedOperationException();
   }

   public void clear() {
      this.underlying.clear();
      this.tail = null;
   }

   public boolean equals(Object o) {
      return o != null && o instanceof InMemoryHashQueue && this.underlying.equals(((InMemoryHashQueue)o).underlying);
   }

   public void close() {
      this.underlying.clear();
   }

   public void completeInserts() {
   }

   public int hashCode() {
      return this.underlying.hashCode();
   }

   private class QueueIterator implements Iterator {
      private Iterator underlyingIterator;

      private QueueIterator() {
         this.underlyingIterator = InMemoryHashQueue.this.underlying.iterator();
      }

      public boolean hasNext() {
         return this.underlyingIterator.hasNext();
      }

      public Object next() {
         return this.underlyingIterator.next();
      }

      public void remove() {
         this.underlyingIterator.remove();
         if (InMemoryHashQueue.this.underlying.isEmpty()) {
            InMemoryHashQueue.this.tail = null;
         }

      }

      // $FF: synthetic method
      QueueIterator(Object x1) {
         this();
      }
   }
}
