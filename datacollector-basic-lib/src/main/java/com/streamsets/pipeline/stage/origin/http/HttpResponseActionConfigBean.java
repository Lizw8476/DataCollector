package com.streamsets.pipeline.stage.origin.http;

public abstract class HttpResponseActionConfigBean {
   public static final int DUMMY_STATUS = -1;
   public static final long DEFAULT_BACKOFF_INTERVAL_MS = 1000L;
   public static final int DEFAULT_MAX_NUM_RETRIES = 10;

   public abstract int getStatusCode();

   public abstract long getBackoffInterval();

   public abstract int getMaxNumRetries();

   public abstract ResponseAction getAction();

   public abstract boolean isPassRecord();

   public abstract boolean passRecordsAllowed();
}
