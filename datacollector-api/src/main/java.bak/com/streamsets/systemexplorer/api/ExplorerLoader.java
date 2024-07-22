package com.streamsets.systemexplorer.api;

import java.util.Collections;
import java.util.List;

public interface ExplorerLoader {
   ExplorerData getEmptyData();

   default List init(ExplorerRequestContext explorerRequestContext) {
      return Collections.emptyList();
   }

   void load(ExplorerData var1, ExplorerDataBoundaries var2) throws InterruptedException;

   default void destroy() {
   }

   public static final class NoOp implements ExplorerLoader {
      private static final ExplorerData NONE = new ExplorerData(new Object());
      public static final NoOp NOOP = new NoOp();

      private NoOp() {
      }

      public ExplorerData getEmptyData() {
         return NONE;
      }

      public void load(ExplorerData explorerData, ExplorerDataBoundaries explorerDataBoundaries) throws InterruptedException {
      }
   }
}
