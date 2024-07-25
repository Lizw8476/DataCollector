package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCConfigBean;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.concurrent.ExecutionException;
import org.jetbrains.annotations.NotNull;

public class FutureAggregator implements Iterable {
   OracleCDCConfigBean configBean;
   List futureWrappers = new ArrayList();
   FutureItemIterator iterator = new FutureItemIterator();
   Queue issues = new LinkedList();

   public FutureAggregator(OracleCDCConfigBean configBean) {
      this.configBean = configBean;
   }

   public void add(FutureWrapper futureWrapper) {
      if (OracleCDCOperation.isLobOperation(futureWrapper.getOpCode())) {
         if (this.configBean.lobsEnabled) {
            this.futureWrappers.add(futureWrapper);
         }
      } else {
         this.futureWrappers.add(futureWrapper);
      }

   }

   public void clear() {
      this.futureWrappers = new ArrayList();
      this.iterator = new FutureItemIterator();
   }

   public Queue issues() {
      return this.issues;
   }

   public FutureItem wrapperToItem(FutureWrapper futureWrapper) throws ExecutionException, InterruptedException, ParsingTimeoutException {
      Object futureItem;
      switch (OracleCDCOperation.fromOpCode(futureWrapper.getOpCode())) {
         case INSERT:
            futureItem = new PotentialInsertGroup(futureWrapper, this.configBean);
            break;
         case LOB_WRITE:
            futureItem = new LobFromFileGroup(futureWrapper, this.configBean.maxLobSize);
            break;
         default:
            futureItem = new SingleFuture(futureWrapper);
      }

      return (FutureItem)futureItem;
   }

   public @NotNull Iterator iterator() {
      return this.iterator;
   }

   class FutureItemIterator implements Iterator {
      int index = 0;

      public boolean hasNext() {
         return this.index < FutureAggregator.this.futureWrappers.size();
      }

      private FutureWrapper poll() throws NoSuchElementException {
         if (this.index >= FutureAggregator.this.futureWrappers.size()) {
            throw new NoSuchElementException("No more futures left in the FutureAggregator");
         } else {
            return (FutureWrapper)FutureAggregator.this.futureWrappers.get(this.index++);
         }
      }

      private FutureWrapper peek() throws NoSuchElementException {
         if (this.index >= FutureAggregator.this.futureWrappers.size()) {
            throw new NoSuchElementException("No more futures left in the FutureAggregator");
         } else {
            return (FutureWrapper)FutureAggregator.this.futureWrappers.get(this.index);
         }
      }

      private FutureItem pollAsFutureItem() throws NoSuchElementException, ExecutionException, InterruptedException, ParsingTimeoutException {
         return FutureAggregator.this.wrapperToItem(this.poll());
      }

      private FutureItem joinFutures() throws NoSuchElementException {
         FutureItem currentItem = null;

         Object result;
         try {
            currentItem = this.pollAsFutureItem();

            while(this.hasNext()) {
               FutureWrapper nextItem = this.peek();
               FutureGroup group = ((FutureItem)currentItem).join(nextItem);
               if (group == null) {
                  break;
               }

               currentItem = group;
               this.poll();
            }

            result = currentItem;
         } catch (ExecutionException | ParsingTimeoutException | InterruptedException var6) {
            FutureAggregator.this.issues.add(var6);
            this.poll();
            result = currentItem;
         }

         return (FutureItem)result;
      }

      public FutureItem next() throws NoSuchElementException {
         return this.joinFutures();
      }
   }
}
