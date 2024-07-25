package com.streamsets.datacollector.security;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.net.InetAddress;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SecurityConfiguration {
   public static final String KERBEROS_ENABLED_KEY = "kerberos.client.enabled";
   public static final String KERBEROS_ALWAYS_RESOLVE_PROPS_KEY = "kerberos.client.alwaysResolveProperties";
   public static final boolean KERBEROS_ENABLED_DEFAULT = false;
   public static final boolean KERBEROS_ALWAYS_RESOLVE_PROPS_DEFAULT = false;
   public static final String KERBEROS_PRINCIPAL_KEY = "kerberos.client.principal";
   public static final String KERBEROS_PRINCIPAL_DEFAULT = "sdc/_HOST";
   public static final String KERBEROS_KEYTAB_KEY = "kerberos.client.keytab";
   public static final String KERBEROS_KEYTAB_DEFAULT = "sdc.keytab";
   private final boolean kerberosEnabled;
   private final boolean kerberosAlwaysResolveProperties;
   private final String kerberosPrincipal;
   private final String kerberosKeytab;

   public SecurityConfiguration(RuntimeInfo runtimeInfo, Configuration serviceConf) {
      this.kerberosEnabled = serviceConf.get("kerberos.client.enabled", false);
      this.kerberosAlwaysResolveProperties = serviceConf.get("kerberos.client.alwaysResolveProperties", false);
      boolean resolveProps = this.kerberosEnabled || this.kerberosAlwaysResolveProperties;
      this.kerberosPrincipal = resolveProps ? this.resolveKerberosPrincipal(serviceConf) : null;
      if (resolveProps) {
         String keytab = serviceConf.get("kerberos.client.keytab", "sdc.keytab");
         if (keytab.charAt(0) != '/') {
            String confDir = runtimeInfo.getConfigDir();
            keytab = (new File(confDir, keytab)).getAbsolutePath();
         }

         File keytabFile = new File(keytab);
         if (!keytabFile.exists()) {
            throw new RuntimeException(Utils.format("Keytab file '{}' does not exist", new Object[]{keytabFile}));
         }

         this.kerberosKeytab = keytab;
      } else {
         this.kerberosKeytab = null;
      }

   }

   public boolean isKerberosEnabled() {
      return this.kerberosEnabled;
   }

   private String resolveKerberosPrincipal(Configuration conf) {
      String principal = conf.get("kerberos.client.principal", "sdc/_HOST");
      int idx = -1;
      int len = -1;
      Matcher matcher = Pattern.compile("\\W_HOST(\\W|$)").matcher(principal);
      if (matcher.find()) {
         idx = matcher.start() + 1;
         len = "_HOST".length();
      } else {
         matcher = Pattern.compile("\\W0.0.0.0(\\W|$)").matcher(principal);
         if (matcher.find()) {
            idx = matcher.start() + 1;
            len = "0.0.0.0".length();
         }
      }

      if (idx > -1) {
         principal = principal.substring(0, idx) + getLocalHostName() + principal.substring(idx + len);
      }

      return principal;
   }

   public String getKerberosPrincipal() {
      return this.kerberosPrincipal;
   }

   public String getKerberosKeytab() {
      return this.kerberosKeytab;
   }

   static String getLocalHostName() {
      try {
         return InetAddress.getLocalHost().getCanonicalHostName();
      } catch (Exception var1) {
         throw new RuntimeException(var1);
      }
   }
}
