package com.streamsets.datacollector.bundles;

public final class Constants {
   public static final String REDACTOR_CONFIG = "support-bundle-redactor.json";
   public static final String CUSTOMER_ID_FILE = "customer.id";
   public static final String DEFAULT_CUSTOMER_ID = "";
   public static final String LOG_MAX_SIZE = "bundle.log.max_size";
   public static final long DEFAULT_LOG_MAX_SIZE = 2147483648L;
   public static final String LOG_GC_MAX_SIZE = "bundle.log.gc_max_size";
   public static final long DEFAULT_LOG_GC_MAX_SIZE = 52428800L;
   public static final String LOG_HS_MAX_SIZE = "bundle.log.hs_max_size";
   public static final long DEFAULT_LOG_HS_MAX_SIZE = 10485760L;
   public static final String PIPELINE_REDACT_REGEXP = "bundle.pipeline.redact_regexp";
   public static final String DEFAULT_PIPELINE_REDACT_REGEXP = "(.*[Pp]assword.*|.*AccessKey.*)";
   public static final String HISTORICAL_THREAD_DUMP_COUNT = "bundle.info.thread_dump.historical.count";
   public static final int DEFAULT_HISTORICAL_THREAD_DUMP_COUNT = 5;
   public static final String HISTORICAL_THREAD_DUMP_PERIOD = "bundle.info.thread_dump.historical.period.seconds";
   public static final long DEFAULT_HISTORICAL_THREAD_DUMP_PERIOD = 300L;
   public static final String LIVE_THREAD_DUMP_COUNT = "bundle.info.thread_dump.live.count";
   public static final int DEFAULT_LIVE_THREAD_DUMP_COUNT = 3;
   public static final String LIVE_THREAD_DUMP_PERIOD = "bundle.info.thread_dump.live.period";
   public static final long DEFAULT_LIVE_THREAD_DUMP_PERIOD = 1000L;
}
