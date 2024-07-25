package com.streamsets.pipeline.lib.dirspooler.client;

public class SpoolerClientConstants {
   public static final String SPOOLER_THREAD_PREFIX = "Spooler Client Runner - ";
   public static final String PRODUCER_THREAD_PREFIX = "Reader Client Runner - ";
   public static final String PRODUCER_THREAD_METRICS = "Client Producer Metrics for Thread - ";
   public static final long DEFAULT_FETCH_SIZE = 1048576L;
   public static final String REMOTE_LOCATION_GAUGE_LABEL = "Remote Location";
   public static final String OFFSET_GAUGE_LABEL = "Current Offset";
   public static final String SIZE_GAUGE_LABEL = "Object Size";
   public static final String OBJECT_KEY_GAUGE_LABEL = "Object Key";
   public static final String STATUS_GAUGE_LABEL = "Status";
   public static final String CONTENT_LENGTH_METADATA_LABEL = "Content-Length";

   SpoolerClientConstants() {
   }
}
