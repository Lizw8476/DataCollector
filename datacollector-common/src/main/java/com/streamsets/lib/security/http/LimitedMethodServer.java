package com.streamsets.lib.security.http;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import javax.servlet.ServletException;
import org.eclipse.jetty.server.HttpChannel;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.util.thread.ThreadPool;

public class LimitedMethodServer extends Server {
   private List prohibitedMethods = Arrays.asList("TRACE", "TRACK");

   public LimitedMethodServer(ThreadPool threadPool) {
      super(threadPool);
   }

   public void handle(HttpChannel channel) throws IOException, ServletException {
      if (this.prohibitedMethods.contains(channel.getRequest().getMethod().toUpperCase())) {
         channel.getRequest().setHandled(true);
         channel.getResponse().setStatus(405);
      } else {
         super.handle(channel);
      }

   }
}
