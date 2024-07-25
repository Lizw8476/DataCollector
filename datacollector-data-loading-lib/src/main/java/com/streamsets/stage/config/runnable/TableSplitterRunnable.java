package com.streamsets.stage.config.runnable;

import com.google.common.base.Preconditions;
import com.streamsets.stage.config.utils.TableSplitter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

public class TableSplitterRunnable implements Callable {
   private TableSplitter tableSplitter;
   private List recordsToSplit;

   public static Builder builder() {
      return new Builder();
   }

   private TableSplitterRunnable(TableSplitter tableSplitter, List recordsToSplit) {
      this.tableSplitter = tableSplitter;
      this.recordsToSplit = recordsToSplit;
   }

   public Map call() throws Exception {
      return this.tableSplitter.split(this.recordsToSplit);
   }

   // $FF: synthetic method
   TableSplitterRunnable(TableSplitter x0, List x1, Object x2) {
      this(x0, x1);
   }

   public static class Builder {
      private TableSplitter tableSplitter;
      private List recordsToSplit;

      public Builder setTableSplitter(TableSplitter tableSplitter) {
         this.tableSplitter = tableSplitter;
         return this;
      }

      public Builder setRecordsToSplit(List recordsToSplit) {
         this.recordsToSplit = recordsToSplit;
         return this;
      }

      public TableSplitterRunnable build() {
         Preconditions.checkState(this.tableSplitter != null, "Table Splitter cannot be NULL");
         Preconditions.checkState(this.recordsToSplit != null && !this.recordsToSplit.isEmpty(), "Records to split cannot be NULL nor empty");
         return new TableSplitterRunnable(this.tableSplitter, this.recordsToSplit);
      }
   }
}
