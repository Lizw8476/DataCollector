package com.streamsets.pipeline.stage.destination.mapreduce;

import com.streamsets.pipeline.api.ErrorCode;

public enum MapReduceErrors implements ErrorCode {
   MAPREDUCE_0000("Unexpected error: {}"),
   MAPREDUCE_0001("Can't load class '{}'"),
   MAPREDUCE_0002("Configuration file {} doesn't exists"),
   MAPREDUCE_0003("Configuration directory {} doesn't exists"),
   MAPREDUCE_0004("Class {} doesn't implement JobCreator interface"),
   MAPREDUCE_0005("Can't submit MapReduce job: {}"),
   MAPREDUCE_0006("Hadoop UserGroupInformation reports '{}' authentication, it should be '{}'"),
   MAPREDUCE_0007("Expression '{}' for {} evaluated to empty value when non-empty value is required");

   private final String msg;

   private MapReduceErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static MapReduceErrors[] $values() {
      return new MapReduceErrors[]{MAPREDUCE_0000, MAPREDUCE_0001, MAPREDUCE_0002, MAPREDUCE_0003, MAPREDUCE_0004, MAPREDUCE_0005, MAPREDUCE_0006, MAPREDUCE_0007};
   }
}
