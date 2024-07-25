package com.streamsets.pipeline.lib.parser.log;

public class ApacheAccessLogConstants {
   static final String REMOTE_IP_ADDRESS = "remoteIpAddress";
   static final String LOCAL_IP_ADDRESS = "localIpAddress";
   static final String REQUEST_TIME = "requestTime";
   static final String REQUEST = "request";
   static final String LOG_NAME = "logName";
   static final String REMOTE_HOST = "remoteHost";
   static final String REMOTE_USER = "remoteUser";
   static final String STATUS = "status";
   static final String BYTES_SENT = "bytesSent";
   static final String REQUEST_METHOD = "requestMethod";
   static final String REQUEST_PROTOCOL = "requestProtocol";
   static final String URL_PATH = "urlPath";
   static final String REFERER = "referer";
   static final String USER_AGENT = "userAgent";
   static final String TIME_TO_SERVE_MICROSECONDS = "timeToServeMicroSecs";
   static final String FILENAME = "filename";
   static final String KEEP_ALIVE = "keepAlive";
   static final String CANONICAL_PORT = "canonicalPort";
   static final String CHILD_PID = "childPid";
   static final String QUERY_STRING = "queryString";
   static final String RESPONSE_HANDLER = "responseHandler";
   static final String TIME_TO_SERVE_REQUEST = "timeToServeRequest";
   static final String CANONICAL_SERVER_NAME = "canonicalServerName";
   static final String SERVER_NAME = "canonicalServerName";
   static final String CONNECTION_STATUS = "connectionStatus";
   static final String BYTES_RECEIVED = "bytesReceived";
   static final String BYTES_TRANSFERRED = "bytesTransferred";
   static final String HTTP_VERSION = "httpversion";

   private ApacheAccessLogConstants() {
   }
}
