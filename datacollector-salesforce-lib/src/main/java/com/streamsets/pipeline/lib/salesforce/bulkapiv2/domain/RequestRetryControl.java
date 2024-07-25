package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import java.util.HashMap;
import java.util.Map;
import org.eclipse.jetty.http.HttpStatus;

public class RequestRetryControl {
   public long start = System.currentTimeMillis();
   public Exception exception;
   public HttpStatus.Code status;
   public String error;
   public long count = 0L;
   public Map counts = new HashMap();
}
