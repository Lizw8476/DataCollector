package com.streamsets.datacollector.callback;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.pipeline.api.ErrorListener;
import java.io.PrintWriter;
import java.io.StringWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CallbackServerErrorEventListener extends CallbackServerEventListener implements ErrorListener {
   private static final Logger LOG = LoggerFactory.getLogger(CallbackServerErrorEventListener.class);

   public CallbackServerErrorEventListener(String user, String name, String rev, RuntimeInfo runtimeInfo, String callbackServerURL, String sdcClusterToken, String sdcSlaveToken) {
      super(user, name, rev, runtimeInfo, callbackServerURL, sdcClusterToken, sdcSlaveToken);
   }

   private String getErrorMessage(Throwable e) {
      StringWriter errorWriter = new StringWriter();
      PrintWriter pw = new PrintWriter(errorWriter);
      pw.println();
      e.printStackTrace(pw);
      pw.flush();
      return errorWriter.toString();
   }

   public void errorNotification(Throwable throwable) {
      LOG.error("Going to callback master with error message", throwable);
      this.callback(CallbackObjectType.ERROR, this.getErrorMessage(throwable));
   }
}
