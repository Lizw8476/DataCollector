package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.lib.jdbc.multithread.TableContextUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UtilsProvider {
   private static final Logger LOG = LoggerFactory.getLogger(UtilsProvider.class);
   private static JdbcUtil jdbcUtil = new JdbcUtil();
   private static TableContextUtil tableContextUtil = new TableContextUtil();

   private UtilsProvider() {
   }

   public static JdbcUtil getJdbcUtil() {
      return jdbcUtil;
   }

   public static void setJdbcUtil(JdbcUtil jdbcUtil) {
      LOG.info("Setting custom JdbcUtil '{}' in classloader '{}'", jdbcUtil.getClass(), jdbcUtil.getClass().getClassLoader());
      UtilsProvider.jdbcUtil = jdbcUtil;
   }

   public static TableContextUtil getTableContextUtil() {
      return tableContextUtil;
   }

   public static void setTableContextUtil(TableContextUtil tableContextUtil) {
      LOG.info("Setting custom TableContextUtil '{}' in classloader '{}'", tableContextUtil.getClass(), tableContextUtil.getClass().getClassLoader());
      UtilsProvider.tableContextUtil = tableContextUtil;
   }
}
