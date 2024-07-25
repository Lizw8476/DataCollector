package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

public class LogMinerWorkerConstants {
   public static final long MAXIMUM_FLUSH_WAIT_MILLISECONDS = 300000L;
   public static final int FLUSH_WAIT_MILLISECONDS = 1000;
   public static final long MAXIMUM_FETCH_INACTIVITY_MILLISECONDS = 15000L;
   public static final int GRACEFUL_SHUTDOWN_WAIT_MILLISECONDS = 15000;
}
