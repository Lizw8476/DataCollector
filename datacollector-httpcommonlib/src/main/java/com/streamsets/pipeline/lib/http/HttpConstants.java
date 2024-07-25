package com.streamsets.pipeline.lib.http;

public interface HttpConstants {
   String X_SDC_APPLICATION_ID_HEADER = "X-SDC-APPLICATION-ID";
   String SDC_APPLICATION_ID_QUERY_PARAM = "sdcApplicationId";
   String X_SDC_PING_HEADER = "X-SDC-PING";
   String X_SDC_PING_VALUE = "ping";
   String X_SDC_COMPRESSION_HEADER = "X-SDC-COMPRESSION";
   String SNAPPY_COMPRESSION = "snappy";
   String GZIP_COMPRESSION = "gzip";
   String CONTENT_ENCODING_HEADER = "Content-Encoding";
}
