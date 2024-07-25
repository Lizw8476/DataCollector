package com.streamsets.datacollector.util;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.google.common.net.InetAddresses;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import org.apache.commons.configuration2.PropertiesConfiguration;
import org.apache.commons.lang3.ObjectUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProxyFromStandardEnvSupplier implements Supplier {
   private static final Logger LOG = LoggerFactory.getLogger(ProxyFromStandardEnvSupplier.class);
   private static final String JDK_HTTP_AUTH_TUNNELING_DISABLEDSCHEMES = "jdk.http.auth.tunneling.disabledSchemes";
   private static final String HTTP_NON_PROXY_HOSTS = "http.nonProxyHosts";
   private static final String HTTP_PREFIX = "http.";
   private static final String HTTPS_PREFIX = "https.";
   private static final String PROXY_HOST = "proxyHost";
   private static final String PROXY_PORT = "proxyPort";
   private static final String PROXY_USER = "proxyUser";
   private static final String PROXY_PASSWORD = "proxyPassword";
   private static final String PROXY_DEFAULT_SCHEME = "http://";
   private static final Pattern STARTS_WITH_SCHEME_PATTERN = Pattern.compile("^[^:/]+://.*$");
   private final Map env;
   private static final Pattern CIDR_PATTERN = Pattern.compile("^(.*)/(\\d+)$");

   @VisibleForTesting
   protected ProxyFromStandardEnvSupplier(Map env) {
      this.env = new TreeMap(String.CASE_INSENSITIVE_ORDER);
      this.env.putAll(env);
   }

   public ProxyFromStandardEnvSupplier() {
      this(System.getenv());
   }

   @Nullable
   private String getenv(String name) {
      return (String)this.env.get(name);
   }

   private void setPropertiesForProto(PropertiesConfiguration props, String prefix, @Nullable String proxyUrl) {
      if (!Strings.isNullOrEmpty(proxyUrl)) {
         if (!STARTS_WITH_SCHEME_PATTERN.matcher(proxyUrl).matches()) {
            proxyUrl = "http://" + proxyUrl;
         }

         URI uri;
         try {
            uri = new URI(proxyUrl);
         } catch (URISyntaxException var9) {
            throw new IllegalArgumentException(proxyUrl + " is not a valid URI", var9);
         }

         if (Strings.isNullOrEmpty(uri.getHost())) {
            throw new IllegalArgumentException("Could not determine host from " + proxyUrl);
         } else {
            props.setProperty(prefix + "proxyHost", uri.getHost());
            int port = uri.getPort();
            if (port == -1) {
               port = 1080;
            }

            props.setProperty(prefix + "proxyPort", String.valueOf(port));
            String userInfo = uri.getUserInfo();
            if (userInfo != null) {
               String[] parts = userInfo.split(":", 2);
               props.setProperty(prefix + "proxyUser", parts[0]);
               if (parts.length > 1) {
                  props.setProperty(prefix + "proxyPassword", parts[1]);
                  String disabledSchemes = props.getString("jdk.http.auth.tunneling.disabledSchemes");
                  if (disabledSchemes == null) {
                     disabledSchemes = "";
                     props.setProperty("jdk.http.auth.tunneling.disabledSchemes", disabledSchemes);
                  }

                  if (!disabledSchemes.isEmpty()) {
                     LOG.warn("Password specified, but proxy authentication using `Basic` auth will fail since: {}=`{}`", "jdk.http.auth.tunneling.disabledSchemes", disabledSchemes);
                  }
               }

            }
         }
      }
   }

   private static Stream nonProxyHostsFor(String host) {
      if ("*".equals(host)) {
         return Stream.of(host);
      } else {
         Matcher match = CIDR_PATTERN.matcher(host);
         if (match.matches()) {
            int bits = Integer.parseInt(match.group(2));
            if (bits % 8 != 0) {
               throw new IllegalArgumentException("Unsupported CIDR: " + host);
            } else {
               InetAddress ip = InetAddresses.forString(match.group(1));
               if (ip instanceof Inet6Address) {
                  return Stream.of("[" + match.group(1) + "*");
               } else {
                  StringBuilder sb = new StringBuilder();
                  byte[] address = ip.getAddress();

                  for(int i = 0; i < bits / 8; ++i) {
                     if (i > 0) {
                        sb.append(".");
                     }

                     sb.append(address[i] & 255);
                  }

                  if (bits != 32) {
                     sb.append(".*");
                  }

                  return Stream.of(sb.toString());
               }
            }
         } else {
            try {
               InetAddress ip = InetAddresses.forString(host);
               return Stream.of(InetAddresses.toUriString(ip));
            } catch (IllegalArgumentException var7) {
               return Stream.of(host, "*." + host);
            }
         }
      }
   }

   private static String nonProxyHostsFromEnv(String noProxy) {
      return (String)Arrays.stream(noProxy.split(",")).flatMap((host) -> {
         try {
            return nonProxyHostsFor(host.trim());
         } catch (IllegalArgumentException var2) {
            LOG.debug("Invalid NO_PROXY component {}: {}", new Object[]{host, var2.getMessage(), var2});
            return Stream.of(host);
         }
      }).collect(Collectors.joining("|"));
   }

   public PropertiesConfiguration get() {
      PropertiesConfiguration props = new PropertiesConfiguration();
      props.setIncludesAllowed(false);
      String disabledSchemes = this.getenv("HTTP_PROXY_AUTH_TUNNELING_DISABLED_SCHEMES");
      if (disabledSchemes != null) {
         props.setProperty("jdk.http.auth.tunneling.disabledSchemes", disabledSchemes);
      }

      this.setPropertiesForProto(props, "http.", (String)ObjectUtils.firstNonNull(new String[]{this.getenv("http_proxy"), this.getenv("all_proxy")}));
      this.setPropertiesForProto(props, "https.", (String)ObjectUtils.firstNonNull(new String[]{this.getenv("https_proxy"), this.getenv("all_proxy")}));
      String noProxy = Strings.nullToEmpty(this.getenv("no_proxy"));
      if (!noProxy.isEmpty()) {
         String nonProxyHosts = nonProxyHostsFromEnv(noProxy);
         props.setProperty("http.nonProxyHosts", nonProxyHosts);
      }

      return props;
   }

   interface Env {
      String HTTP_PROXY_AUTH_TUNNELING_DISABLED_SCHEMES = "HTTP_PROXY_AUTH_TUNNELING_DISABLED_SCHEMES";
      String HTTP_PROXY = "http_proxy";
      String HTTPS_PROXY = "https_proxy";
      String ALL_PROXY = "all_proxy";
      String NO_PROXY = "no_proxy";
   }
}
