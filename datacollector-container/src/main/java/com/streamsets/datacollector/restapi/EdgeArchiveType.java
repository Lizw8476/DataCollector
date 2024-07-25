package com.streamsets.datacollector.restapi;

public enum EdgeArchiveType {
   TAR(".tgz"),
   ZIP(".zip");

   private String fileSuffix;

   private EdgeArchiveType(String fileSuffix) {
      this.fileSuffix = fileSuffix;
   }

   public String getFileSuffix() {
      return this.fileSuffix;
   }

   // $FF: synthetic method
   private static EdgeArchiveType[] $values() {
      return new EdgeArchiveType[]{TAR, ZIP};
   }
}
