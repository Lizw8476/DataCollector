package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;

public class BasicConnectionString {
   private static final String HOSTNAME_REGEX = "(([a-zA-Z0-9]|[a-zA-Z0-9][a-zA-Z0-9\\-\\_]*[a-zA-Z0-9])\\.)*([A-Za-z0-9]|[A-Za-z0-9][A-Za-z0-9\\-]*[A-Za-z0-9])*";
   private static final String IP_ADDRESS_V4_REGEX = "(([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])\\.){3}([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])*";
   private static final String IP_ADDRESS_V6_REGEX = "((((?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4})))";
   private static final String IP_ADDRESS_V6_HEX_COMPRESSED_REGEX = "(((?:[0-9A-Fa-f]{1,4}(?::[0-9A-Fa-f]{1,4})*)?)::((?:[0-9A-Fa-f]{1,4}(?::[0-9A-Fa-f]{1,4})*)?)*)";
   private final Set patterns;
   private final String basicConnectionStringTemplate;

   public static List getAllRegex() {
      return Arrays.asList("(([a-zA-Z0-9]|[a-zA-Z0-9][a-zA-Z0-9\\-\\_]*[a-zA-Z0-9])\\.)*([A-Za-z0-9]|[A-Za-z0-9][A-Za-z0-9\\-]*[A-Za-z0-9])*", "(([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])\\.){3}([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])*", "((((?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4})))", "(((?:[0-9A-Fa-f]{1,4}(?::[0-9A-Fa-f]{1,4})*)?)::((?:[0-9A-Fa-f]{1,4}(?::[0-9A-Fa-f]{1,4})*)?)*)");
   }

   public BasicConnectionString(Set patterns, String basicConnectionStringTemplate) {
      this.patterns = (Set)Utils.checkNotNull(patterns, "basicConnectionPatterns");
      this.basicConnectionStringTemplate = (String)Utils.checkNotNull(basicConnectionStringTemplate, "basicConnectionStringTemplate");
   }

   public Info getBasicConnectionInfo(String connectionString) {
      Iterator var2 = this.patterns.iterator();

      Info info;
      do {
         if (!var2.hasNext()) {
            return null;
         }

         Pattern pattern = (Pattern)var2.next();
         info = pattern.find(connectionString);
      } while(info == null);

      return info;
   }

   public String getBasicConnectionUrl(Info info) {
      Utils.checkNotNull(info, "info");
      return String.format(this.basicConnectionStringTemplate, info.getHost(), info.getPort(), info.getTail());
   }

   public static class Pattern {
      private final java.util.regex.Pattern pattern;
      private final int hostGroup;
      private final int portGroup;
      private final String defaultHost;
      private final int defaultPort;
      private final int tailGroup;

      public Pattern(String regex, int hostGroup, String defaultHost, int portGroup, int defaultPort, int tailGroup) {
         this.pattern = java.util.regex.Pattern.compile(regex);
         this.hostGroup = hostGroup;
         this.defaultHost = defaultHost;
         this.portGroup = portGroup;
         this.defaultPort = defaultPort;
         this.tailGroup = tailGroup;
      }

      protected Info find(String connectionString) {
         String tail = "";
         Matcher matcher = this.pattern.matcher(connectionString);
         if (matcher.matches()) {
            String host;
            if (this.hostGroup > 0) {
               host = matcher.group(this.hostGroup);
            } else {
               host = this.defaultHost;
            }

            int port;
            if (this.portGroup > 0) {
               port = Integer.parseInt(matcher.group(this.portGroup));
            } else {
               port = this.defaultPort;
            }

            if (this.tailGroup > 0) {
               tail = matcher.group(this.tailGroup);
               if (tail == null) {
                  tail = "";
               }
            }

            return new Info(host, port, tail);
         } else {
            return null;
         }
      }
   }

   public static class Info {
      private final String host;
      private final int port;
      private final String tail;

      private Info(String host, int port, String tail) {
         this.host = host;
         this.port = port;
         this.tail = tail;
      }

      public String getHost() {
         return this.host;
      }

      public int getPort() {
         return this.port;
      }

      public String getTail() {
         return this.tail;
      }

      public Info changeHostPort(String host, int port) {
         return new Info(host, port, this.getTail());
      }

      // $FF: synthetic method
      Info(String x0, int x1, String x2, Object x3) {
         this(x0, x1, x2);
      }
   }
}
