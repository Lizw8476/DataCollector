package com.streamsets.pipeline.api.service.sshtunnel;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public interface SshTunnelService {
   boolean isEnabled();

   Map start(List var1);

   void healthCheck() throws StageException;

   void stop();

   public static class HostPort {
      private final String host;
      private final int port;

      public HostPort(String host, int port) {
         this.host = (String)Utils.checkNotNull(host, "host");
         Utils.checkArgument(port > 0 && port <= 65535, Utils.formatL("Host '{}', port '{}' out of range", host, port));
         this.port = port;
      }

      public String getHost() {
         return this.host;
      }

      public int getPort() {
         return this.port;
      }

      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            HostPort that = (HostPort)o;
            return this.port == that.port && this.host.equals(that.host);
         } else {
            return false;
         }
      }

      public int hashCode() {
         return Objects.hash(new Object[]{this.host, this.port});
      }

      public String toString() {
         return "HostPortPair{host='" + this.host + '\'' + ", port=" + this.port + '}';
      }
   }
}
