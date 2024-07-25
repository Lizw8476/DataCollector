package com.streamsets.pipeline.stage.destination.sdcipc;

public interface Constants {
   String X_SDC_APPLICATION_ID_HEADER = "X-SDC-APPLICATION-ID";
   String X_SDC_PING_HEADER = "X-SDC-PING";
   String X_SDC_PING_VALUE = "ping";
   String X_SDC_COMPRESSION_HEADER = "X-SDC-COMPRESSION";
   String SNAPPY_COMPRESSION = "snappy";
   String CONTENT_TYPE_HEADER = "Content-Type";
   String APPLICATION_BINARY = "application/binary";
   String X_SDC_JSON1_FRAGMENTABLE_HEADER = "X-SDC-JSON1-FRAGMENTABLE";
   String PING_PATH = "/ping";
   String IPC_PATH = "/ipc/v1";
}
