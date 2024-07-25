package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.stage.origin.jdbc.table.QuoteChar;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public enum DatabaseVendor {
   DB2(ImmutableList.of("jdbc:db2:", "jdbc:ibmdb:", "jdbc:ids:"), ImmutableList.of("com.ibm.db2.jcc.DB2Driver"), Collections.emptyList(), true, false, Collections.singletonMap("sslConnection", false)),
   MYSQL(ImmutableList.of("jdbc:mysql:"), ImmutableList.of("com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver"), ImmutableList.of(QuoteChar.NONE.getLabel(), QuoteChar.BACKTICK.getLabel()), true, false, Collections.singletonMap("useSSL", false)),
   MARIADB(ImmutableList.of("jdbc:mariadb:"), ImmutableList.of("org.mariadb.jdbc.Driver"), Collections.emptyList(), true, false, Collections.singletonMap("useSSL", false)),
   HIVE(ImmutableList.of("jdbc:hive2:"), ImmutableList.of("org.apache.hive.jdbc.HiveDriver", "com.cloudera.impala.jdbc41.Driver", "com.cloudera.impala.jdbc4.Driver"), Collections.emptyList(), false, false, Collections.singletonMap("ssl", false)),
   TERADATA(ImmutableList.of("jdbc:teradata"), ImmutableList.of("com.teradata.jdbc.TeraDriver"), Collections.emptyList(), true, false, Collections.singletonMap("ENABLESSL", false)),
   ORACLE(ImmutableList.of("jdbc:oracle:"), ImmutableList.of("oracle.jdbc.driver.OracleDriver", "oracle.jdbc.OracleDriver"), ImmutableList.of(QuoteChar.DOUBLE_QUOTES.getLabel(), QuoteChar.NONE.getLabel()), false, false, Collections.emptyMap()),
   SQL_SERVER(ImmutableList.of("jdbc:sqlserver:"), ImmutableList.of("com.microsoft.sqlserver.jdbc.SQLServerDriver"), ImmutableList.of(QuoteChar.NONE.getLabel(), QuoteChar.DOUBLE_QUOTES.getLabel(), QuoteChar.SQUARE_BRACKETS.getLabel()), true, false, Collections.singletonMap("encrypt", false)),
   POSTGRESQL(ImmutableList.of("jdbc:postgresql:"), ImmutableList.of("org.postgresql.Driver"), ImmutableList.of(QuoteChar.DOUBLE_QUOTES.getLabel(), QuoteChar.NONE.getLabel()), true, false, Collections.singletonMap("ssl", false)),
   AURORA_POSTGRESQL(ImmutableList.of("jdbc:postgresql:aws:"), ImmutableList.of("software.aws.rds.jdbc.postgresql.Driver"), ImmutableList.of(QuoteChar.DOUBLE_QUOTES.getLabel(), QuoteChar.NONE.getLabel()), true, false, Collections.singletonMap("ssl", false)),
   STREAMSETS_POSTGRESQL_PROXY(ImmutableList.of("jdbc:postgresql:"), ImmutableList.of("com.streamsets.pipeline.lib.jdbc.ProxyDriver"), ImmutableList.of(QuoteChar.DOUBLE_QUOTES.getLabel(), QuoteChar.NONE.getLabel()), true, true, Collections.singletonMap("ssl", false)),
   CONNX(ImmutableList.of("jdbc:connx:"), ImmutableList.of("com.Connx.jdbc.TCJdbc.TCJdbcDriver"), ImmutableList.of(QuoteChar.DOUBLE_QUOTES.getLabel(), QuoteChar.NONE.getLabel()), true, true, Collections.singletonMap("ssl", false)),
   UNKNOWN(Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), true, false, Collections.emptyMap());

   private final List jdbcPrefixes;
   private final List drivers;
   private final List quoteCharacters;
   private final boolean supportsMultiRowInsert;
   private final boolean prioritize;
   private final Map<String, Object> defaultSslConfiguration;

   private DatabaseVendor(List jdbcPrefixes, List drivers, List quoteCharacters, boolean supportsMultiRowInsert, boolean prioritize, Map defaultSslConfiguration) {
      this.jdbcPrefixes = jdbcPrefixes;
      this.drivers = drivers;
      this.quoteCharacters = quoteCharacters;
      this.supportsMultiRowInsert = supportsMultiRowInsert;
      this.prioritize = prioritize;
      this.defaultSslConfiguration = defaultSslConfiguration;
   }

   public List getDrivers() {
      return this.drivers;
   }

   public List getJdbcPrefixes() {
      return this.jdbcPrefixes;
   }

   public boolean getSupportsMultiRowInsert() {
      return this.supportsMultiRowInsert;
   }

   public boolean isOneOf(DatabaseVendor... vendors) {
      if (vendors == null) {
         return false;
      } else {
         DatabaseVendor[] var2 = vendors;
         int var3 = vendors.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            DatabaseVendor v = var2[var4];
            if (this == v) {
               return true;
            }
         }

         return false;
      }
   }

   public Map getDefaultSslConfiguration() {
      return this.defaultSslConfiguration;
   }

   public static DatabaseVendor forUrl(String url) {
      DatabaseVendor vendor = UNKNOWN;
      DatabaseVendor[] var2 = values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         DatabaseVendor v = var2[var4];
         Iterator var6 = v.jdbcPrefixes.iterator();

         while(var6.hasNext()) {
            String prefix = (String)var6.next();
            if (url.startsWith(prefix)) {
               if (v.prioritize) {
                  return v;
               }

               vendor = v;
            }
         }
      }

      return vendor;
   }

   public boolean validQuoteCharacter(String quoteChar) {
      if (this.quoteCharacters.isEmpty()) {
         return true;
      } else {
         Iterator var2 = this.quoteCharacters.iterator();

         String qC;
         do {
            if (!var2.hasNext()) {
               return false;
            }

            qC = (String)var2.next();
         } while(!qC.equals(quoteChar));

         return true;
      }
   }

   // $FF: synthetic method
   private static DatabaseVendor[] $values() {
      return new DatabaseVendor[]{DB2, MYSQL, MARIADB, HIVE, TERADATA, ORACLE, SQL_SERVER, POSTGRESQL, AURORA_POSTGRESQL, STREAMSETS_POSTGRESQL_PROXY, CONNX, UNKNOWN};
   }
}
