package com.streamsets.systemexplorer.api;

public class ExplorerData {
   private final Object data;

   public ExplorerData(Object data) {
      this.data = data;
   }

   public Object getData() {
      return this.data;
   }

   public void discard() {
   }
}
